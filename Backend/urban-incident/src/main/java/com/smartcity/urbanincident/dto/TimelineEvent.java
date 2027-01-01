package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One step of the incident lifecycle, attributed to an actor (citizen, agent, admin, technician). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimelineEvent {

    private String actor;
    private String action;
    private String detail;
    private LocalDateTime at;
}
