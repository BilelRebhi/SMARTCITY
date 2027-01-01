package com.campusverse.smartmobility.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "accessible_places")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessiblePlace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String accessibilityType;

    @OneToMany(mappedBy = "accessiblePlace", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AccessibilityFeedback> feedbacks = new ArrayList<>();
}
