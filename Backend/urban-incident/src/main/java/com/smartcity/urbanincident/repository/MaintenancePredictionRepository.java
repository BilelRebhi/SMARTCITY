package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.MaintenancePrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MaintenancePredictionRepository extends JpaRepository<MaintenancePrediction, Long> {

    Optional<MaintenancePrediction> findTopByAssetIdOrderByCreatedAtDesc(Long assetId);

    List<MaintenancePrediction> findAllByOrderByRiskPercentDesc();
}
