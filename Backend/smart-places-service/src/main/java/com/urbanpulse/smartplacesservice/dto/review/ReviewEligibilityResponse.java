package com.urbanpulse.smartplacesservice.dto.review;

public record ReviewEligibilityResponse(
        boolean eligible, boolean alreadyReviewed, Long reviewId, String reason
) {}
