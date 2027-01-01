package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.review.*;

import java.util.List;

public interface FacilityReviewService {

    ReviewEligibilityResponse eligibility(Long facilityId);

    FacilityReviewResponse createReview(FacilityReviewRequest request);

    FacilityReviewResponse updateReview(
            Long id, FacilityReviewUpdateRequest request);

    FacilityReviewResponse getReviewById(Long id);

    List<FacilityReviewResponse> getAllReviews();

    List<FacilityReviewResponse> getReviewsByFacility(Long facilityId);

    List<FacilityReviewResponse> getReviewsByCitizen(String citizenId);

    RatingResponse getAverageRating(Long facilityId);

    void deleteReview(Long id);
}