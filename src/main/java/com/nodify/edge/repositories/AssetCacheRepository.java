package com.nodify.edge.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.nodify.edge.models.AssetCache;

@Repository
public interface AssetCacheRepository extends JpaRepository<AssetCache, Long> {
    Optional<AssetCache> findByVersionCodeAndRelativePath(String versionCode, String relativePath);
}