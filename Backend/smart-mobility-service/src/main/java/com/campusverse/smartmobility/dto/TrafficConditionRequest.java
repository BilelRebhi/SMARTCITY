package com.campusverse.smartmobility.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TrafficConditionRequest {

    @NotBlank(message = "Congestion level is required")
    private String congestionLevel;

    @NotNull(message = "Road segment ID is required")
    private Long roadSegmentId;
}
