package com.nodify.edge.endpoints;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.nodify.edge.models.AppVersion;
import com.nodify.edge.models.AssetCache;
import com.nodify.edge.repositories.AppVersionRepository;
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
            // Reject access with 404 if the version is missing or not active
            Optional<AppVersion> versionOpt = appVersionRepository.findByVersionCode(versionCode);
            if (versionOpt.isEmpty() || !"ACTIVE".equalsIgnoreCase(versionOpt.get().getStatus())) {
                log.warn("Blocking asset request for inactive or missing versionCode={} path={}",
                        versionCode, relativePath);
                return Optional.<AssetCache>empty();
            }
            return assetCacheRepository.findByVersionCodeAndRelativePath(versionCode, relativePath);
        })
                .subscribeOn(Schedulers.boundedElastic())
                .map(opt -> opt.map(this::toResponseEntity)
                        .orElseGet(() -> ResponseEntity.notFound().build()));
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