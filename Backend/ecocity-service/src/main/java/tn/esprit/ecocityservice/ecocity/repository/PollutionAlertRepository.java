package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PollutionAlertRepository extends JpaRepository<PollutionAlert, Long> {

    List<PollutionAlert> findByStatus(AlertStatus status);

    List<PollutionAlert> findByMeasurementStationZoneIdAndStatus(Long zoneId, AlertStatus status);

    /** Business rule: only one OPEN alert per station and indicator. */
    boolean existsByMeasurementStationIdAndIndicatorAndStatus(
            Long stationId, Indicator indicator, AlertStatus status);
}
