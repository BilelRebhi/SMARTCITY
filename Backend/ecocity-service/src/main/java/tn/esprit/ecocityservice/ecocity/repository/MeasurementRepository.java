package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MeasurementRepository extends JpaRepository<Measurement, Long> {

    /** History of a station (GET /api/stations/{id}/measurements). */
    List<Measurement> findByStationIdOrderByRecordedAtDesc(Long stationId);

    List<Measurement> findByStationIdAndIndicatorAndRecordedAtBetween(
            Long stationId, Indicator indicator, LocalDateTime from, LocalDateTime to);

    /** Readings of a zone over a period, used to compare zones and build reports. */
    List<Measurement> findByStationZoneIdAndIndicatorAndRecordedAtBetween(
            Long zoneId, Indicator indicator, LocalDateTime from, LocalDateTime to);
}
