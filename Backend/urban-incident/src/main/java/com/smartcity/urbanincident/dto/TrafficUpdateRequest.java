package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrafficUpdateRequest {
    private Long incidentId;
    private String title;
    private Double latitude;
    private Double longitude;
    private String impactStatus;
}
