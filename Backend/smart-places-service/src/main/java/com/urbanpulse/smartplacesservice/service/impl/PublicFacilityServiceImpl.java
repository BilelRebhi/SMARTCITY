package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import org.springframework.security.access.prepost.PreAuthorize;

import com.urbanpulse.smartplacesservice.dto.facility.*;
import com.urbanpulse.smartplacesservice.entity.FacilityReservation;
import com.urbanpulse.smartplacesservice.entity.PublicFacility;
import com.urbanpulse.smartplacesservice.exception.BookingConflictException;
import com.urbanpulse.smartplacesservice.repository.CommunityActivityRepository;
import com.urbanpulse.smartplacesservice.repository.FacilityReservationRepository;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.ResourceNotFoundException;
import com.urbanpulse.smartplacesservice.repository.PublicFacilityRepository;
import com.urbanpulse.smartplacesservice.service.PublicFacilityService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@PreAuthorize(PlacesAccess.STAFF)
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicFacilityServiceImpl implements PublicFacilityService {

    private final PublicFacilityRepository repository;
    private final FacilityReservationRepository reservations;
    private final CommunityActivityRepository activities;

    private static final List<ActivityStatus> SCHEDULED = List.of(
            ActivityStatus.DRAFT, ActivityStatus.PUBLISHED, ActivityStatus.ONGOING);

    private PublicFacility lockFacility(Long id) {
        return repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found: " + id));
    }

    // All schedule writers lock the facility first. Managed slots are flushed with the facility.
    private void changeCapacity(PublicFacility facility, int capacity) {
        if (capacity == facility.getCapacity()) return;
        LocalDateTime now = LocalDateTime.now();
        if (capacity < facility.getCapacity() && activities
                .existsByFacility_IdAndEndTimeAfterAndStatusInAndCapacityGreaterThan(
                        facility.getId(), now, SCHEDULED, capacity)) {
            throw new BookingConflictException(
                    "Capacity cannot be lower than the capacity of a scheduled or ongoing activity.");
        }

        var bySlot = reservations.findActiveForFacility(facility.getId(), now, SlotCapacity.ACTIVE_STATUSES)
                .stream().collect(Collectors.groupingBy(r -> r.getSlot().getId()));
        for (var bookings : bySlot.values()) {
            var slot = bookings.get(0).getSlot();
            long participants = bookings.stream().mapToLong(FacilityReservation::getNumberOfParticipants).sum();
            if (participants > capacity) {
                throw new BookingConflictException("Slot " + slot.getId() + " already has "
                        + participants + " participants in pending or approved reservations.");
            }
            SlotCapacity.refresh(slot, bookings.size(), participants, capacity);
        }
    }

    private void requireClearSchedule(Long id) {
        LocalDateTime now = LocalDateTime.now();
        if (reservations.existsBySlot_Facility_IdAndSlot_EndTimeAfterAndStatusIn(
                id, now, SlotCapacity.ACTIVE_STATUSES)) {
            throw new BookingConflictException(
                    "Cannot deactivate this facility while pending or approved reservations have not ended.");
        }
        if (activities.existsByFacility_IdAndEndTimeAfterAndStatusIn(id, now, SCHEDULED)) {
            throw new BookingConflictException(
                    "Cannot deactivate this facility while draft, published or ongoing activities have not ended.");
        }
    }

    private PublicFacility findFacility(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found: " + id));
    }

    private PublicFacilityResponse toResponse(PublicFacility f) {
        return new PublicFacilityResponse(
                f.getId(),
                f.getName(),
                f.getType(),
                f.getDescription(),
                f.getAddress(),
                f.getCapacity(),
                f.getOpeningHours(),
                f.getStatus(),
                f.getManagerId(),
                f.getLatitude(),
                f.getLongitude(),
                f.getImageUrl(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }

    private void applyRequest(
            PublicFacility facility, PublicFacilityRequest request) {

        facility.setName(request.name());
        facility.setType(request.type());
        facility.setDescription(request.description());
        facility.setAddress(request.address());
        facility.setCapacity(request.capacity());
        facility.setOpeningHours(request.openingHours());
        facility.setManagerId(request.managerId());
        facility.setLatitude(request.latitude());
        facility.setLongitude(request.longitude());
        facility.setImageUrl(request.imageUrl());
    }

    @Override
    @Transactional
    public PublicFacilityResponse createFacility(
            PublicFacilityRequest request) {

        PublicFacility facility = new PublicFacility();

        applyRequest(facility, request);
        facility.setStatus(FacilityStatus.ACTIVE);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PublicFacilityResponse updateFacility(
            Long id, PublicFacilityRequest request) {

        PublicFacility facility = lockFacility(id);
        changeCapacity(facility, request.capacity());

        applyRequest(facility, request);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public PublicFacilityResponse getFacilityById(Long id) {
        PublicFacility facility = findFacility(id);
        if (facility.getStatus() != FacilityStatus.ACTIVE && !PlacesAccess.staff()) {
            throw new ResourceNotFoundException("Facility not found");
        }
        return toResponse(facility);
    }

    @Override
    public List<PublicFacilityResponse> getAllFacilities() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> getFacilitiesByType(
            FacilityType type) {

        return repository.findByType(type)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public List<PublicFacilityResponse> getFacilitiesByStatus(
            FacilityStatus status) {

        if (status != FacilityStatus.ACTIVE && !PlacesAccess.staff()) {
            throw new org.springframework.security.access.AccessDeniedException("Staff access required");
        }
        return repository.findByStatus(status)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> searchFacilities(String name) {
        return repository.findByNameContainingIgnoreCase(name)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> getFacilitiesByManager(
            String managerId) {

        return repository.findByManagerId(managerId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PublicFacilityResponse updateStatus(
            Long id, FacilityStatus status) {

        PublicFacility facility = lockFacility(id);
        if (status != FacilityStatus.ACTIVE && status != facility.getStatus()) {
            requireClearSchedule(id);
        }
        facility.setStatus(status);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteFacility(Long id) {

        PublicFacility facility = lockFacility(id);
        requireClearSchedule(id);

        // Preserve existing reservations and reviews
        facility.setStatus(FacilityStatus.INACTIVE);

        repository.save(facility);
    }
}
