package com.campusverse.smartmobility.entity;

import com.campusverse.smartmobility.enums.RoadStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "road_segments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoadSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoadStatus status;

    @OneToMany(mappedBy = "roadSegment", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TrafficCondition> trafficConditions = new ArrayList<>();
}
