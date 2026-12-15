package com.smartcity.urbanincident.entity;

import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "work_orders")
@Data
@EqualsAndHashCode(exclude = {"incident", "intervention"})
@ToString(exclude = {"incident", "intervention"})
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrder {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Enumerated(EnumType.STRING)
    private Priority priority;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus status = WorkOrderStatus.PENDING;
    
    @Column(name = "planned_date")
    private LocalDate plannedDate;
    
    @Column(name = "start_time")
    private LocalTime startTime;
    
    @Column(name = "estimated_duration")
    private Integer estimatedDuration; // in minutes
    
    @Column(name = "technician_id")
    private Long technicianId;

    /** Nearby incidents grouped into this same intervention (same visit). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "work_order_linked_incidents", joinColumns = @JoinColumn(name = "work_order_id"))
    @Column(name = "linked_incident_id")
    private java.util.List<Long> linkedIncidentIds = new java.util.ArrayList<>();
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;
    
    @OneToOne(mappedBy = "workOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private Intervention intervention;
}
