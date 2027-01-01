package com.campusverse.smartmobility.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AccessiblePlaceResponse {

    private Long id;
    private String name;
    private String accessibilityType;
}
