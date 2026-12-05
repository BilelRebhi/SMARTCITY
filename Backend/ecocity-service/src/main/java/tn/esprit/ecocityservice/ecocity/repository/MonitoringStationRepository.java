package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.enums.StationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MonitoringStationRepository extends JpaRepository<MonitoringStation, Long> {

    List<MonitoringStation> findByZoneId(Long zoneId);

    List<MonitoringStation> findByStatus(StationStatus status);

    List<MonitoringStation> findByZoneIdAndStatus(Long zoneId, StationStatus status);

    /** Station codes are unique (409 Conflict on POST /api/stations). */
    boolean existsByCodeIgnoreCase(String code);
}
