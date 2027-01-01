package com.campusverse.smartmobility.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AccessibilityFeedbackResponse {

    private Long id;
    private String comment;
    private Integer rating;
    private Long accessiblePlaceId;
    private String accessiblePlaceName;
}
