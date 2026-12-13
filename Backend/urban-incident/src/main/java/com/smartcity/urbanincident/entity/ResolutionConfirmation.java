package com.smartcity.urbanincident.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "resolution_confirmations")
@Data
@EqualsAndHashCode(exclude = {"incident"})
@ToString(exclude = {"incident"})
@NoArgsConstructor
@AllArgsConstructor
public class ResolutionConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "is_resolved", nullable = false)
    private Boolean isResolved;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    /** Who verified (usually the citizen who reported the incident). */
    private String confirmedBy;

    @Column(name = "confirmation_date", nullable = false)
    private LocalDateTime confirmationDate;

    @Column(name = "incident_id", nullable = false)
    private Long incidentId;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id", insertable = false, updatable = false)
    private Incident incident;

    @PrePersist
    protected void onCreate() {
        confirmationDate = LocalDateTime.now();
    }
}
