package com.campusverse.smartmobility.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AccessiblePlaceRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Accessibility type is required")
    private String accessibilityType;
}
