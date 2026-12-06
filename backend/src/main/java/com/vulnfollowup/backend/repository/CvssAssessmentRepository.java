package com.vulnfollowup.backend.repository;

import com.vulnfollowup.backend.model.CvssAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CvssAssessmentRepository extends JpaRepository<CvssAssessment, Long> {

    List<CvssAssessment> findByVulnerabilityIdIn(Collection<String> vulnerabilityIds);

    Optional<CvssAssessment> findByVulnerabilityId(String vulnerabilityId);
}
