package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.dto.registration.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.ActivityRegistrationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityRegistrationServiceImpl
        implements ActivityRegistrationService {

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

    private CommunityActivity lockActivity(Long id) {
        return activityRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Activity not found: " + id));
    }

    private ActivityRegistration lockRegistration(Long id) {

        Long activityId = repository.findActivityIdByRegistrationId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registration not found: " + id));

        lockActivity(activityId);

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
    @Transactional
    public ActivityRegistrationResponse register(
            ActivityRegistrationRequest request) {

        CommunityActivity activity = lockActivity(request.activityId());

        if (activity.getStatus() != ActivityStatus.PUBLISHED
                || !activity.getStartTime().isAfter(LocalDateTime.now())
                || activity.getFacility().getStatus()
                != FacilityStatus.ACTIVE) {

            throw new BookingConflictException(
                    "Activity is not open for registration");
        }

        ActivityRegistration existing =
                repository.findByCitizenIdAndActivity_Id(
                                request.citizenId(),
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

            // Reactivate a previously cancelled registration
            registration = existing;
            registration.setCancelledAt(null);

        } else {

            registration = ActivityRegistration.builder()
                    .citizenId(request.citizenId())
                    .activity(activity)
                    .build();
        }

        registration.setStatus(RegistrationStatus.CONFIRMED);

        return toResponse(repository.saveAndFlush(registration));
    }

    @Override
    public ActivityRegistrationResponse getRegistrationById(Long id) {
        return toResponse(findRegistration(id));
    }

    @Override
    public List<ActivityRegistrationResponse> getAllRegistrations() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<ActivityRegistrationResponse> getRegistrationsByCitizen(
            String citizenId) {

        return repository.findByCitizenId(citizenId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<ActivityRegistrationResponse> getRegistrationsByActivity(
            Long activityId) {

        return repository.findByActivity_Id(activityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ActivityRegistrationResponse cancelRegistration(Long id) {

        ActivityRegistration registration = lockRegistration(id);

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
    @Transactional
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