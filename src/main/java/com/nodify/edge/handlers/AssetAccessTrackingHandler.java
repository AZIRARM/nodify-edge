package com.nodify.edge.handlers;

import java.util.Locale;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.nodify.edge.models.AssetAccessEvent;
import com.nodify.edge.models.AssetAccessLog;
import com.nodify.edge.repositories.AssetAccessLogRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetAccessTrackingHandler {

    private final AssetAccessLogRepository accessLogRepository;

    @Async
    public void track(AssetAccessEvent event, String userAgent) {
        try {
            String clientType = detectClientType(userAgent);
            AssetAccessLog entry = AssetAccessLog.builder()
                    .versionCode(event.getVersionCode())
                    .assetPath(event.getAssetPath())
                    .fileSize(event.getFileSize())
                    .clientType(clientType)
                    .referer(truncate(event.getReferer(), 500))
                    .clientIp(truncate(event.getClientIp(), 100))
                    .userAgent(truncate(userAgent, 500))
                    .build();
            accessLogRepository.save(entry);
        } catch (Exception e) {
            log.warn("Échec de l'enregistrement de l'accès asset : {}", e.getMessage());
        }
    }

    public String detectClientType(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "UNKNOWN";
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);

        if (ua.contains("bot") || ua.contains("spider") || ua.contains("crawler")
                || ua.contains("curl") || ua.contains("wget") || ua.contains("postman")) {
            return "BOT";
        }
        if (ua.contains("okhttp") || ua.contains("java/") || ua.contains("python")
                || ua.contains("axios") || ua.contains("node-fetch") || ua.contains("restsharp")) {
            return "API";
        }
        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")
                || ua.contains("ipad") || ua.contains("ipod") || ua.contains("webview")) {
            return "MOBILE";
        }
        if (ua.contains("mozilla") || ua.contains("chrome") || ua.contains("safari")
                || ua.contains("firefox") || ua.contains("edg")) {
            return "BROWSER";
        }
        return "UNKNOWN";
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}