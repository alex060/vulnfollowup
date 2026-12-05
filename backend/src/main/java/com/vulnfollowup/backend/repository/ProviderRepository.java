package com.vulnfollowup.backend.repository;

import com.vulnfollowup.backend.model.Provider;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderRepository extends JpaRepository<Provider, Long> {
}