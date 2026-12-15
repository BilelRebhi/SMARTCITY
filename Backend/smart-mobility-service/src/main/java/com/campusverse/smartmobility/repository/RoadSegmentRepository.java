package com.campusverse.smartmobility.repository;

import com.campusverse.smartmobility.entity.RoadSegment;
import com.campusverse.smartmobility.enums.RoadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoadSegmentRepository extends JpaRepository<RoadSegment, Long> {

    List<RoadSegment> findByStatus(RoadStatus status);
}
