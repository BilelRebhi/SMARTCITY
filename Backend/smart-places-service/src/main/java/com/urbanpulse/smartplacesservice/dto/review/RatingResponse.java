
package com.urbanpulse.smartplacesservice.dto.review;

public record RatingResponse(

        Long facilityId,
        Double averageRating,
        long totalReviews

) {}
