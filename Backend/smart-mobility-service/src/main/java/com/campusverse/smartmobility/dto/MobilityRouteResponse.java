package com.campusverse.smartmobility.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MobilityRouteResponse {

    private Long id;
    private String origin;
    private String destination;
    private Double distanceKm;
    private List<RoadSegmentResponse> roadSegments;
    private String destinationAccessibilityType;
    private Long destinationPlaceId;
    private String destinationPlaceName;
}
