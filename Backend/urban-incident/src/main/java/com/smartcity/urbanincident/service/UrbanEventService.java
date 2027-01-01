package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.UrbanEventResponse;
import com.smartcity.urbanincident.entity.UrbanEvent;

import java.util.List;

/** Root Cause Detective: detect common-cause events across different incidents. */
public interface UrbanEventService {

    /** Scan recent incidents for spatio-temporal clusters and create DETECTED events. Returns how many were created. */
    int detectEvents();

    List<UrbanEventResponse> listEvents(String status);

    UrbanEventResponse getEvent(Long id);

    UrbanEvent confirmEvent(Long id);

    UrbanEvent rejectEvent(Long id);
}
