package com.nodify.edge.endpoints;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nodify.edge.models.AppVersion;
import com.nodify.edge.models.AssetAccessLog;
import com.nodify.edge.models.AssetCache;
import com.nodify.edge.repositories.AppVersionRepository;
import com.nodify.edge.repositories.AssetAccessLogRepository;
import com.nodify.edge.repositories.AssetCacheRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@RestController
@RequestMapping("/assets")
@RequiredArgsConstructor
public class AssetDeliveryEndpoint {

    private final AppVersionRepository appVersionRepository;
    private final AssetCacheRepository assetCacheRepository;
    private final AssetAccessLogRepository accessLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/{versionCode}/**")
    public Mono<ResponseEntity<byte[]>> getAsset(
            @PathVariable String versionCode,
            ServerWebExchange exchange) {

        String fullPath = exchange.getRequest().getPath().pathWithinApplication().value();
        String prefix = "/assets/" + versionCode + "/";
        String rawRelativePath = fullPath.startsWith(prefix)
                ? fullPath.substring(prefix.length())
                : "";
        String relativePath = URLDecoder.decode(rawRelativePath, StandardCharsets.UTF_8);

        return Mono.fromCallable(() -> {
            Optional<AppVersion> versionOpt = appVersionRepository.findByVersionCode(versionCode);
            if (versionOpt.isEmpty() || !"ACTIVE".equalsIgnoreCase(versionOpt.get().getStatus())) {
                log.warn("Blocking asset request for inactive or missing versionCode={} path={}",
                        versionCode, relativePath);
                return Optional.<AssetCache>empty();
            }

            AppVersion version = versionOpt.get();
            if (!isAuthorized(version, exchange)) {
                log.warn("Unauthorized asset request for versionCode={} path={}",
                        versionCode, relativePath);
                return Optional.<AssetCache>empty();
            }

            return assetCacheRepository.findByVersionCodeAndRelativePath(versionCode, relativePath);
        })
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(opt -> {
                    if (opt.isEmpty()) {
                        return Mono.just(ResponseEntity.notFound().build());
                    }
                    AssetCache asset = opt.get();
                    return Mono.fromCallable(() -> {
                                AssetAccessLog logEntry = new AssetAccessLog();
                                logEntry.setVersionCode(versionCode);
                                logEntry.setAssetPath(relativePath);
                                logEntry.setFileSize((long) (asset.getContent() != null ? asset.getContent().length : 0));
                                logEntry.setClientType(detectClientType(exchange));
                                logEntry.setClientIp(clientIp(exchange));
                                logEntry.setReferer(exchange.getRequest().getHeaders().getFirst(HttpHeaders.REFERER));
                                logEntry.setCreatedAt(LocalDateTime.now());
                                return accessLogRepository.save(logEntry);
                            })
                            .subscribeOn(Schedulers.boundedElastic())
                            .onErrorResume(e -> {
                                log.warn("Failed to persist access log for {} {}: {}",
                                        versionCode, relativePath, e.getMessage());
                                return Mono.empty();
                            })
                            .thenReturn(toResponseEntity(asset));
                });
    }

    private boolean isAuthorized(AppVersion version, ServerWebExchange exchange) {
        String type = version.getSecurityType();
        String rawConfig = version.getSecurityConfig();

        if (type == null || type.isBlank() || rawConfig == null || rawConfig.isBlank()) {
            return true;
        }

        JsonNode cfg;
        try {
            cfg = objectMapper.readTree(rawConfig);
        } catch (Exception e) {
            log.warn("Invalid securityConfig JSON for version {}: {}", version.getVersionCode(), e.getMessage());
            return false;
        }

        String apiKey = textOrNull(cfg.get("api-key"));
        String user = textOrNull(cfg.get("user"));
        String pwd = textOrNull(cfg.get("pwd"));
        String jwtSecret = textOrNull(cfg.get("secret"));

        String normalizedType = type.toLowerCase().trim();

        if ("jwt".equals(normalizedType) || (jwtSecret != null && apiKey == null && user == null)) {
            return validateJwt(exchange, jwtSecret, textOrNull(cfg.get("issuer")));
        }

        if (apiKey != null) {
            String provided = exchange.getRequest().getHeaders().getFirst("X-API-Key");
            return apiKey.equals(provided);
        }

        if (user != null && pwd != null) {
            String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (auth == null || !auth.startsWith("Basic ")) {
                return false;
            }
            try {
                String decoded = new String(
                        Base64.getDecoder().decode(auth.substring(6).trim()),
                        StandardCharsets.UTF_8);
                int sep = decoded.indexOf(':');
                if (sep < 0) return false;
                String reqUser = decoded.substring(0, sep);
                String reqPwd = decoded.substring(sep + 1);
                return user.equals(reqUser) && pwd.equals(reqPwd);
            } catch (Exception e) {
                return false;
            }
        }

        return true;
    }

    private boolean validateJwt(ServerWebExchange exchange, String secret, String expectedIssuer) {
        if (secret == null || secret.isBlank()) {
            log.warn("JWT security configured without secret, denying access");
            return false;
        }

        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return false;
        }
        String token = auth.substring(7).trim();
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return false;
        }

        try {
            String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            JsonNode header = objectMapper.readTree(headerJson);
            String alg = header.has("alg") ? header.get("alg").asText() : "";
            if (!"HS256".equalsIgnoreCase(alg)) {
                log.warn("Rejected JWT with unsupported alg={}", alg);
                return false;
            }

            String signingInput = parts[0] + "." + parts[1];
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expectedSig = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
            byte[] providedSig = Base64.getUrlDecoder().decode(parts[2]);
            if (!java.security.MessageDigest.isEqual(expectedSig, providedSig)) {
                log.warn("Rejected JWT with invalid signature");
                return false;
            }

            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            JsonNode claims = objectMapper.readTree(payloadJson);
            long now = System.currentTimeMillis() / 1000L;

            if (claims.has("exp") && claims.get("exp").asLong() < now) {
                log.warn("Rejected JWT: expired at {} (now={})", claims.get("exp").asLong(), now);
                return false;
            }
            if (claims.has("nbf") && claims.get("nbf").asLong() > now) {
                log.warn("Rejected JWT: not valid before {} (now={})", claims.get("nbf").asLong(), now);
                return false;
            }
            if (expectedIssuer != null && !expectedIssuer.isBlank()) {
                String iss = claims.has("iss") ? claims.get("iss").asText() : null;
                if (!expectedIssuer.equals(iss)) {
                    log.warn("Rejected JWT: issuer mismatch (expected={}, got={})", expectedIssuer, iss);
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.warn("JWT validation error: {}", e.getMessage());
            return false;
        }
    }

    private String textOrNull(JsonNode node) {
        return node != null && !node.isNull() && node.isTextual() && !node.asText().isBlank()
                ? node.asText()
                : null;
    }

    private String detectClientType(ServerWebExchange exchange) {
        String ua = exchange.getRequest().getHeaders().getFirst(HttpHeaders.USER_AGENT);
        if (ua == null) return "UNKNOWN";
        String lower = ua.toLowerCase();
        if (lower.contains("bot") || lower.contains("crawler") || lower.contains("spider")) return "BOT";
        if (lower.contains("mobile") || lower.contains("android") || lower.contains("iphone")) return "MOBILE";
        return "BROWSER";
    }

    private String clientIp(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return exchange.getRequest().getRemoteAddress() != null
                ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                : null;
    }

    private ResponseEntity<byte[]> toResponseEntity(AssetCache asset) {
        MediaType mediaType;
        try {
            mediaType = asset.getContentType() != null && !asset.getContentType().isBlank()
                    ? MediaType.parseMediaType(asset.getContentType())
                    : MediaType.APPLICATION_OCTET_STREAM;
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        String path = asset.getRelativePath() != null ? asset.getRelativePath().toLowerCase() : "";
        if (MediaType.APPLICATION_OCTET_STREAM.equals(mediaType)) {
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) mediaType = MediaType.IMAGE_JPEG;
            else if (path.endsWith(".png")) mediaType = MediaType.IMAGE_PNG;
            else if (path.endsWith(".webp")) mediaType = MediaType.parseMediaType("image/webp");
            else if (path.endsWith(".gif")) mediaType = MediaType.IMAGE_GIF;
            else if (path.endsWith(".svg")) mediaType = MediaType.parseMediaType("image/svg+xml");
            else if (path.endsWith(".css")) mediaType = MediaType.parseMediaType("text/css; charset=UTF-8");
            else if (path.endsWith(".js")) mediaType = MediaType.parseMediaType("application/javascript; charset=UTF-8");
            else if (path.endsWith(".html")) mediaType = MediaType.TEXT_HTML;
            else if (path.endsWith(".json")) mediaType = MediaType.APPLICATION_JSON;
        }

        byte[] content = asset.getContent() != null ? asset.getContent() : new byte[0];

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.noCache().getHeaderValue())
                .body(content);
    }
}