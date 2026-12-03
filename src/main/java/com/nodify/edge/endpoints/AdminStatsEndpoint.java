package com.nodify.edge.endpoints;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.nodify.edge.models.GlobalStatsDto;
import com.nodify.edge.repositories.AppVersionRepository;
import com.nodify.edge.repositories.AssetAccessLogRepository;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/stats")
@RequiredArgsConstructor
@Hidden
public class AdminStatsEndpoint {

    private final AssetAccessLogRepository accessLogRepository;
    private final AppVersionRepository versionRepository;

    @GetMapping
    public String dashboard(Model model) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24h = now.minusHours(24);
        LocalDateTime last7d = now.minusDays(7);

        long totalRequests = accessLogRepository.count();
        long totalBytes = accessLogRepository.sumFileSize();
        long activeVersions = versionRepository.findByStatus("ACTIVE").size();

        model.addAttribute("stats", new GlobalStatsDto(totalRequests, totalBytes, activeVersions));

        model.addAttribute("requests24h", accessLogRepository.countByCreatedAtAfter(last24h));
        model.addAttribute("requests7d", accessLogRepository.countByCreatedAtAfter(last7d));
        model.addAttribute("bytes24h", accessLogRepository.sumFileSizeSince(last24h));
        model.addAttribute("bytes7d", accessLogRepository.sumFileSizeSince(last7d));

        model.addAttribute("clientCounts", toMap(accessLogRepository.countGroupedByClientType()));
        model.addAttribute("versionCounts", toMap(accessLogRepository.countGroupedByVersion()));
        model.addAttribute("topAssets", toMap(accessLogRepository.topAssetPaths(PageRequest.of(0, 10))));
        model.addAttribute("topReferers", toMap(accessLogRepository.topReferers(PageRequest.of(0, 10))));

        model.addAttribute("recentLogs", accessLogRepository.findTop50ByOrderByCreatedAtDesc());

        model.addAttribute("activeTab", "stats");

        return "stats/dashboard";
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
}