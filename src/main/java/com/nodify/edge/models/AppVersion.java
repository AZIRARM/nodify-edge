package com.nodify.edge.models;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "app_versions", indexes = {
    @Index(name = "idx_app_versions_code", columnList = "versionCode", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String versionCode;

    // Nodify content code used to fetch the JSON configuration from Nodify API
    @Column(length = 150)
    private String contentCode;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String status = "DRAFT";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, List<String>> assetCodes = new HashMap<>();

    @Column(name = "exposed", nullable = false)
    @ColumnDefault("false")
    private boolean exposed = false;

    @Column(length = 255)
    private String exposureDomain;

    @Column(length = 50)
    private String securityType;

    @Column(columnDefinition = "TEXT")
    private String securityConfig;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, String> envVars = new HashMap<>();

    private LocalDateTime lastSyncedAt;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public String getSecurityTypeLabel() {
        if (securityConfig == null || securityConfig.isBlank()) {
            return "None";
        }
        try {
            JsonNode node = new ObjectMapper().readTree(securityConfig);
            if (node.has("type")) {
                return node.get("type").asText().toUpperCase();
            }
        } catch (Exception ignored) {}
        return securityType != null ? securityType.toUpperCase() : "Unknown";
    }
}