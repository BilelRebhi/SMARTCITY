package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.entity.UrbanEvent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UrbanEventResponse {

    private Long id;
    private String title;
    private String eventType;
    private String description;
    private String hypothesis;
    private String suggestedAction;
    private String zone;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private Double latitude;
    private Double longitude;
    private int incidentCount;
    private List<IncidentResponse> incidents;

    public static UrbanEventResponse from(UrbanEvent event, List<IncidentResponse> incidents) {
        return UrbanEventResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .eventType(event.getEventType())
                .description(event.getDescription())
                .hypothesis(event.getHypothesis())
                .suggestedAction(event.getSuggestedAction())
                .zone(event.getZone())
                .startDate(event.getStartDate())
                .endDate(event.getEndDate())
                .status(event.getStatus())
                .latitude(event.getLatitude())
                .longitude(event.getLongitude())
                .incidentCount(incidents == null ? 0 : incidents.size())
                .incidents(incidents)
                .build();
    }
}
