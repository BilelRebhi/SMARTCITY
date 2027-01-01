package tn.esprit.citizenpart.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "comments")
@Check(name = "ck_comments_one_target", constraints =
        "(proposal_id IS NOT NULL AND consultation_id IS NULL) OR "
        + "(proposal_id IS NULL AND consultation_id IS NOT NULL)")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false, updatable = false)
    private Citizen citizen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proposal_id", updatable = false)
    private CitizenProposal proposal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consultation_id", updatable = false)
    private Consultation consultation;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommentStatus status = CommentStatus.VISIBLE;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Comment(Citizen citizen, CitizenProposal proposal, String content) {
        this.citizen = citizen;
        this.proposal = Objects.requireNonNull(proposal, "proposal");
        this.content = content;
    }

    public Comment(Citizen citizen, Consultation consultation, String content) {
        this.citizen = citizen;
        this.consultation = Objects.requireNonNull(consultation, "consultation");
        this.content = content;
    }

    public CommentTargetType getTargetType() {
        return proposal != null ? CommentTargetType.PROPOSAL : CommentTargetType.CONSULTATION;
    }

    public Long getTargetId() {
        return proposal != null ? proposal.getId() : consultation.getId();
    }
}
