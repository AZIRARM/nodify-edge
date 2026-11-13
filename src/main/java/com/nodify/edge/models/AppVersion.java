package com.nodify.edge.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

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
    private String versionCode; // Ex: v1.2.0, staging-rc1

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String status = "DRAFT"; // DRAFT, ACTIVE, DEPRECATED

    // Les codes-nœuds Nodify pointant vers les contenus distants
    @Column(length = 255)
    private String cssNodeCode;

    @Column(length = 255)
    private String jsNodeCode;

    @Column(length = 255)
    private String fragmentsNodeCode;

    @Column(length = 255)
    private String pluginsNodeCode;

    @Column(length = 255)
    private String imagesNodeCode;

    @Column(length = 255)
    private String iconsNodeCode;

    /**
     * Variables d'environnement de la version stockées nativement 
     * en format JSONB dans PostgreSQL pour un accès ultra-rapide et modifiable.
     */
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
}