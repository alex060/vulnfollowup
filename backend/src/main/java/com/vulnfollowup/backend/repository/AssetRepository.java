package com.vulnfollowup.backend.repository;

import com.vulnfollowup.backend.model.Asset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    List<Asset> findAllByOrderByIdAsc();

    boolean existsByNameIgnoreCaseAndEnvironmentIgnoreCase(String name, String environment);

    List<Asset> findByProviderIdAndStatusOrderByIdAsc(Long providerId, String status);
}