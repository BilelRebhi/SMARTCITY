package com.campusverse.smartmobility.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class TrafficConditionResponse {

    private Long id;
    private String congestionLevel;
    private LocalDateTime updatedAt;
    private Long roadSegmentId;
    private String roadSegmentName;
}
