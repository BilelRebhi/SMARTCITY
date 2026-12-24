package com.campusverse.smartmobility.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "accessibility_feedbacks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessibilityFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String comment;

    @Column(nullable = false)
    private Integer rating;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accessible_place_id", nullable = false)
    private AccessiblePlace accessiblePlace;
}
