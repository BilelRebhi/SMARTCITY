package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Emergency Mitigation Manager: temporary protective action put in place
 * while the permanent repair is pending (signs, barriers, access restriction…).
 */
@Entity
@Table(name = "safety_measures")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SafetyMeasure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_id", nullable = false)
    private Long incidentId;

    /** WARNING_SIGNS | TEMPORARY_BARRIERS | ACCESS_RESTRICTION | URGENT_INSPECTION | OTHER */
    @Column(nullable = false)
    private String measureType;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** REQUESTED | IN_PROGRESS | COMPLETED | CANCELLED */
    @Column(nullable = false)
    private String status = "REQUESTED";

    private String responsible;

    private LocalDateTime deadline;
    private LocalDateTime completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        if ("COMPLETED".equals(status) && completedAt == null) {
            completedAt = LocalDateTime.now();
        }
    }
}
