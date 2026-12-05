package com.nodify.edge.handlers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nodify.edge.client.NodifyClient;
import com.nodify.edge.models.AppVersion;
import com.nodify.edge.models.AssetCache;
import com.nodify.edge.repositories.AppVersionRepository;
import com.nodify.edge.repositories.AssetCacheRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetSyncHandler {

    private static final Set<String> BINARY_TYPES = Set.of(
            "media", "medias", "image", "images", "picture", "pictures",
            "son", "audio", "sound", "font", "fonts", "file", "files", "video", "videos"
    );

    private static final Pattern FILENAME_PATTERN =
            Pattern.compile("filename\\*?=(?:UTF-8''|\"?)([^\";]+)", Pattern.CASE_INSENSITIVE);

    private final AppVersionRepository versionRepository;
    private final AssetCacheRepository assetCacheRepository;
    private final NodifyClient nodifyClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    @Lazy
    private AssetSyncHandler self;

    @Transactional
    public AppVersion saveAndSyncVersion(AppVersion version) {
        log.info("Saving and syncing new version on creation: code={} contentCode={}",
                version.getVersionCode(), version.getContentCode());
        AppVersion savedVersion = versionRepository.save(version);
        fetchConfigFromNodify(savedVersion);
        AppVersion updatedVersion = versionRepository.save(savedVersion);
        downloadAndCacheAssets(updatedVersion);
        return updatedVersion;
    }

    @Transactional
    public AppVersion updateAndSyncVersion(AppVersion updatedInput) {
        log.info("Updating and syncing version id={} code={}",
                updatedInput.getId(), updatedInput.getVersionCode());
        AppVersion existing = versionRepository.findById(updatedInput.getId())
                .orElseThrow(() -> new IllegalArgumentException("Version not found: " + updatedInput.getId()));

        if (!existing.getVersionCode().equals(updatedInput.getVersionCode())
                && versionRepository.existsByVersionCode(updatedInput.getVersionCode())) {
            throw new IllegalArgumentException("Version code already in use: " + updatedInput.getVersionCode());
        }

        String oldVersionCode = existing.getVersionCode();
        existing.setVersionCode(updatedInput.getVersionCode());
        existing.setContentCode(updatedInput.getContentCode());

        if (!oldVersionCode.equals(existing.getVersionCode())) {
            log.info("Version code changed from {} to {}, purging old cached assets",
                    oldVersionCode, existing.getVersionCode());
            assetCacheRepository.deleteByVersionCode(oldVersionCode);
        }

        fetchConfigFromNodify(existing);
        AppVersion saved = versionRepository.save(existing);
        downloadAndCacheAssets(saved);
        return saved;
    }

    @Transactional
    public void deleteVersion(Long id) {
        AppVersion version = versionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Version not found: " + id));
        log.info("Deleting version id={} code={}", version.getId(), version.getVersionCode());
        assetCacheRepository.deleteByVersionCode(version.getVersionCode());
        versionRepository.delete(version);
    }

    public void fetchConfigFromNodify(AppVersion version) {
        String codeToFetch = (version.getContentCode() != null && !version.getContentCode().isBlank())
                ? version.getContentCode().trim()
                : version.getVersionCode();

        if (codeToFetch == null || codeToFetch.isBlank()) {
            log.warn("No content code provided for version {}", version.getVersionCode());
            return;
        }

        try {
            Call<ResponseBody> call = nodifyClient.getContentPayload(codeToFetch, true, "NodifyEdge/1.0");
            log.info("Requesting config payload: url={} payloadOnly=true version={}",
                    call.request().url(), version.getVersionCode());
            Response<ResponseBody> response = call.execute();

            if (!response.isSuccessful() || response.body() == null) {
                String errBody = response.errorBody() != null ? response.errorBody().string() : "";
                log.warn("Unable to fetch config payload '{}' from Nodify API: url={} status={} headers={} body={}",
                        codeToFetch, call.request().url(), response.code(), response.headers(), errBody);
                return;
            }

            String rawBody;
            try (ResponseBody body = response.body()) {
                rawBody = body.string();
            }

            JsonNode root = extractPayloadNode(parseJsonOrTextNode(rawBody));
            if (root.isTextual()) {
                root = parseJsonOrTextNode(root.asText());
            }

            // --- 1. Extraction des Assets ---
            JsonNode assetsNode = root.has("assetCodes") && root.get("assetCodes").isObject()
                    ? root.get("assetCodes")
                    : (root.has("assets") && root.get("assets").isObject() ? root.get("assets") : root);

            Map<String, List<String>> parsedAssetCodes = new LinkedHashMap<>();
            if (assetsNode.isObject()) {
                assetsNode.fields().forEachRemaining(entry -> {
                    // On ignore "securityConfig" et "security" car ce ne sont pas des assets
                    if (!"securityConfig".equalsIgnoreCase(entry.getKey()) && 
                        !"security".equalsIgnoreCase(entry.getKey()) && 
                        entry.getValue().isArray()) {
                        List<String> codes = new ArrayList<>();
                        entry.getValue().forEach(item -> {
                            if (item.isTextual()) {
                                codes.add(item.asText());
                            }
                        });
                        if (!codes.isEmpty()) {
                            parsedAssetCodes.put(entry.getKey(), codes);
                        }
                    }
                });
            }

            if (!parsedAssetCodes.isEmpty()) {
                version.setAssetCodes(parsedAssetCodes);
                log.info("Parsed asset categories for version {}: {}", version.getVersionCode(), parsedAssetCodes.keySet());
            } else {
                log.warn("No assetCodes found in config for version {}", version.getVersionCode());
            }

            // --- 2. Extraction de la Sécurité ---
            JsonNode secNode = null;
            if (root.has("securityConfig")) {
                secNode = root.get("securityConfig");
            } else if (root.has("security")) {
                secNode = root.get("security");
            }

            if (secNode != null && secNode.isObject()) {
                String type = secNode.has("type") ? secNode.get("type").asText().trim() : "basic";
                version.setSecurityType(type);
                version.setSecurityConfig(objectMapper.writeValueAsString(secNode));
                log.info(">>> SECURITY SAVED for version {}: type={}, config={}", 
                        version.getVersionCode(), type, version.getSecurityConfig());
            } else if (secNode != null && secNode.isTextual()) {
                version.setSecurityType("basic");
                version.setSecurityConfig(secNode.asText());
                log.info(">>> SECURITY SAVED (text) for version {}: {}", version.getVersionCode(), secNode.asText());
            } else {
                // Si aucune sécurité, on nettoie
                version.setSecurityType(null);
                version.setSecurityConfig(null);
                log.info(">>> NO SECURITY CONFIG found for version {}", version.getVersionCode());
            }

        } catch (Exception e) {
            log.error("Failed to fetch configuration from Nodify API for code '{}': {}",
                    codeToFetch, e.getMessage(), e);
        }
    }

    @Transactional
    public AppVersion duplicateVersion(String sourceCode, String newCode) {
        log.info("Duplicating version: source={} target={}", sourceCode, newCode);
        AppVersion source = versionRepository.findByVersionCode(sourceCode)
                .orElseThrow(() -> new IllegalArgumentException("Source version not found: " + sourceCode));

        if (versionRepository.existsByVersionCode(newCode)) {
            throw new IllegalArgumentException("Target version already exists: " + newCode);
        }

        Map<String, List<String>> sourceCodes = source.getAssetCodes();
        Map<String, List<String>> clonedCodes = sourceCodes != null ? new HashMap<>(sourceCodes) : new HashMap<>();

        AppVersion clone = AppVersion.builder()
                .versionCode(newCode)
                .contentCode(source.getContentCode())
                .status("DRAFT")
                .assetCodes(clonedCodes)
                .securityType(source.getSecurityType())
                .securityConfig(source.getSecurityConfig())
                .exposed(false)
                .build();

        AppVersion savedClone = versionRepository.save(clone);
        log.info("Cloned version saved: id={} code={}", savedClone.getId(), savedClone.getVersionCode());

        self.downloadAndCacheAssetsAsync(savedClone.getId());
        return savedClone;
    }

    @Async
    public void downloadAndCacheAssetsAsync(Long versionId) {
        log.info("Async asset sync triggered for versionId={}", versionId);
        versionRepository.findById(versionId).ifPresent(this::downloadAndCacheAssets);
    }

    public void downloadAndCacheAssets(AppVersion version) {
        log.info("Starting asset sync for version: {}", version.getVersionCode());

        Map<String, List<String>> codes = version.getAssetCodes();
        if (codes == null || codes.isEmpty()) {
            log.warn("No asset codes defined for version {}", version.getVersionCode());
            return;
        }

        int totalItems = 0;
        int succeeded = 0;
        int failed = 0;

        for (Map.Entry<String, List<String>> entry : codes.entrySet()) {
            String type = entry.getKey();
            List<String> itemCodes = entry.getValue();

            if (itemCodes != null) {
                for (String itemCode : itemCodes) {
                    if (itemCode != null && !itemCode.isBlank()) {
                        totalItems++;
                        boolean ok = syncItem(version.getVersionCode(), type, itemCode.trim());
                        if (ok) {
                            succeeded++;
                        } else {
                            failed++;
                        }
                    }
                }
            }
        }

        version.setLastSyncedAt(LocalDateTime.now());
        versionRepository.save(version);
        log.info("Asset sync completed for version: {} (total={} succeeded={} failed={})",
                version.getVersionCode(), totalItems, succeeded, failed);
    }

    private boolean syncItem(String versionCode, String type, String itemCode) {
        String normalizedType = type != null ? type.toLowerCase(Locale.ROOT) : "";
        boolean isBinary = BINARY_TYPES.contains(normalizedType);

        log.info("Syncing item: version={} type='{}' normalizedType='{}' code='{}' mode={}",
                versionCode, type, normalizedType, itemCode, isBinary ? "BINARY(/file)" : "CONTENT(payloadOnly=true)");

        if (isBinary) {
            return syncBinaryFile(versionCode, type, itemCode);
        } else {
            return syncPayloadItem(versionCode, type, itemCode);
        }
    }

    private boolean syncBinaryFile(String versionCode, String type, String itemCode) {
        try {
            Call<ResponseBody> call = nodifyClient.getContentFile(itemCode, "NodifyEdge/1.0");
            log.info("Calling binary endpoint: url={}", call.request().url());
            Response<ResponseBody> response = call.execute();

            if (!response.isSuccessful() || response.body() == null) {
                String errBody = response.errorBody() != null ? response.errorBody().string() : "";
                log.error("Failed to fetch binary file for code {}: url={} status={} headers={} body={}",
                        itemCode, call.request().url(), response.code(), response.headers(), errBody);
                return false;
            }

            Headers headers = response.headers();

            try (ResponseBody body = response.body()) {
                byte[] bytes = body.bytes();
                MediaType mediaType = body.contentType();
                String contentTypeHeader = mediaType != null ? mediaType.toString() : "application/octet-stream";
                String fileName = extractFileNameFromHeaders(headers, itemCode, contentTypeHeader, type);
                String relativePath = type + "/" + fileName;

                log.info("Binary file received: code={} url={} status={} bytes={} contentType={} fileName={}",
                        itemCode, call.request().url(), response.code(), bytes.length, contentTypeHeader, fileName);
                saveAssetCache(versionCode, relativePath, bytes, contentTypeHeader);
                return true;
            }
        } catch (Exception e) {
            log.error("Error fetching binary file for code {}: {}", itemCode, e.getMessage(), e);
            return false;
        }
    }

    private String extractFileNameFromHeaders(Headers headers, String fallbackCode, String mime, String type) {
        String customName = headers.get("X-File-Name");
        if (customName == null || customName.isBlank()) {
            customName = headers.get("X-Filename");
        }
        if (customName != null && !customName.isBlank()) {
            return sanitizeFileName(customName.trim());
        }

        String disposition = headers.get("Content-Disposition");
        if (disposition != null && !disposition.isBlank()) {
            Matcher matcher = FILENAME_PATTERN.matcher(disposition);
            if (matcher.find()) {
                String parsed = matcher.group(1).replace("\"", "").trim();
                if (!parsed.isBlank()) {
                    return sanitizeFileName(parsed);
                }
            }
        }

        return fallbackCode + extensionFromMime(mime, type);
    }

    private String sanitizeFileName(String name) {
        int slashIdx = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String clean = slashIdx >= 0 ? name.substring(slashIdx + 1) : name;
        return clean.replaceAll("[\\r\\n]", "");
    }

    private boolean syncPayloadItem(String versionCode, String type, String itemCode) {
        String extension = resolveTextExtension(type, true);
        String relativePath = type + "/" + itemCode + extension;
        String contentTypeHeader = resolveTextContentType(type, true);

        try {
            Call<ResponseBody> call = nodifyClient.getContentPayload(itemCode, true, "NodifyEdge/1.0");
            log.info("Calling content endpoint: url={}", call.request().url());
            Response<ResponseBody> response = call.execute();

            if (!response.isSuccessful() || response.body() == null) {
                String errBody = response.errorBody() != null ? response.errorBody().string() : "";
                log.warn("Nodify API returned status={} for code {} (payloadOnly=true), creating empty fallback file: path={} body={}",
                        response.code(), itemCode, relativePath, errBody);
                saveAssetCache(versionCode, relativePath, new byte[0], contentTypeHeader);
                return false;
            }

            String rawBody;
            try (ResponseBody body = response.body()) {
                rawBody = body.string();
            }

            if (rawBody == null || rawBody.isBlank()) {
                log.info("Empty response body for code {}, creating empty file: path={}", itemCode, relativePath);
                saveAssetCache(versionCode, relativePath, new byte[0], contentTypeHeader);
                return true;
            }

            JsonNode parsed = extractPayloadNode(parseJsonOrTextNode(rawBody));
            if (parsed.isTextual()) {
                parsed = parseJsonOrTextNode(parsed.asText());
            }

            boolean isTextual = parsed.isTextual();
            String contentToStore = isTextual
                    ? parsed.asText()
                    : objectMapper.writeValueAsString(parsed);

            byte[] bytes = contentToStore.getBytes(StandardCharsets.UTF_8);
            contentTypeHeader = resolveTextContentType(type, isTextual);
            extension = resolveTextExtension(type, isTextual);
            relativePath = type + "/" + itemCode + extension;

            log.info("Content received: code={} url={} status={} nodeType={} bytes={} path={}",
                    itemCode, call.request().url(), response.code(),
                    parsed.getNodeType(), bytes.length, relativePath);
            saveAssetCache(versionCode, relativePath, bytes, contentTypeHeader);
            return true;
        } catch (Exception e) {
            log.warn("Error fetching content for code {}, creating empty fallback file: path={} error={}",
                    itemCode, relativePath, e.getMessage());
            saveAssetCache(versionCode, relativePath, new byte[0], contentTypeHeader);
            return false;
        }
    }

    private JsonNode extractPayloadNode(JsonNode node) {
        if (node != null && node.isObject() && node.has("payload") && !node.get("payload").isNull()) {
            return node.get("payload");
        }
        return node;
    }

    private JsonNode parseJsonOrTextNode(String rawBody) {
        if (rawBody == null) {
            return objectMapper.getNodeFactory().textNode("");
        }
        String trimmed = rawBody.trim();
        if (trimmed.isEmpty()) {
            return objectMapper.getNodeFactory().textNode("");
        }
        try {
            return objectMapper.readTree(trimmed);
        } catch (Exception ignored) {
            return objectMapper.getNodeFactory().textNode(rawBody);
        }
    }

    private void saveAssetCache(String versionCode, String relativePath, byte[] bytes, String contentType) {
        AssetCache asset = assetCacheRepository.findByVersionCodeAndRelativePath(versionCode, relativePath)
                .orElse(AssetCache.builder()
                        .versionCode(versionCode)
                        .relativePath(relativePath)
                        .build());

        asset.setContent(bytes);
        asset.setContentType(contentType);
        AssetCache saved = assetCacheRepository.save(asset);
        log.info("Saved asset to DB: id={} version={} relativePath={} contentType={} sizeBytes={}",
                saved.getId(), versionCode, relativePath, contentType, bytes.length);
    }

    private String resolveTextContentType(String type, boolean isTextual) {
        String t = type != null ? type.toLowerCase(Locale.ROOT) : "";
        return switch (t) {
            case "css", "style", "styles" -> "text/css; charset=UTF-8";
            case "js", "script", "scripts" -> "application/javascript; charset=UTF-8";
            case "html", "fragment", "fragments" -> "text/html; charset=UTF-8";
            case "json", "data" -> "application/json; charset=UTF-8";
            default -> isTextual ? "text/plain; charset=UTF-8" : "application/json; charset=UTF-8";
        };
    }

    private String resolveTextExtension(String type, boolean isTextual) {
        String t = type != null ? type.toLowerCase(Locale.ROOT) : "";
        return switch (t) {
            case "css", "style", "styles" -> ".css";
            case "js", "script", "scripts" -> ".js";
            case "html", "fragment", "fragments" -> ".html";
            case "json", "data" -> ".json";
            default -> isTextual ? ".txt" : ".json";
        };
    }

    private String extensionFromMime(String mime, String type) {
        String lowerMime = mime != null ? mime.toLowerCase(Locale.ROOT) : "";
        if (lowerMime.contains("png")) return ".png";
        if (lowerMime.contains("jpeg") || lowerMime.contains("jpg")) return ".jpg";
        if (lowerMime.contains("webp")) return ".webp";
        if (lowerMime.contains("gif")) return ".gif";
        if (lowerMime.contains("svg")) return ".svg";
        if (lowerMime.contains("mp3") || lowerMime.contains("mpeg")) return ".mp3";
        if (lowerMime.contains("wav")) return ".wav";
        if (lowerMime.contains("ogg")) return ".ogg";
        if (lowerMime.contains("woff2")) return ".woff2";
        if (lowerMime.contains("woff")) return ".woff";
        if (lowerMime.contains("pdf")) return ".pdf";

        String t = type != null ? type.toLowerCase(Locale.ROOT) : "";
        return switch (t) {
            case "son", "audio", "sound" -> ".mp3";
            case "font", "fonts" -> ".woff2";
            default -> ".bin";
        };
    }
}