package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.entity.CommunityActivity;
import com.urbanpulse.smartplacesservice.entity.PublicFacility;
import com.urbanpulse.smartplacesservice.exception.BookingConflictException;
import com.urbanpulse.smartplacesservice.exception.ResourceNotFoundException;
import com.urbanpulse.smartplacesservice.repository.CommunityActivityRepository;
import com.urbanpulse.smartplacesservice.repository.PublicFacilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ActivityLocks {
    private final PublicFacilityRepository facilities;
    private final CommunityActivityRepository activities;

    record Schedule(CommunityActivity activity, PublicFacility destination) {}

    private PublicFacility lockFacility(long id) {
        return facilities.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found: " + id));
    }

    CommunityActivity current(Long id) {
        return forUpdate(id, null).activity();
    }

    // Called inside the writer's READ_COMMITTED transaction. A scalar lookup avoids
    // caching a possibly stale activity before the facility locks have been acquired.
    Schedule forUpdate(Long id, Long destinationId) {
        long source = activities.findHostId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found: " + id));
        long target = destinationId == null ? source : destinationId;
        PublicFacility first = lockFacility(Math.min(source, target));
        PublicFacility last = source == target ? first : lockFacility(Math.max(source, target));
        CommunityActivity activity = activities.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found: " + id));
        if (activity.getFacility().getId() != source) {
            // Never acquire a new parent lock after locking the activity.
            throw new BookingConflictException("The hosting facility changed. Refresh and try again.");
        }
        return new Schedule(activity, target < source ? first : last);
    }
}
