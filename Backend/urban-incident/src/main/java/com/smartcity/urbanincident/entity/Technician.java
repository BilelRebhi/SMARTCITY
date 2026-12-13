package com.smartcity.urbanincident.entity;

import com.smartcity.urbanincident.enums.DutyStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "technicians")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Technician {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String specialty;
    private String phone;

    @Column(nullable = false)
    private boolean available = true;

    /** UI accent color used by the frontend avatar (e.g. "#00C2FF"). */
    private String avatarColor;

    /** Free / Busy (on the way) / On site / Off duty — `available` mirrors dutyStatus != OFF_DUTY. */
    @Enumerated(EnumType.STRING)
    @Column(name = "duty_status", nullable = false)
    private DutyStatus dutyStatus = DutyStatus.FREE;

    @PrePersist
    @PreUpdate
    protected void syncAvailability() {
        if (dutyStatus == null) {
            dutyStatus = DutyStatus.FREE;
        }
        available = dutyStatus != DutyStatus.OFF_DUTY;
    }
}
