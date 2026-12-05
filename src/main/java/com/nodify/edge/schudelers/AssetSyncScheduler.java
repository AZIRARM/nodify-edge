package com.nodify.edge.schudelers;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.nodify.edge.handlers.AssetSyncHandler;
import com.nodify.edge.models.AppVersion;
import com.nodify.edge.repositories.AppVersionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AssetSyncScheduler {

    private final AppVersionRepository versionRepository;
    private final AssetSyncHandler assetSyncHandler;

    @Scheduled(fixedRate = 1800000)
    public void syncAllActiveVersions() {
        log.info("Lancement de la synchronisation automatique programmée des versions...");
        
        List<AppVersion> versions = versionRepository.findAll();
        for (AppVersion version : versions) {
            try {
                log.info("Vérification et synchronisation de la version : {}", version.getVersionCode());
                
                // 1. Récupérer le JSON complet (Assets + Sécurité) depuis Nodify
                assetSyncHandler.fetchConfigFromNodify(version);
                
                // 2. Sauvegarder la config (y compris securityConfig) en base
                versionRepository.save(version);
                
                // 3. Télécharger les assets
                assetSyncHandler.downloadAndCacheAssets(version);
                
            } catch (Exception e) {
                log.error("Échec de la synchro automatique pour la version {} : {}", version.getVersionCode(), e.getMessage());
            }
        }
        
        log.info("Synchronisation automatique programmée terminée.");
    }
}