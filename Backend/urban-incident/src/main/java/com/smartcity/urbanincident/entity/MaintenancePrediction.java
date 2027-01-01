package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Predictive Maintenance: failure-risk estimate for one monitored asset (7-day horizon by default). */
@Entity
@Table(name = "maintenance_predictions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaintenancePrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(nullable = false)
    private int riskPercent;

    /** LOW | MONITORING | AT_RISK | CRITICAL */
    @Column(nullable = false)
    private String riskLevel;

    private Integer horizonDays = 7;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "prediction_factors", joinColumns = @JoinColumn(name = "prediction_id"))
    @Column(name = "factor")
    private List<String> contributingFactors = new ArrayList<>();

    @Column(nullable = false)
    private String createdBy = "MODEL"; // MODEL | IOT | MANUAL

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
