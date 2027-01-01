
package com.urbanpulse.smartplacesservice.entity;

import com.urbanpulse.smartplacesservice.enums.RegistrationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "activity_registrations",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"citizen_id", "activity_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference to the external citizen microservice
    @NotBlank
    @Column(name = "citizen_id", nullable = false)
    private String citizenId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime registrationDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;

    private LocalDateTime cancelledAt;

    // Multiple registrations belong to one activity
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private CommunityActivity activity;
}
