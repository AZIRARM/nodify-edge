package com.nodify.edge.endpoints;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.nodify.edge.handlers.AssetSyncHandler;
import com.nodify.edge.models.AppVersion;
import com.nodify.edge.models.AssetCache;
import com.nodify.edge.repositories.AppVersionRepository;
import com.nodify.edge.repositories.AssetAccessLogRepository;
import com.nodify.edge.repositories.AssetCacheRepository;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequestMapping("/admin/versions")
@RequiredArgsConstructor
@Hidden
public class AdminVersionEndpoint {

    private final AppVersionRepository versionRepository;
    private final AssetCacheRepository assetCacheRepository;
    private final AssetAccessLogRepository accessLogRepository;
    private final AssetSyncHandler assetSyncService;

    @GetMapping
    public String listVersions(Model model) {
        List<AppVersion> versions = versionRepository.findAll();
        Map<String, List<AssetCache>> filesByVersion = new LinkedHashMap<>();

        for (AppVersion version : versions) {
            filesByVersion.put(
                    version.getVersionCode(),
                    assetCacheRepository.findByVersionCodeOrderByRelativePathAsc(version.getVersionCode())
            );
        }

        model.addAttribute("versions", versions);
        model.addAttribute("filesByVersion", filesByVersion);
        model.addAttribute("newVersion", new AppVersion());
        model.addAttribute("activeTab", "versions");

        populateStats(model);

        return "versions/list";
    }

    @GetMapping("/stats")
    @ResponseBody
    public Map<String, Object> statsJson() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24h = now.minusHours(24);
        LocalDateTime last7d = now.minusDays(7);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRequests", accessLogRepository.count());
        stats.put("totalBytes", accessLogRepository.sumFileSize());
        stats.put("activeVersionsCount", versionRepository.findByStatus("ACTIVE").size());
        stats.put("requests24h", accessLogRepository.countByCreatedAtAfter(last24h));
        stats.put("requests7d", accessLogRepository.countByCreatedAtAfter(last7d));
        stats.put("bytes24h", accessLogRepository.sumFileSizeSince(last24h));
        stats.put("bytes7d", accessLogRepository.sumFileSizeSince(last7d));
        stats.put("clientCounts", toMap(accessLogRepository.countGroupedByClientType()));
        stats.put("versionCounts", toMap(accessLogRepository.countGroupedByVersion()));
        stats.put("topAssets", toMap(accessLogRepository.topAssetPaths(PageRequest.of(0, 10))));
        stats.put("topReferers", toMap(accessLogRepository.topReferers(PageRequest.of(0, 10))));
        return stats;
    }

    private void populateStats(Model model) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24h = now.minusHours(24);
        LocalDateTime last7d = now.minusDays(7);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRequests", accessLogRepository.count());
        stats.put("totalBandwidthFormatted", accessLogRepository.sumFileSize());
        stats.put("activeVersionsCount", versionRepository.findByStatus("ACTIVE").size());
        model.addAttribute("stats", stats);
        model.addAttribute("requests24h", accessLogRepository.countByCreatedAtAfter(last24h));
        model.addAttribute("requests7d", accessLogRepository.countByCreatedAtAfter(last7d));
        model.addAttribute("bytes24h", accessLogRepository.sumFileSizeSince(last24h));
        model.addAttribute("bytes7d", accessLogRepository.sumFileSizeSince(last7d));
        model.addAttribute("clientCounts", toMap(accessLogRepository.countGroupedByClientType()));
        model.addAttribute("versionCounts", toMap(accessLogRepository.countGroupedByVersion()));
        model.addAttribute("topAssets", toMap(accessLogRepository.topAssetPaths(PageRequest.of(0, 10))));
        model.addAttribute("topReferers", toMap(accessLogRepository.topReferers(PageRequest.of(0, 10))));
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            Object key = row[0];
            Object value = row[1];
            String keyStr = key == null ? "N/A" : key.toString();
            long count = value instanceof Number ? ((Number) value).longValue() : 0L;
            result.put(keyStr, count);
        }
        return result;
    }

    @PostMapping("/save")
    public String saveVersion(@ModelAttribute AppVersion version) {
        version.setStatus("ACTIVE");
        assetSyncService.saveAndSyncVersion(version);
        return "redirect:/admin/versions";
    }

    @PostMapping("/update")
    public String updateVersion(@ModelAttribute AppVersion version) {
        try {
            assetSyncService.updateAndSyncVersion(version);
        } catch (Exception e) {
            log.error("Failed to update version id={}: {}", version.getId(), e.getMessage());
        }
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/delete")
    public String deleteVersion(@PathVariable Long id) {
        try {
            assetSyncService.deleteVersion(id);
        } catch (Exception e) {
            log.error("Failed to delete version id={}: {}", id, e.getMessage());
        }
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/publish")
    public String publishVersion(@PathVariable Long id) {
        AppVersion version = versionRepository.findById(id).orElseThrow();
        version.setStatus("ACTIVE");
        versionRepository.save(version);
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/sync")
    public String forceSync(@PathVariable Long id) {
        AppVersion version = versionRepository.findById(id).orElseThrow();
        assetSyncService.fetchConfigFromNodify(version);
        versionRepository.save(version);
        assetSyncService.downloadAndCacheAssets(version);
        return "redirect:/admin/versions";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleVersionActive(@PathVariable Long id) {
        AppVersion version = versionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Version not found: " + id));
        boolean currentlyActive = "ACTIVE".equalsIgnoreCase(version.getStatus());
        version.setStatus(currentlyActive ? "DISABLED" : "ACTIVE");
        versionRepository.save(version);
        log.info("Toggled version id={} code={} status={}",
                version.getId(), version.getVersionCode(), version.getStatus());
        return "redirect:/admin/versions";
    }
}