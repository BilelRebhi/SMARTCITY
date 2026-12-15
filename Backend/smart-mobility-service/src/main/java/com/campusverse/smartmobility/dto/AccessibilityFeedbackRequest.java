package com.campusverse.smartmobility.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class AccessibilityFeedbackRequest {

    @NotBlank(message = "Comment is required")
    private String comment;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private Integer rating;

    @NotNull(message = "Accessible place ID is required")
    private Long accessiblePlaceId;
}
