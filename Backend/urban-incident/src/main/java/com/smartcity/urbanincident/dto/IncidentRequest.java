package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.enums.IncidentCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** Citizen payload: description, photos (URLs or multipart upload afterwards) and pinned location. */
@Data
@Schema(description = "Citizen report payload")
public class IncidentRequest {

    @NotBlank(message = "Title is required")
    @Schema(example = "Deep pothole on Avenue Habib Bourguiba")
    private String title;

    @Schema(example = "A large crater near the tram crossing. Cars swerve into the bike lane.")
    private String description;

    @Schema(example = "ROAD_DAMAGE")
    private IncidentCategory category;

    @NotNull(message = "Latitude is required: pin the location on the map")
    private Double latitude;

    @NotNull(message = "Longitude is required: pin the location on the map")
    private Double longitude;

    @Schema(example = "Avenue Habib Bourguiba, Tunis")
    private String address;

    private Long citizenId;

    @Schema(example = "Youssef Citizen")
    private String citizenName;

    @Schema(description = "Photo URLs already hosted, or upload files later via POST /api/incidents/{id}/photos")
    private List<String> photoUrls;

    @Schema(description = "True when the citizen taps 'Someone could get hurt' (exposed wires, missing manhole cover…)")
    private boolean danger;

    @Schema(description = "Structured answers from the AI Guided Reporting assistant (JSON)")
    private String structuredDetails;
}
