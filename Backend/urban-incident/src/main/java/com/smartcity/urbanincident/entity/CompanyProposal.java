package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A company's offer for a ServiceRequest, compared by the municipality. */
@Entity
@Table(name = "company_proposals")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service_request_id", nullable = false)
    private Long serviceRequestId;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    private BigDecimal estimatedPrice;
    private Integer estimatedDays;
    private Integer teamSize;

    @Column(columnDefinition = "TEXT")
    private String method;

    private boolean certified = true;

    @Column(columnDefinition = "TEXT")
    private String documents;

    /** SUBMITTED | ACCEPTED | REJECTED */
    @Column(nullable = false)
    private String status = "SUBMITTED";

    private Integer evaluationScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
