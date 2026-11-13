package com.nodify.edge.handlers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import com.nodify.edge.models.AppVersion;
import com.nodify.edge.models.AssetCache;
import com.nodify.edge.models.ContentNode;
import com.nodify.edge.models.ContentTypeEnum;
import com.nodify.edge.repositories.AppVersionRepository;
import com.nodify.edge.repositories.AssetCacheRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetSyncHandler {

    private final AppVersionRepository versionRepository;
    private final AssetCacheRepository assetCacheRepository;
    private final WebClient nodifyWebClient;

    @Transactional
    public AppVersion saveAndSyncVersion(AppVersion version) {
        AppVersion savedVersion = versionRepository.save(version);
        downloadAndCacheAssetsAsync(savedVersion.getId());
        return savedVersion;
    }

    @Transactional
    public AppVersion duplicateVersion(String sourceCode, String newCode) {
        log.info("Début duplication : source={} cible={}", sourceCode, newCode);

        AppVersion source = versionRepository.findByVersionCode(sourceCode)
                .orElseThrow(() -> new IllegalArgumentException("Version source introuvable : " + sourceCode));

        if (versionRepository.existsByVersionCode(newCode)) {
            throw new IllegalArgumentException("La version cible existe déjà : " + newCode);
        }

        AppVersion clone = AppVersion.builder()
                .versionCode(newCode)
                .status("DRAFT")
                .cssNodeCode(source.getCssNodeCode())
                .jsNodeCode(source.getJsNodeCode())
                .fragmentsNodeCode(source.getFragmentsNodeCode())
                .pluginsNodeCode(source.getPluginsNodeCode())
                .imagesNodeCode(source.getImagesNodeCode())
                .iconsNodeCode(source.getIconsNodeCode())
                .envVars(source.getEnvVars() != null ? new HashMap<>(source.getEnvVars()) : new HashMap<>())
                .build();

        AppVersion savedClone = versionRepository.save(clone);
        log.info("Version clonée en BDD : id={} code={}", savedClone.getId(), savedClone.getVersionCode());

        downloadAndCacheAssetsAsync(savedClone.getId());

        return savedClone;
    }

    @Async
    public void downloadAndCacheAssetsAsync(Long versionId) {
        versionRepository.findById(versionId).ifPresent(this::downloadAndCacheAssets);
    }

    public void downloadAndCacheAssets(AppVersion version) {
        log.info("Démarrage de la synchro asynchrone en BDD pour la version : {}", version.getVersionCode());

        syncNodeGroup(version.getVersionCode(), version.getCssNodeCode());
        syncNodeGroup(version.getVersionCode(), version.getJsNodeCode());
        syncNodeGroup(version.getVersionCode(), version.getFragmentsNodeCode());
        syncNodeGroup(version.getVersionCode(), version.getPluginsNodeCode());
        syncNodeGroup(version.getVersionCode(), version.getImagesNodeCode());
        syncNodeGroup(version.getVersionCode(), version.getIconsNodeCode());

        version.setLastSyncedAt(LocalDateTime.now());
        versionRepository.save(version);
        log.info("Synchro asynchrone en BDD terminée pour la version : {}", version.getVersionCode());
    }

    private void syncNodeGroup(String versionCode, String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) return;

        try {
            List<ContentNode> nodes = nodifyWebClient.get()
                    .uri("/api/content-nodes/by-code/{code}", nodeCode)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<ContentNode>>() {})
                    .block();

            if (nodes != null) {
                for (ContentNode node : nodes) {
                    processAndStoreContentNode(versionCode, node);
                }
            }
        } catch (Exception e) {
            log.error("Échec de l'appel API pour le groupe de nœuds {} : {}", nodeCode, e.getMessage());
        }
    }

    private void processAndStoreContentNode(String versionCode, ContentNode node) {
        try {
            byte[] bytesToStore;
            String contentTypeHeader;
            String relativePath;

            if (node.getType() == ContentTypeEnum.FILE || node.getType() == ContentTypeEnum.PICTURE) {
                var file = node.getFile();
                if (file != null && file.getData() != null) {
                    bytesToStore = Base64.getDecoder().decode(file.getData());
                    contentTypeHeader = file.getType() != null ? file.getType() : "application/octet-stream";
                    relativePath = node.getType().name().toLowerCase() + "/" + (file.getName() != null ? file.getName() : node.getCode() + ".bin");
                } else {
                    return;
                }
            } else {
                String textContent = node.getContent() != null ? node.getContent() : "";
                bytesToStore = textContent.getBytes(StandardCharsets.UTF_8);
                contentTypeHeader = resolveContentTypeHeader(node.getType());
                relativePath = resolveRelativePath(node);
            }

            AssetCache asset = assetCacheRepository.findByVersionCodeAndRelativePath(versionCode, relativePath)
                    .orElse(AssetCache.builder()
                            .versionCode(versionCode)
                            .relativePath(relativePath)
                            .build());

            asset.setContent(bytesToStore);
            asset.setContentType(contentTypeHeader);
            assetCacheRepository.save(asset);

            log.debug("Asset persisté en BDD : {}/{}", versionCode, relativePath);
        } catch (Exception e) {
            log.error("Échec du stockage BDD du ContentNode {} : {}", node.getCode(), e.getMessage());
        }
    }

    private String resolveContentTypeHeader(ContentTypeEnum type) {
        if (type == null) return "text/plain";
        return switch (type) {
            case STYLE -> "text/css";
            case SCRIPT -> "application/javascript";
            case HTML -> "text/html";
            case JSON, DATA -> "application/json";
            case XML -> "application/xml";
            default -> "text/plain";
        };
    }

    private String resolveRelativePath(ContentNode node) {
        String folder = node.getType() != null ? node.getType().name().toLowerCase() : "misc";
        String extension = switch (node.getType()) {
            case STYLE -> ".css";
            case SCRIPT -> ".js";
            case HTML -> ".html";
            case JSON, DATA -> ".json";
            default -> ".txt";
        };
        return folder + "/" + node.getCode() + extension;
    }
}