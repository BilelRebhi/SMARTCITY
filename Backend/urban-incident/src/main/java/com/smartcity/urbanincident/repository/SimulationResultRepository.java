package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.SimulationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SimulationResultRepository extends JpaRepository<SimulationResult, Long> {

    Optional<SimulationResult> findByScenarioId(Long scenarioId);
}
