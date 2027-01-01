package tn.esprit.ecocityservice.ecocity.entity;

import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Measurement limit for an indicator. Only one threshold per indicator can be active. */
@Entity
@Table(name = "thresholds")
@Getter
@Setter
@NoArgsConstructor
public class Threshold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Indicator indicator;

    @Column(nullable = false)
    private Double maxValue;

    @Column(nullable = false, length = 20)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ThresholdDirection direction = ThresholdDirection.ABOVE;

    @Column(nullable = false)
    private Boolean active = true;

    public boolean isBreached(double value) {
        ThresholdDirection resolvedDirection = direction == null
                ? ThresholdDirection.ABOVE
                : direction;
        return resolvedDirection == ThresholdDirection.BELOW
                ? value < maxValue
                : value > maxValue;
    }
}
