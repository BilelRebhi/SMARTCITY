package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.entity.WorkOrder;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderResponse {

    private Long id;
    private String title;
    private String description;
    private Priority priority;
    private WorkOrderStatus status;
    private LocalDate plannedDate;
    private LocalTime startTime;
    private Integer estimatedDuration;
    private Long technicianId;
    private Integer progressPercent;
    private String resultNotes;
    private Long incidentId;
    private String incidentTitle;
    private Double latitude;
    private Double longitude;
    private String address;
    private Long interventionId;
    /** Nearby incidents grouped into this visit. */
    private java.util.List<Long> linkedIncidentIds;

    public static WorkOrderResponse from(WorkOrder order) {
        if (order == null) {
            return null;
        }
        Integer progress = null;
        String result = null;
        Long interventionId = null;
        if (order.getIntervention() != null) {
            progress = order.getIntervention().getProgressPercent();
            result = order.getIntervention().getResult();
            interventionId = order.getIntervention().getId();
        }
        return WorkOrderResponse.builder()
                .id(order.getId())
                .title(order.getTitle())
                .description(order.getDescription())
                .priority(order.getPriority())
                .status(order.getStatus())
                .plannedDate(order.getPlannedDate())
                .startTime(order.getStartTime())
                .estimatedDuration(order.getEstimatedDuration())
                .technicianId(order.getTechnicianId())
                .progressPercent(progress)
                .resultNotes(result)
                .incidentId(order.getIncident() != null ? order.getIncident().getId() : null)
                .incidentTitle(order.getIncident() != null ? order.getIncident().getTitle() : null)
                .latitude(order.getIncident() != null ? order.getIncident().getLatitude() : null)
                .longitude(order.getIncident() != null ? order.getIncident().getLongitude() : null)
                .address(order.getIncident() != null ? order.getIncident().getAddress() : null)
                .interventionId(interventionId)
                .linkedIncidentIds(order.getLinkedIncidentIds())
                .build();
    }
}
