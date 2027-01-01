package com.smartcity.urbanincident.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.Severity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "incidents")
@Data
@EqualsAndHashCode(exclude = {"workOrders", "resolutionConfirmation"})
@ToString(exclude = {"workOrders", "resolutionConfirmation"})
@NoArgsConstructor
@AllArgsConstructor
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IncidentCategory category = IncidentCategory.OTHER;

    @Column(name = "photo_urls")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incident_photos", joinColumns = @JoinColumn(name = "incident_id"))
    private List<String> photoUrls = new ArrayList<>();

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    private String address;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IncidentStatus status = IncidentStatus.REPORTED;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    @Column(name = "citizen_id", nullable = false)
    private Long citizenId;

    private String citizenName;

    @Column(columnDefinition = "TEXT")
    private String rejectionReason;

    private String reviewedBy;

    private LocalDateTime reviewedAt;

    /** SLA: set by the system when the agent accepts (priority decides the delay: CRITICAL 1d, HIGH 2d, MEDIUM 5d, LOW 10d). */
    @Column(name = "deadline_at")
    private LocalDateTime deadlineAt;

    /** How many citizens tapped "I see it too" on a nearby-duplicate warning. */
    @Column(name = "support_count", nullable = false)
    private int supportCount = 0;

    /** Number of failures at the same place/type within 6 months (current incident included when repaired before). */
    @Column(name = "recurrence_count", nullable = false)
    private int recurrenceCount = 1;

    @Column(name = "sla_10h_notified", nullable = false)
    private boolean sla10hNotified = false;

    @Column(name = "sla_overdue_notified", nullable = false)
    private boolean slaOverdueNotified = false;

    /** Root Cause Detective: common-cause UrbanEvent this incident probably belongs to. */
    @Column(name = "urban_event_id")
    private Long urbanEventId;

    /** Structured answers from the AI Guided Reporting assistant (JSON string). */
    @Column(name = "structured_details", columnDefinition = "TEXT")
    private String structuredDetails;

    /** Citizen tapped "Someone could get hurt" — jumps to the top of the agent queue with a safety warning. */
    @Column(name = "danger", nullable = false)
    private boolean danger = false;

    @JsonIgnore
    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkOrder> workOrders = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    private ResolutionConfirmation resolutionConfirmation;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        if (status == null) {
            status = IncidentStatus.REPORTED;
        }
        if (category == null) {
            category = IncidentCategory.OTHER;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
