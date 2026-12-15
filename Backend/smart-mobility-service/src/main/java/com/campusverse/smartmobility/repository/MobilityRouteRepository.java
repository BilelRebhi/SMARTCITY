package com.campusverse.smartmobility.repository;

import com.campusverse.smartmobility.entity.MobilityRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MobilityRouteRepository extends JpaRepository<MobilityRoute, Long> {

    List<MobilityRoute> findByOriginAndDestination(String origin, String destination);
}
