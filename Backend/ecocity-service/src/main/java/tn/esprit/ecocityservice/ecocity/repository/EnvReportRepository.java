package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.EnvReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EnvReportRepository extends JpaRepository<EnvReport, Long> {

    List<EnvReport> findByZoneIdOrderByPeriodStartDesc(Long zoneId);
}
