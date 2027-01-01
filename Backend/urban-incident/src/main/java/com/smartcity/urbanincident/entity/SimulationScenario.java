package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A virtual what-if scenario (never applied to the real city until approved through the normal process). */
@Entity
@Table(name = "simulation_scenarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimulationScenario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** ROAD_CLOSURE | MULTIPLE_REPAIRS | INFRASTRUCTURE_FAILURE | NEW_FACILITY | EMERGENCY_ACCESS | MAINTENANCE_PLANNING */
    @Column(nullable = false)
    private String actionType;

    @Column(name = "asset_id")
    private Long assetId;

    @Column(name = "incident_id")
    private Long incidentId;

    private Integer durationDays;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    /** DRAFT | RUNNING | COMPLETED | APPROVED | DISCARDED */
    @Column(nullable = false)
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
