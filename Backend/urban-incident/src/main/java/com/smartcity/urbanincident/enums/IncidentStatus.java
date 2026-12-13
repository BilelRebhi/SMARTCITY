package com.smartcity.urbanincident.enums;

/**
 * Incident lifecycle following the workflow in the presentation:
 * CITIZEN reports -> AGENT reviews -> ADMIN organizes -> TECHNICIAN executes -> CITIZEN verifies.
 */
public enum IncidentStatus {
    REPORTED,      // Citizen just reported it (pin + photos + description)
    UNDER_REVIEW,  // Agent is checking the report
    ACCEPTED,      // Agent validated it (category + priority set)
    REJECTED,      // Agent refused it (reason required)
    ASSIGNED,      // Admin created a work order and assigned a technician
    IN_PROGRESS,   // Technician started the intervention
    RESOLVED,      // Technician recorded the result
    VERIFIED,      // Citizen confirmed the resolution works
    CLOSED,        // Archived
    CANCELLED
}
