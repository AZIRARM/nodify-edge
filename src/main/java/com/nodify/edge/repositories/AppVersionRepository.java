package com.nodify.edge.repositories;

import com.nodify.edge.models.AppVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppVersionRepository extends JpaRepository<AppVersion, Long> {

    Optional<AppVersion> findByVersionCode(String versionCode);

    boolean existsByVersionCode(String versionCode);

    List<AppVersion> findByStatus(String status);
}