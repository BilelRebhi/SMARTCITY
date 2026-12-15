package com.campusverse.smartmobility.repository;

import com.campusverse.smartmobility.entity.AccessibilityFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccessibilityFeedbackRepository extends JpaRepository<AccessibilityFeedback, Long> {

    List<AccessibilityFeedback> findByAccessiblePlaceId(Long placeId);
}
