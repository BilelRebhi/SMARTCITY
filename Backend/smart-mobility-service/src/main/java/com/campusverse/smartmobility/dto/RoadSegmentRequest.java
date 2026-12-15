package com.campusverse.smartmobility.dto;

import com.campusverse.smartmobility.enums.RoadStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoadSegmentRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotNull(message = "Status is required")
    private RoadStatus status;
}
