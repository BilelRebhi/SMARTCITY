package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import org.springframework.security.access.prepost.PreAuthorize;

import com.urbanpulse.smartplacesservice.dto.activity.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.CommunityActivityService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

@Service
@PreAuthorize(PlacesAccess.STAFF)
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityActivityServiceImpl
        implements CommunityActivityService {

    private final CommunityActivityRepository repository;
    private final ActivityLocks locks;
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommunityActivityResponse createActivity(
            CommunityActivityRequest request) {

        PublicFacility facility = facilityRepository
                .findByIdForUpdate(request.facilityId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found"));

        validateDates(request);
        CommunityActivity activity = CommunityActivity.builder().status(ActivityStatus.DRAFT).build();
        return saveDetails(activity, facility, request);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommunityActivityResponse updateActivity(Long id, CommunityActivityRequest request) {
        var schedule = locks.forUpdate(id, request.facilityId());
        CommunityActivity activity = schedule.activity();
        if (activity.getStatus() != ActivityStatus.DRAFT && activity.getStatus() != ActivityStatus.PUBLISHED) {
            throw new BookingConflictException("Only draft or published activities can be edited.");
        }
        validateDates(request);
        long active = registrationRepository.countByActivity_IdAndStatusIn(id,
                List.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED));
        if (request.capacity() < active) {
            throw new BookingConflictException("Capacity cannot be lower than the active registration count.");
        }
        if (activity.getStatus() == ActivityStatus.PUBLISHED && active > 0
                && (!activity.getFacility().getId().equals(request.facilityId())
                || !activity.getStartTime().equals(request.startTime())
                || !activity.getEndTime().equals(request.endTime()))) {
            throw new BookingConflictException("Active registrations prevent changing the facility or schedule.");
        }
        return saveDetails(activity, schedule.destination(), request);
    }

    private void validateDates(CommunityActivityRequest request) {
        if (!request.endTime().isAfter(request.startTime())
                || !request.startTime().isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid activity dates");
        }
    }

    private CommunityActivityResponse saveDetails(CommunityActivity activity, PublicFacility facility,
                                                   CommunityActivityRequest request) {
        if (facility.getStatus() != FacilityStatus.ACTIVE) {
            throw new BookingConflictException("Facility is not active");
        }

        if (request.capacity() > facility.getCapacity()) {
            throw new BookingConflictException(
                    "Activity exceeds facility capacity");
        }

        if (repository.findOverlappingActivities(
                request.facilityId(),
                ActivityStatus.CANCELLED,
                request.startTime(),
                request.endTime()).stream()
                .anyMatch(other -> !other.getId().equals(activity.getId()))) {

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

        activity.setFacility(facility);
        activity.setTitle(request.title());
        activity.setDescription(request.description());
        activity.setOrganizerId(request.organizerId());
        activity.setStartTime(request.startTime());
        activity.setEndTime(request.endTime());
        activity.setCapacity(request.capacity());
        activity.setImageUrl(request.imageUrl());
        return toResponse(repository.saveAndFlush(activity));
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public CommunityActivityResponse getActivityById(Long id) {
        CommunityActivity activity = findActivity(id);
        if (!PlacesAccess.staff() && (activity.getStatus() != ActivityStatus.PUBLISHED
                || !activity.getStartTime().isAfter(LocalDateTime.now())
                || activity.getFacility().getStatus() != FacilityStatus.ACTIVE)) {
            throw new ResourceNotFoundException("Activity not found");
        }
        return toResponse(activity);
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
    @PreAuthorize(PlacesAccess.MEMBER)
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CommunityActivityResponse updateStatus(
            Long id, ActivityStatus status) {

        CommunityActivity activity = locks.current(id);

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
