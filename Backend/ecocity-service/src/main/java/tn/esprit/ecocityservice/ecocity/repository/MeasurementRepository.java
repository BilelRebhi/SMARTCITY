package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {

    boolean existsByStationId(Long stationId);

    List<Measurement> findByStationZoneId(Long zoneId);

    List<Measurement> findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
            Long zoneId, Indicator indicator, MeasurementQuality quality, LocalDateTime from, LocalDateTime to);
}
