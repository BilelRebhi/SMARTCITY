package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {

    private long totalIncidents;
    private long reported;
    private long accepted;
    private long inProgress;
    private long resolved;
    private long rejected;
    private long openWorkOrders;
    private long techniciansAvailable;
}
