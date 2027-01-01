package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import org.springframework.security.access.prepost.PreAuthorize;

import com.urbanpulse.smartplacesservice.dto.registration.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.ActivityRegistrationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@PreAuthorize(PlacesAccess.STAFF)
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityRegistrationServiceImpl
        implements ActivityRegistrationService {

    // ID lookups can precede the parent lock. Read committed avoids a stale MySQL snapshot after waiting.
    private final ActivityLocks locks;
    private final ActivityRegistrationRepository repository;
    private final CommunityActivityRepository activityRepository;

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(
                    RegistrationStatus.PENDING,
                    RegistrationStatus.CONFIRMED
            );

    private ActivityRegistration findRegistration(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registration not found: " + id));
    }

    private ActivityRegistration lockRegistration(Long id) {

        Long activityId = repository.findActivityIdByRegistrationId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registration not found: " + id));

        locks.current(activityId);

        return repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registration not found: " + id));
    }

    private ActivityRegistrationResponse toResponse(ActivityRegistration r) {

        CommunityActivity activity = r.getActivity();
        PublicFacility facility = activity.getFacility();

        return new ActivityRegistrationResponse(
                r.getId(),
                r.getCitizenId(),
                activity.getId(),
                activity.getTitle(),
                facility.getId(),
                facility.getName(),
                activity.getStartTime(),
                activity.getEndTime(),
                r.getRegistrationDate(),
                r.getStatus(),
                r.getCancelledAt()
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @PreAuthorize(PlacesAccess.MEMBER)
    public ActivityRegistrationResponse register(
            ActivityRegistrationRequest request) {
        String citizenId = PlacesAccess.creator(request.citizenId());

        CommunityActivity activity = locks.current(request.activityId());

        if (activity.getStatus() != ActivityStatus.PUBLISHED
                || !activity.getStartTime().isAfter(LocalDateTime.now())
                || activity.getFacility().getStatus()
                != FacilityStatus.ACTIVE) {

            throw new BookingConflictException(
                    "Activity is not open for registration");
        }

        ActivityRegistration existing =
                repository.findByCitizenIdAndActivity_Id(
                                citizenId,
                                request.activityId())
                        .orElse(null);

        if (existing != null
                && existing.getStatus() != RegistrationStatus.CANCELLED) {

            throw new BookingConflictException(
                    "Citizen is already registered");
        }

        long registered = repository.countByActivity_IdAndStatusIn(
                activity.getId(), ACTIVE_STATUSES);

        if (registered >= activity.getCapacity()) {
            throw new BookingConflictException("Activity is full");
        }

        ActivityRegistration registration;

        if (existing != null) {
            PlacesAccess.requireOwnerOrStaff(existing.getCitizenId());

            // Reactivate a previously cancelled registration
            registration = existing;
            registration.setCancelledAt(null);

        } else {

            registration = ActivityRegistration.builder()
                    .citizenId(citizenId)
                    .activity(activity)
                    .build();
        }

        registration.setStatus(RegistrationStatus.CONFIRMED);

        return toResponse(repository.saveAndFlush(registration));
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public ActivityRegistrationResponse getRegistrationById(Long id) {
        ActivityRegistration registration = findRegistration(id);
        PlacesAccess.requireOwnerOrStaff(registration.getCitizenId());
        return toResponse(registration);
    }

    @Override
    public List<ActivityRegistrationResponse> getAllRegistrations() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public List<ActivityRegistrationResponse> getRegistrationsByCitizen(
            String citizenId) {

        PlacesAccess.requireOwnerOrStaff(citizenId);
        return repository.findByCitizenId(citizenId)
                .stream().filter(row -> citizenId.equals(row.getCitizenId()))
                .map(this::toResponse).toList();
    }

    @Override
    public List<ActivityRegistrationResponse> getRegistrationsByActivity(
            Long activityId) {

        return repository.findByActivity_Id(activityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @PreAuthorize(PlacesAccess.MEMBER)
    public ActivityRegistrationResponse cancelRegistration(Long id) {

        ActivityRegistration registration = lockRegistration(id);
        PlacesAccess.requireOwnerOrStaff(registration.getCitizenId());

        if (!ACTIVE_STATUSES.contains(registration.getStatus())
                || !registration.getActivity().getStartTime()
                .isAfter(LocalDateTime.now())) {

            throw new BookingConflictException(
                    "Registration cannot be cancelled");
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setCancelledAt(LocalDateTime.now());

        return toResponse(repository.save(registration));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityRegistrationResponse markAttendance(
            Long id, boolean attended) {

        ActivityRegistration registration = lockRegistration(id);

        if (registration.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new BookingConflictException(
                    "Registration is not confirmed");
        }

        ActivityStatus status = registration.getActivity().getStatus();

        if (status != ActivityStatus.ONGOING
                && status != ActivityStatus.COMPLETED) {

            throw new BookingConflictException(
                    "Activity has not started or was cancelled");
        }

        if (!attended && status != ActivityStatus.COMPLETED) {
            throw new BookingConflictException(
                    "Absence can only be recorded after completion");
        }

        registration.setStatus(attended
                ? RegistrationStatus.ATTENDED
                : RegistrationStatus.ABSENT);

        return toResponse(repository.save(registration));
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public long getRemainingPlaces(Long activityId) {

        CommunityActivity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Activity not found: " + activityId));

        if (activity.getStatus() != ActivityStatus.PUBLISHED
                || !activity.getStartTime().isAfter(LocalDateTime.now())
                || activity.getFacility().getStatus()
                != FacilityStatus.ACTIVE) {

            return 0;
        }

        long registered = repository.countByActivity_IdAndStatusIn(
                activityId, ACTIVE_STATUSES);

        return Math.max(0, activity.getCapacity() - registered);
    }
}
