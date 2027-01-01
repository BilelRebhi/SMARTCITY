package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.PredictionAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PredictionAlertRepository extends JpaRepository<PredictionAlert, Long> {

    List<PredictionAlert> findByStatusOrderByRiskPercentDesc(String status);

    List<PredictionAlert> findAllByOrderByCreatedAtDesc();

    boolean existsByPredictionIdAndStatus(Long predictionId, String status);
}
