package com.campusverse.smartmobility.repository;

import com.campusverse.smartmobility.entity.TrafficCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrafficConditionRepository extends JpaRepository<TrafficCondition, Long> {

    List<TrafficCondition> findByRoadSegmentId(Long roadSegmentId);
}
