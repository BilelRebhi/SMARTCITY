package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import org.springframework.security.access.prepost.PreAuthorize;

import com.urbanpulse.smartplacesservice.dto.slot.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.AvailabilitySlotService;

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
public class AvailabilitySlotServiceImpl implements AvailabilitySlotService {

    private final AvailabilitySlotRepository repository;
    private final PublicFacilityRepository facilityRepository;
    private final FacilityReservationRepository reservationRepository;
    private final CommunityActivityRepository activityRepository;

    private AvailabilitySlot findSlot(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found: " + id));
    }

    private AvailabilitySlotResponse toResponse(AvailabilitySlot s) {
        return new AvailabilitySlotResponse(
                s.getId(),
                s.getFacility().getId(),
                s.getFacility().getName(),
                s.getStartTime(),
                s.getEndTime(),
                s.getStatus(),
                s.getMaxReservations()
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilitySlotResponse createSlot(
            AvailabilitySlotRequest request) {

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
                    HttpStatus.BAD_REQUEST, "Invalid slot dates");
        }

        // Prevent overlapping availability slots
        if (!repository.findOverlappingSlots(
                request.facilityId(),
                request.startTime(),
                request.endTime()).isEmpty()) {

            throw new BookingConflictException(
                    "Slot overlaps an existing slot");
        }

        // Prevent conflicts with community activities
        if (!activityRepository.findOverlappingActivities(
                request.facilityId(),
                ActivityStatus.CANCELLED,
                request.startTime(),
                request.endTime()).isEmpty()) {

            throw new BookingConflictException(
                    "Slot overlaps an existing activity");
        }

        AvailabilitySlot slot = AvailabilitySlot.builder()
                .facility(facility)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .maxReservations(request.maxReservations())
                .status(SlotStatus.AVAILABLE)
                .build();

        return toResponse(repository.save(slot));
    }

    @Override
    public AvailabilitySlotResponse getSlotById(Long id) {
        return toResponse(findSlot(id));
    }

    @Override
    public List<AvailabilitySlotResponse> getAllSlots() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<AvailabilitySlotResponse> getSlotsByFacility(
            Long facilityId) {

        return repository.findByFacility_Id(facilityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public List<AvailabilitySlotResponse> getAvailableSlots(
            Long facilityId) {

        return repository
                .findByFacility_IdAndStatusAndStartTimeAfterOrderByStartTimeAsc(
                        facilityId,
                        SlotStatus.AVAILABLE,
                        LocalDateTime.now())
                .stream()
                .filter(s -> s.getFacility().getStatus()
                        == FacilityStatus.ACTIVE)
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilitySlotResponse updateStatus(
            Long id, SlotStatus status) {

        facilityRepository.lockForSlot(id)
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + id));
        AvailabilitySlot slot = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found: " + id));

        long activeReservations =
                reservationRepository.countBySlot_IdAndStatusIn(
                        id,
                        List.of(
                                ReservationStatus.PENDING,
                                ReservationStatus.APPROVED));

        if (activeReservations > 0) {
            throw new BookingConflictException(
                    "Slot has active reservations");
        }

        if (status == SlotStatus.BOOKED) {
            throw new BookingConflictException(
                    "BOOKED status is managed automatically");
        }

        slot.setStatus(status);

        return toResponse(repository.save(slot));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteSlot(Long id) {

        facilityRepository.lockForSlot(id)
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + id));
        AvailabilitySlot slot = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found: " + id));

        if (!reservationRepository.findBySlot_Id(id).isEmpty()) {
            throw new BookingConflictException(
                    "Cannot delete a slot with reservation history");
        }

        repository.delete(slot);
    }
}
