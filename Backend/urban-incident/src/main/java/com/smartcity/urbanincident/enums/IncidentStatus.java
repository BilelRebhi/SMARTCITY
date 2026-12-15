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
    RESOLVED,      // Technician recorded the result ("after" photo) -> waiting citizen verification ("To verify")
    VERIFIED,      // Legacy step, kept for history compatibility
    REOPENED,      // Citizen said "still broken" -> back to the responsible for a follow-up work order
    CLOSED,        // Citizen confirmed "Yes, fixed" (or auto-verified after 5 days)
    CANCELLED
}
