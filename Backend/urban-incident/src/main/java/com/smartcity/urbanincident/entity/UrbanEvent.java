package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Root Cause Detective: a detected common-cause event grouping several
 * incidents (not duplicates — different problems, one likely cause).
 * Incidents keep their identity and reference this event via urbanEventId.
 */
@Entity
@Table(name = "urban_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UrbanEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String eventType; // HEAVY_RAIN, POWER_OUTAGE, TRAFFIC_DISRUPTION, CONCURRENT_INCIDENTS

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String hypothesis;

    @Column(columnDefinition = "TEXT")
    private String suggestedAction;

    private String zone;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    /** DETECTED -> CONFIRMED / REJECTED by the responsible. */
    @Column(nullable = false)
    private String status = "DETECTED";

    private Double latitude;
    private Double longitude;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
