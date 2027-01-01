package com.campusverse.smartmobility.repository;

import com.campusverse.smartmobility.entity.AccessiblePlace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccessiblePlaceRepository extends JpaRepository<AccessiblePlace, Long> {

    List<AccessiblePlace> findByAccessibilityType(String accessibilityType);
}
