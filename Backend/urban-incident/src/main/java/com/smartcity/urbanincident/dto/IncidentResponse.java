package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.Severity;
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
public class IncidentResponse {

    private Long id;
    private String title;
    private String description;
    private IncidentCategory category;
    private List<String> photoUrls;
    private Double latitude;
    private Double longitude;
    private String address;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private IncidentStatus status;
    private Priority priority;
    private Severity severity;
    private Long citizenId;
    private String citizenName;
    private String rejectionReason;
    private String reviewedBy;
    private LocalDateTime reviewedAt;
    /** First linked work order (if any) - handy for the admin/technician boards. */
    private Long workOrderId;
    /** Progress % of the linked intervention (0-100), null before work starts. */
    private Integer workOrderProgress;
    private Boolean resolutionVerified;
    /** SLA deadline ("fix before") set when the agent accepts the report. */
    private LocalDateTime deadlineAt;
    /** Citizens who tapped "I see it too" instead of duplicating the report. */
    private int supportCount;
    /** Failures at the same place/type in the last 6 months (1 = first time). */
    private int recurrenceCount;
    /** True when recurrenceCount >= 3 ("3rd failure in 6 months"). */
    private boolean recurringFailure;
    /** Distance in metres — only set by GET /api/incidents/nearby. */
    private Double distanceMeters;
    /** Planned visit date of the linked work order (shown as "Assigned · visit planned …" before work starts). */
    private java.time.LocalDate plannedDate;
    /** Safety danger flagged by the citizen ("Someone could get hurt"). */
    private boolean danger;
    /** Root Cause Detective: linked common-cause event, if any. */
    private Long urbanEventId;
    private String structuredDetails;

    public static IncidentResponse from(Incident incident) {
        if (incident == null) {
            return null;
        }
        Long workOrderId = null;
        Integer progress = null;
        java.time.LocalDate plannedDate = null;
        if (incident.getWorkOrders() != null && !incident.getWorkOrders().isEmpty()) {
            var first = incident.getWorkOrders().get(0);
            workOrderId = first.getId();
            plannedDate = first.getPlannedDate();
            if (first.getIntervention() != null) {
                progress = first.getIntervention().getProgressPercent();
            }
        }
        return IncidentResponse.builder()
                .id(incident.getId())
                .title(incident.getTitle())
                .description(incident.getDescription())
                .category(incident.getCategory())
                .photoUrls(incident.getPhotoUrls())
                .latitude(incident.getLatitude())
                .longitude(incident.getLongitude())
                .address(incident.getAddress())
                .createdAt(incident.getCreatedAt())
                .updatedAt(incident.getUpdatedAt())
                .status(incident.getStatus())
                .priority(incident.getPriority())
                .severity(incident.getSeverity())
                .citizenId(incident.getCitizenId())
                .citizenName(incident.getCitizenName())
                .rejectionReason(incident.getRejectionReason())
                .reviewedBy(incident.getReviewedBy())
                .reviewedAt(incident.getReviewedAt())
                .workOrderId(workOrderId)
                .workOrderProgress(progress)
                .resolutionVerified(incident.getResolutionConfirmation() != null
                        ? incident.getResolutionConfirmation().getIsResolved()
                        : null)
                .deadlineAt(incident.getDeadlineAt())
                .supportCount(incident.getSupportCount())
                .recurrenceCount(incident.getRecurrenceCount())
                .recurringFailure(incident.getRecurrenceCount() >= 3)
                .plannedDate(plannedDate)
                .danger(incident.isDanger())
                .urbanEventId(incident.getUrbanEventId())
                .structuredDetails(incident.getStructuredDetails())
                .build();
    }
}
