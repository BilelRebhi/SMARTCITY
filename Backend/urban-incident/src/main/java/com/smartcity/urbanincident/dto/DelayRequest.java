package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/** Responsible -> citizen honest delay message: a reason + a new planned date. */
@Data
@Schema(description = "Delay notification payload (responsible)")
public class DelayRequest {

    @NotBlank(message = "A delay reason is required (e.g. Waiting for parts)")
    @Schema(example = "Waiting for parts")
    private String reason;

    @NotNull(message = "A new planned date is required")
    @Schema(example = "2026-12-18")
    private LocalDate newPlannedDate;
}
