package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrafficConditionDTO {
    private Long id;
    private String roadName;
    private String status;
    private boolean congested;
}
