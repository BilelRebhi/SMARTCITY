package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A maintenance need published by the municipality to pre-qualified companies. */
@Entity
@Table(name = "service_requests")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(name = "incident_id")
    private Long incidentId;

    @Column(nullable = false)
    private String specialty;

    @Column(nullable = false)
    private String priority = "HIGH";

    private String location;

    @Column(columnDefinition = "TEXT")
    private String expectedIntervention;

    private BigDecimal maxBudget;

    private LocalDateTime submissionDeadline;

    /** PUBLISHED | PROPOSAL_RECEIVED | UNDER_EVALUATION | AWARDED | IN_PROGRESS | COMPLETED | CANCELLED | EXPIRED */
    @Column(nullable = false)
    private String status = "PUBLISHED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
