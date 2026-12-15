package com.smartcity.urbanincident.enums;

/** Field-duty status shown everywhere instead of a plain Available flag. */
public enum DutyStatus {
    FREE,       // Available at the depot / between jobs
    BUSY,       // On the way to a site
    ON_SITE,    // Arrived and repairing
    OFF_DUTY    // Day off / unavailable
}
