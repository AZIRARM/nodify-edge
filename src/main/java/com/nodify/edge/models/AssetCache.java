package com.nodify.edge.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "asset_caches", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"version_code", "relative_path"})
})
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

    @Lob
    @Column(columnDefinition = "BYTEA", nullable = false)
    private byte[] content; // Le contenu binaire ou textuel encodé en octets

    private String contentType; // ex: text/css, application/javascript

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}