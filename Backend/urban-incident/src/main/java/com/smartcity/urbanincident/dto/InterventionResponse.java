package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.entity.Intervention;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterventionResponse {

    private Long id;
    private Long workOrderId;
    private String workOrderTitle;
    private Long technicianId;
    private LocalDateTime startDateTime;
    private LocalDateTime completedAt;
    private LocalDate workDate;
    private String workDescription;
    private String result;
    private Integer progressPercent;
    private List<String> resultPhotoUrls;

    public static InterventionResponse from(Intervention intervention) {
        if (intervention == null) {
            return null;
        }
        return InterventionResponse.builder()
                .id(intervention.getId())
                .workOrderId(intervention.getWorkOrder() != null ? intervention.getWorkOrder().getId() : null)
                .workOrderTitle(intervention.getWorkOrder() != null ? intervention.getWorkOrder().getTitle() : null)
                .technicianId(intervention.getTechnicianId())
                .startDateTime(intervention.getStartDateTime())
                .completedAt(intervention.getCompletedAt())
                .workDate(intervention.getWorkDate())
                .workDescription(intervention.getWorkDescription())
                .result(intervention.getResult())
                .progressPercent(intervention.getProgressPercent())
                .resultPhotoUrls(intervention.getResultPhotoUrls())
                .build();
    }
}
