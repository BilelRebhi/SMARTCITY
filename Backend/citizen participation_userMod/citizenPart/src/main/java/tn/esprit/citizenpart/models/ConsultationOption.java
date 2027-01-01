package tn.esprit.citizenpart.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "consultation_options", uniqueConstraints =
        @UniqueConstraint(name = "uk_options_id_consultation", columnNames = {"id", "consultation_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConsultationOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultation_id", nullable = false, updatable = false)
    private Consultation consultation;

    @Column(nullable = false)
    private String label;

    public ConsultationOption(Consultation consultation, String label) {
        this.consultation = consultation;
        this.label = label;
    }
}
