package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.dto.activity.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.CommunityActivityService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityActivityServiceImpl
        implements CommunityActivityService {

    private final CommunityActivityRepository repository;
    private final PublicFacilityRepository facilityRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final ActivityRegistrationRepository registrationRepository;

    private CommunityActivity findActivity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Activity not found: " + id));
    }

    private CommunityActivityResponse toResponse(CommunityActivity a) {

        long registered = registrationRepository.countByActivity_IdAndStatusIn(
                a.getId(),
                List.of(
                        RegistrationStatus.PENDING,
                        RegistrationStatus.CONFIRMED,
                        RegistrationStatus.ATTENDED,
                        RegistrationStatus.ABSENT));

        long remaining = 0;

        if (a.getStatus() == ActivityStatus.PUBLISHED
                && a.getStartTime().isAfter(LocalDateTime.now())
                && a.getFacility().getStatus() == FacilityStatus.ACTIVE) {

            remaining = Math.max(0, a.getCapacity() - registered);
        }

        return new CommunityActivityResponse(
                a.getId(),
                a.getFacility().getId(),
                a.getFacility().getName(),
                a.getTitle(),
                a.getDescription(),
                a.getOrganizerId(),
                a.getStartTime(),
                a.getEndTime(),
                a.getCapacity(),
                registered,
                remaining,
                a.getStatus(),
                a.getImageUrl(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public CommunityActivityResponse createActivity(
            CommunityActivityRequest request) {

        PublicFacility facility = facilityRepository
                .findByIdForUpdate(request.facilityId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found"));

        if (facility.getStatus() != FacilityStatus.ACTIVE) {
            throw new BookingConflictException("Facility is not active");
        }

        if (!request.endTime().isAfter(request.startTime())
                || !request.startTime().isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid activity dates");
        }

        if (request.capacity() > facility.getCapacity()) {
            throw new BookingConflictException(
                    "Activity exceeds facility capacity");
        }

        if (!repository.findOverlappingActivities(
                request.facilityId(),
                ActivityStatus.CANCELLED,
                request.startTime(),
                request.endTime()).isEmpty()) {

            throw new BookingConflictException(
                    "Another activity is scheduled at this time");
        }

        if (!slotRepository.findOverlappingSlots(
                request.facilityId(),
                request.startTime(),
                request.endTime()).isEmpty()) {

            throw new BookingConflictException(
                    "Activity overlaps an existing booking slot");
        }

        CommunityActivity activity = CommunityActivity.builder()
                .facility(facility)
                .title(request.title())
                .description(request.description())
                .organizerId(request.organizerId())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .capacity(request.capacity())
                .imageUrl(request.imageUrl())
                .status(ActivityStatus.DRAFT)
                .build();

        return toResponse(repository.saveAndFlush(activity));
    }

    @Override
    public CommunityActivityResponse getActivityById(Long id) {
        return toResponse(findActivity(id));
    }

    @Override
    public List<CommunityActivityResponse> getAllActivities() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<CommunityActivityResponse> getActivitiesByFacility(
            Long facilityId) {

        return repository.findByFacility_Id(facilityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<CommunityActivityResponse> getActivitiesByOrganizer(
            String organizerId) {

        return repository.findByOrganizerId(organizerId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<CommunityActivityResponse> getUpcomingActivities() {

        return repository
                .findByStatusAndStartTimeAfterOrderByStartTimeAsc(
                        ActivityStatus.PUBLISHED,
                        LocalDateTime.now())
                .stream()
                .filter(a -> a.getFacility().getStatus()
                        == FacilityStatus.ACTIVE)
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<CommunityActivityResponse> searchActivities(String title) {

        return repository.findByTitleContainingIgnoreCase(title)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public CommunityActivityResponse updateStatus(
            Long id, ActivityStatus status) {

        CommunityActivity activity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Activity not found: " + id));

        LocalDateTime now = LocalDateTime.now();

        // Control the activity lifecycle
        boolean valid = switch (activity.getStatus()) {

            case DRAFT ->
                    status == ActivityStatus.PUBLISHED
                            || status == ActivityStatus.CANCELLED;

            case PUBLISHED ->
                    status == ActivityStatus.ONGOING
                            || status == ActivityStatus.COMPLETED
                            || status == ActivityStatus.CANCELLED;

            case ONGOING ->
                    status == ActivityStatus.COMPLETED
                            || status == ActivityStatus.CANCELLED;

            default -> false;
        };

        if (!valid) {
            throw new BookingConflictException(
                    "Invalid activity status transition");
        }

        if (status == ActivityStatus.PUBLISHED
                && (!activity.getStartTime().isAfter(now)
                || activity.getFacility().getStatus()
                != FacilityStatus.ACTIVE
                || activity.getCapacity()
                > activity.getFacility().getCapacity())) {

            throw new BookingConflictException(
                    "Activity cannot be published");
        }

        if (status == ActivityStatus.ONGOING
                && (now.isBefore(activity.getStartTime())
                || !now.isBefore(activity.getEndTime()))) {

            throw new BookingConflictException(
                    "Activity is outside its scheduled period");
        }

        if (status == ActivityStatus.COMPLETED
                && now.isBefore(activity.getEndTime())) {

            throw new BookingConflictException(
                    "Activity has not ended yet");
        }

        activity.setStatus(status);

        // Cancel registrations when the activity is cancelled
        if (status == ActivityStatus.CANCELLED) {

            List<ActivityRegistration> registrations =
                    registrationRepository.findByActivity_Id(id);

            for (ActivityRegistration registration : registrations) {

                if (registration.getStatus() == RegistrationStatus.CONFIRMED
                        || registration.getStatus() == RegistrationStatus.PENDING) {

                    registration.setStatus(RegistrationStatus.CANCELLED);
                    registration.setCancelledAt(now);
                }
            }

            registrationRepository.saveAll(registrations);
        }

        return toResponse(repository.saveAndFlush(activity));
    }
}