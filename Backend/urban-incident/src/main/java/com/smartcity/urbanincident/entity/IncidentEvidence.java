package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Digital Evidence Integrity: every uploaded photo gets a SHA-256 fingerprint
 * and a perceptual hash, so reused/fake evidence can be flagged for the agent.
 * Absence of metadata never means "fake" — status is informational only.
 */
@Entity
@Table(name = "incident_evidence")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IncidentEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_id", nullable = false)
    private Long incidentId;

    @Column(nullable = false)
    private String fileUrl;

    private String fileHash;        // SHA-256 hex
    private String perceptualHash;  // dHash hex (64 bits)

    /** VERIFIED | DUPLICATE_EXACT | SIMILAR_IMAGE | LOCATION_MISMATCH | UNVERIFIED_SOURCE */
    @Column(nullable = false)
    private String verificationStatus;

    @Column(columnDefinition = "TEXT")
    private String notes;

    private Double latitude;
    private Double longitude;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        uploadedAt = LocalDateTime.now();
    }
}
