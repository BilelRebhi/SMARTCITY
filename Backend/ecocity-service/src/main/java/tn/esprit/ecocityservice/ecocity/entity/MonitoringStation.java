package tn.esprit.ecocityservice.ecocity.entity;

import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.StationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

/** A virtual station placed in a zone that records readings. */
@Entity
@Table(name = "monitoring_stations")
@Getter
@Setter
@NoArgsConstructor
public class MonitoringStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StationStatus status = StationStatus.ACTIVE;

    /** How often the station produces a reading (300 s = every 5 minutes). */
    @Column(nullable = false)
    private Integer samplingIntervalSec = 300;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    /**
     * Produces one simulated reading for a random indicator (PM2.5, PM10, NO2, CO2 or noise).
     * The reading is checked with {@link Measurement#validate()} before it is returned.
     */
    public Measurement generateReading() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Indicator[] indicators = Indicator.values();
        Indicator indicator = indicators[random.nextInt(indicators.length)];

        double value = switch (indicator) {
            case PM2_5 -> random.nextDouble(0, 80);
            case PM10 -> random.nextDouble(0, 150);
            case NO2 -> random.nextDouble(0, 200);
            case CO2 -> random.nextDouble(350, 1500);
            case NOISE_DB -> random.nextDouble(30, 100);
        };

        Measurement measurement = new Measurement();
        measurement.setIndicator(indicator);
        measurement.setValue(Math.round(value * 10) / 10.0);
        measurement.setUnit(indicator.getUnit());
        measurement.setRecordedAt(LocalDateTime.now());
        measurement.setStation(this);
        measurement.validate();
        return measurement;
    }
}
