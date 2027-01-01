package com.campusverse.smartmobility.dto;

import com.campusverse.smartmobility.enums.RoadStatus;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RoadSegmentResponse {

    private Long id;
    private String name;
    private RoadStatus status;
}
