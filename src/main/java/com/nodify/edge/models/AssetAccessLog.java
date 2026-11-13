package com.nodify.edge.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "asset_access_logs", indexes = {
    @Index(name = "idx_aal_version", columnList = "versionCode"),
    @Index(name = "idx_aal_created", columnList = "createdAt"),
    @Index(name = "idx_aal_client", columnList = "clientType")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String versionCode;

    @Column(nullable = false, length = 500)
    private String assetPath;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false, length = 20)
    private String clientType;

    @Column(length = 500)
    private String referer;

    @Column(length = 100)
    private String clientIp;

    @Column(length = 500)
    private String userAgent;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}