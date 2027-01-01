package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.SafetyMeasure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SafetyMeasureRepository extends JpaRepository<SafetyMeasure, Long> {

    List<SafetyMeasure> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);
}
