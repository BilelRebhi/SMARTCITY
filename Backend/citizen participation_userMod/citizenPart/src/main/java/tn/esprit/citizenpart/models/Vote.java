package tn.esprit.citizenpart.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "votes", uniqueConstraints =
        @UniqueConstraint(name = "uk_votes_citizen_consultation", columnNames = {"citizen_id", "consultation_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false, updatable = false)
    private Citizen citizen;

    // The composite foreign key keeps the vote and its option in the same consultation.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns(value = {
            @JoinColumn(name = "option_id", referencedColumnName = "id", nullable = false, updatable = false),
            @JoinColumn(name = "consultation_id", referencedColumnName = "consultation_id", nullable = false, updatable = false)
    }, foreignKey = @ForeignKey(name = "fk_votes_option_consultation"))
    private ConsultationOption option;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime votedAt;

    public Vote(Citizen citizen, ConsultationOption option) {
        this.citizen = citizen;
        this.option = option;
    }

    public Consultation getConsultation() {
        return option.getConsultation();
    }
}
