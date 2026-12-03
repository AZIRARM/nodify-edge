package com.nodify.edge.models;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(indexes = @Index(name = "idx_asset_version_path", columnList = "version_code, relative_path"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String versionCode;

    @Column(nullable = false)
    private String relativePath; // ex: style/node-uuid.css

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(columnDefinition = "bytea", nullable = false)
    private byte[] content;

    private String contentType; // ex: text/css, application/javascript

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}