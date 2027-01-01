
package com.urbanpulse.smartplacesservice.entity;

import com.urbanpulse.smartplacesservice.enums.ReservationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "facility_reservations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacilityReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference to the external citizen microservice
    @NotBlank
    @Column(nullable = false)
    private String citizenId;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime reservationDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.PENDING;

    @NotNull
    @Positive
    @Builder.Default
    @Column(nullable = false)
    private Integer numberOfParticipants = 1;

    @Column(length = 1000)
    private String cancellationReason;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime cancelledAt;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // Multiple reservations can reference one slot
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private AvailabilitySlot slot;
}
