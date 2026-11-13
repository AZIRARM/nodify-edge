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

    /**
     * S'exécute toutes les 30 minutes (modifiable via fixedRate ou cron).
     * Ici réglé à 30 minutes en millisecondes : 30 * 60 * 1000 = 1800000 ms
     * Ou utilise cron = "0 0 * * * *" pour toutes les heures.
     */
    @Scheduled(fixedRate = 1800000)
    public void syncAllActiveVersions() {
        log.info("Lancement de la synchronisation automatique programmée des versions...");
        
        List<AppVersion> versions = versionRepository.findAll();
        for (AppVersion version : versions) {
            try {
                log.info("Vérification et synchronisation de la version : {}", version.getVersionCode());
                assetSyncHandler.downloadAndCacheAssets(version);
            } catch (Exception e) {
                log.error("Échec de la synchro automatique pour la version {} : {}", version.getVersionCode(), e.getMessage());
            }
        }
        
        log.info("Synchronisation automatique programmée terminée.");
    }
}