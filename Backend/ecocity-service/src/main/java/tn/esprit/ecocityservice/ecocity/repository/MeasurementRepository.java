package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface MeasurementRepository extends JpaRepository<Measurement, Long>, JpaSpecificationExecutor<Measurement> {

    boolean existsByStationId(Long stationId);

    List<Measurement> findByStationZoneId(Long zoneId);

    List<Measurement> findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
            Long zoneId, Indicator indicator, MeasurementQuality quality, LocalDateTime from, LocalDateTime to);

    /** The newest reading of each station and indicator (uses idx_measurements_station_indicator_time). */
    @Query(value = """
            select m.* from measurements m
            join (select station_id, indicator, max(recorded_at) as latest
                  from measurements
                  group by station_id, indicator) l
              on l.station_id = m.station_id and l.indicator = m.indicator and l.latest = m.recorded_at
            """, nativeQuery = true)
    List<Measurement> findLatestPerStationAndIndicator();
}
