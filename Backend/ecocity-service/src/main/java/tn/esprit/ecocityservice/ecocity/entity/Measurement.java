package tn.esprit.ecocityservice.ecocity.entity;

import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One reading of a pollutant or of the noise level. Exposed by the API as a "reading". */
@Entity
@Table(name = "measurements")
@Getter
@Setter
@NoArgsConstructor
public class Measurement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Indicator indicator;

    @Column(name = "measured_value", nullable = false)
    private Double value;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeasurementQuality quality = MeasurementQuality.VALID;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private MonitoringStation station;

    /**
     * Checks the value, unit and timestamp and sets the quality:
     * INVALID if something is missing, negative, in the future or in the wrong unit,
     * SUSPECT if the value is physically unlikely, VALID otherwise.
     * Returns true when the reading can be used (VALID or SUSPECT).
     */
    public boolean validate() {
        if (indicator == null || value == null || value < 0 || recordedAt == null
                || recordedAt.isAfter(LocalDateTime.now())
                || !indicator.getUnit().equals(unit)) {
            quality = MeasurementQuality.INVALID;
            return false;
        }
        double suspectAbove = switch (indicator) {
            case PM2_5 -> 500;
            case PM10 -> 600;
            case NO2 -> 1000;
            case CO2 -> 5000;
            case NOISE_DB -> 140;
        };
        quality = value > suspectAbove ? MeasurementQuality.SUSPECT : MeasurementQuality.VALID;
        return true;
    }
}
