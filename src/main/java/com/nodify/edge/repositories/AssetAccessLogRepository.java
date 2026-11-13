package com.nodify.edge.repositories;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.nodify.edge.models.AssetAccessLog;

@Repository
public interface AssetAccessLogRepository extends JpaRepository<AssetAccessLog, Long> {

    long countByCreatedAtAfter(LocalDateTime since);

    long countByClientType(String clientType);

    @Query("select coalesce(sum(a.fileSize), 0) from AssetAccessLog a")
    long sumFileSize();

    @Query("select coalesce(sum(a.fileSize), 0) from AssetAccessLog a where a.createdAt >= :since")
    long sumFileSizeSince(@Param("since") LocalDateTime since);

    @Query("select a.clientType, count(a) from AssetAccessLog a group by a.clientType")
    List<Object[]> countGroupedByClientType();

    @Query("select a.versionCode, count(a) from AssetAccessLog a group by a.versionCode order by count(a) desc")
    List<Object[]> countGroupedByVersion();

    @Query("select a.assetPath, count(a) from AssetAccessLog a group by a.assetPath order by count(a) desc")
    List<Object[]> topAssetPaths(Pageable pageable);

    @Query("select a.referer, count(a) from AssetAccessLog a where a.referer is not null and a.referer <> '' group by a.referer order by count(a) desc")
    List<Object[]> topReferers(Pageable pageable);

    List<AssetAccessLog> findTop50ByOrderByCreatedAtDesc();
}