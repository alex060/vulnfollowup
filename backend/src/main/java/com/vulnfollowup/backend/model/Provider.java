package com.vulnfollowup.backend.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "providers")
public class Provider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String service;

    @Column(nullable = false, length = 10)
    private String criticality;

    @Column(name = "contract_reference", length = 50)
    private String contractReference;

    @Column(length = 150)
    private String contact;

    @Column(name = "last_review")
    private LocalDate lastReview;

    @Column(nullable = false)
    private boolean active = true;

    public Provider() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getCriticality() { return criticality; }
    public void setCriticality(String criticality) { this.criticality = criticality; }

    public String getContractReference() { return contractReference; }
    public void setContractReference(String contractReference) { this.contractReference = contractReference; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public LocalDate getLastReview() { return lastReview; }
    public void setLastReview(LocalDate lastReview) { this.lastReview = lastReview; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}