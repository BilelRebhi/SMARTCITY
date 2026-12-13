package com.smartcity.urbanincident.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "interventions")
@Data
@EqualsAndHashCode(exclude = {"workOrder"})
@ToString(exclude = {"workOrder"})
@NoArgsConstructor
@AllArgsConstructor
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_date_time")
    private LocalDateTime startDateTime;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "work_date")
    private LocalDate workDate;

    @Column(name = "work_description")
    private String workDescription;

    @Column(columnDefinition = "TEXT")
    private String result;

    private Integer progressPercent = 0;

    @Column(name = "technician_id", nullable = false)
    private Long technicianId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "intervention_photos", joinColumns = @JoinColumn(name = "intervention_id"))
    private List<String> resultPhotoUrls = new ArrayList<>();

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;
}
