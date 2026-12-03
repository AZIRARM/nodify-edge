package com.nodify.edge.handlers;

import com.nodify.edge.models.AppVersion;
import com.nodify.edge.repositories.AppVersionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TraefikConfigHandler {

    private final AppVersionRepository versionRepository;

    @Value("${traefik.enabled:true}")
    private boolean traefikEnabled;

    @Value("${traefik.config-path:config/traefik_dynamic.yml}")
    private String configPath;

    @Value("${traefik.service-url:http://nodify-edge:1080}")
    private String serviceUrl;

    public void updateConfigurationSafely() {
        updateConfiguration();
    }

    public void updateConfiguration() {
        try {
            if (!traefikEnabled) {
                log.debug("Traefik integration disabled, skipping dynamic config update");
                return;
            }

            List<AppVersion> exposedVersions = versionRepository.findAll().stream()
                    .filter(AppVersion::isExposed)
                    .filter(v -> v.getExposureDomain() != null && !v.getExposureDomain().isBlank())
                    .toList();

            String yamlContent = buildDynamicConfigYaml(exposedVersions);
            Path targetPath = Path.of(configPath);
            Path parentDir = targetPath.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }

            Files.writeString(targetPath, yamlContent, StandardCharsets.UTF_8);
            log.info("Traefik dynamic configuration updated: {}", targetPath.toAbsolutePath());
        } catch (Exception e) {
            // Non-blocking fallback when Traefik target directory/file is unavailable
            log.warn("Traefik configuration update skipped/failed (non-blocking): {}", e.getMessage());
        }
    }

    private String buildDynamicConfigYaml(List<AppVersion> exposedVersions) {
        StringBuilder sb = new StringBuilder();
        sb.append("http:\n");
        sb.append("  routers:\n");

        boolean hasMiddlewares = false;

        for (AppVersion v : exposedVersions) {
            String safeId = sanitizeId(v.getVersionCode());
            String domain = escapeYaml(v.getExposureDomain().trim());
            String securityType = v.getSecurityType();

            sb.append("    router-").append(safeId).append(":\n");
            sb.append("      rule: \"Host(`").append(domain).append("`)\"\n");
            sb.append("      service: nodify-service\n");

            if ("JWT".equals(securityType) || "API_KEY".equals(securityType)) {
                hasMiddlewares = true;
                sb.append("      middlewares:\n");
                sb.append("        - auth-").append(safeId).append("\n");
            }
        }

        sb.append("  services:\n");
        sb.append("    nodify-service:\n");
        sb.append("      loadBalancer:\n");
        sb.append("        servers:\n");
        sb.append("          - url: \"").append(escapeYaml(serviceUrl)).append("\"\n");

        if (hasMiddlewares) {
            sb.append("  middlewares:\n");
            for (AppVersion v : exposedVersions) {
                String securityType = v.getSecurityType();
                String safeId = sanitizeId(v.getVersionCode());
                String mwName = "auth-" + safeId;
                String secretOrKey = v.getSecurityConfig() != null ? escapeYaml(v.getSecurityConfig()) : "";

                if ("JWT".equals(securityType)) {
                    sb.append("    ").append(mwName).append(":\n");
                    sb.append("      forwardAuth:\n");
                    sb.append("        address: \"http://nodify-edge:1080/api/auth/validate?secret=")
                            .append(secretOrKey).append("\"\n");
                } else if ("API_KEY".equals(securityType)) {
                    sb.append("    ").append(mwName).append(":\n");
                    sb.append("      headers:\n");
                    sb.append("        customRequestHeaders:\n");
                    sb.append("          X-API-Key: \"").append(secretOrKey).append("\"\n");
                }
            }
        }

        return sb.toString();
    }

    private String sanitizeId(String value) {
        if (value == null || value.isBlank()) {
            return "default";
        }
        return value.replaceAll("[^a-zA-Z0-9]", "-");
    }

    private String escapeYaml(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}