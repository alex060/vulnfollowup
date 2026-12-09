package com.vulnfollowup.backend.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cvss_assessments")
public class CvssAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vulnerability_id", nullable = false, unique = true)
    private Vulnerability vulnerability;

    @Column(name = "cvss_version", nullable = false, length = 5)
    private String cvssVersion = "3.1";

    @Column(nullable = false, length = 100)
    private String vector;

    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal score;

    @Column(name = "severity", nullable = false, length = 12)
    private String severity;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessed_by", nullable = false)
    private User assessedBy;

    public CvssAssessment() {
    }

    @PrePersist
    protected void onCreate() {
        if (assessedAt == null) assessedAt = Instant.now();
    }

    public Long getId() { return id; }

    public Vulnerability getVulnerability() { return vulnerability; }
    public void setVulnerability(Vulnerability vulnerability) { this.vulnerability = vulnerability; }

    public String getCvssVersion() { return cvssVersion; }
    public void setCvssVersion(String cvssVersion) { this.cvssVersion = cvssVersion; }

    public String getVector() { return vector; }
    public void setVector(String vector) { this.vector = vector; }

    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Instant getAssessedAt() { return assessedAt; }
    public void setAssessedAt(Instant assessedAt) { this.assessedAt = assessedAt; }

    public User getAssessedBy() { return assessedBy; }
    public void setAssessedBy(User assessedBy) { this.assessedBy = assessedBy; }
}
