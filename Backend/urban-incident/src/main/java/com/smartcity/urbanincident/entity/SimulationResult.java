package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Computed consequences of a simulation run (stored, comparable before/after). */
@Entity
@Table(name = "simulation_results")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimulationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "scenario_id", nullable = false)
    private Long scenarioId;

    private Integer alternativeRouteCount;
    private Integer nearbyFacilityCount;
    private Integer affectedWorkOrders;
    private Integer nearbyIncidents;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "simulation_alternatives", joinColumns = @JoinColumn(name = "result_id"))
    @Column(name = "asset_code")
    private List<String> alternativeAssetCodes = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "simulation_suggestions", joinColumns = @JoinColumn(name = "result_id"))
    @Column(name = "suggestion")
    private List<String> suggestions = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
