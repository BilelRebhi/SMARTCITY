package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.dto.reservation.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.FacilityReservationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacilityReservationServiceImpl
        implements FacilityReservationService {

    private final FacilityReservationRepository repository;
    private final AvailabilitySlotRepository slotRepository;

    private static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(
                    ReservationStatus.PENDING,
                    ReservationStatus.APPROVED
            );

    private FacilityReservation findReservation(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found: " + id));
    }

    private AvailabilitySlot lockSlot(Long id) {
        return slotRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found: " + id));
    }

    private FacilityReservation lockReservation(Long id) {

        Long slotId = repository.findSlotIdByReservationId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found: " + id));

        lockSlot(slotId);

        return repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found: " + id));
    }

    private FacilityReservationResponse toResponse(FacilityReservation r) {

        AvailabilitySlot slot = r.getSlot();
        PublicFacility facility = slot.getFacility();

        return new FacilityReservationResponse(
                r.getId(),
                r.getCitizenId(),
                slot.getId(),
                facility.getId(),
                facility.getName(),
                slot.getStartTime(),
                slot.getEndTime(),
                r.getReservationDate(),
                r.getStatus(),
                r.getNumberOfParticipants(),
                r.getCancellationReason(),
                r.getRejectionReason(),
                r.getCancelledAt(),
                r.getCreatedAt()
        );
    }

    // Update availability after booking or cancellation
    private void refreshSlotStatus(AvailabilitySlot slot) {

        if (slot.getStatus() == SlotStatus.BLOCKED) {
            return;
        }

        long booked = repository.countBySlot_IdAndStatusIn(
                slot.getId(), ACTIVE_STATUSES);

        long participants = repository.sumParticipantsBySlotAndStatuses(
                slot.getId(), ACTIVE_STATUSES);

        boolean full = booked >= slot.getMaxReservations()
                || participants >= slot.getFacility().getCapacity();

        slot.setStatus(full
                ? SlotStatus.BOOKED
                : SlotStatus.AVAILABLE);

        slotRepository.save(slot);
    }

    @Override
    @Transactional
    public FacilityReservationResponse createReservation(
            FacilityReservationRequest request) {

        AvailabilitySlot slot = lockSlot(request.slotId());

        if (slot.getFacility().getStatus() != FacilityStatus.ACTIVE) {
            throw new BookingConflictException("Facility is not active");
        }

        if (slot.getStatus() != SlotStatus.AVAILABLE
                || !slot.getStartTime().isAfter(LocalDateTime.now())) {

            throw new BookingConflictException("Slot is not available");
        }

        // Prevent duplicate active reservations
        if (repository.existsByCitizenIdAndSlot_IdAndStatusIn(
                request.citizenId(),
                request.slotId(),
                ACTIVE_STATUSES)) {

            throw new BookingConflictException(
                    "Citizen already has an active reservation");
        }

        long booked = repository.countBySlot_IdAndStatusIn(
                slot.getId(), ACTIVE_STATUSES);

        if (booked >= slot.getMaxReservations()) {
            throw new BookingConflictException("Slot is fully booked");
        }

        long participants = repository.sumParticipantsBySlotAndStatuses(
                slot.getId(), ACTIVE_STATUSES);

        if (participants + request.numberOfParticipants()
                > slot.getFacility().getCapacity()) {

            throw new BookingConflictException(
                    "Facility capacity exceeded");
        }

        FacilityReservation reservation = FacilityReservation.builder()
                .citizenId(request.citizenId())
                .slot(slot)
                .reservationDate(slot.getStartTime())
                .numberOfParticipants(request.numberOfParticipants())
                .status(ReservationStatus.PENDING)
                .build();

        repository.saveAndFlush(reservation);
        refreshSlotStatus(slot);

        return toResponse(reservation);
    }

    @Override
    public FacilityReservationResponse getReservationById(Long id) {
        return toResponse(findReservation(id));
    }

    @Override
    public List<FacilityReservationResponse> getAllReservations() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<FacilityReservationResponse> getReservationsByCitizen(
            String citizenId) {

        return repository.findByCitizenId(citizenId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<FacilityReservationResponse> getReservationsByFacility(
            Long facilityId) {

        return repository.findBySlot_Facility_Id(facilityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<FacilityReservationResponse> getReservationsByStatus(
            ReservationStatus status) {

        return repository.findByStatus(status)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public FacilityReservationResponse approveReservation(Long id) {

        FacilityReservation reservation = lockReservation(id);

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BookingConflictException(
                    "Only pending reservations can be approved");
        }

        if (!reservation.getSlot().getStartTime()
                .isAfter(LocalDateTime.now())
                || reservation.getSlot().getFacility().getStatus()
                != FacilityStatus.ACTIVE) {

            throw new BookingConflictException(
                    "Reservation can no longer be approved");
        }

        reservation.setStatus(ReservationStatus.APPROVED);

        return toResponse(repository.save(reservation));
    }

    @Override
    @Transactional
    public FacilityReservationResponse rejectReservation(
            Long id, String reason) {

        FacilityReservation reservation = lockReservation(id);

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BookingConflictException(
                    "Only pending reservations can be rejected");
        }

        reservation.setStatus(ReservationStatus.REJECTED);
        reservation.setRejectionReason(reason);

        repository.saveAndFlush(reservation);
        refreshSlotStatus(reservation.getSlot());

        return toResponse(reservation);
    }

    @Override
    @Transactional
    public FacilityReservationResponse cancelReservation(
            Long id, String reason) {

        FacilityReservation reservation = lockReservation(id);

        if (!ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw new BookingConflictException(
                    "Reservation cannot be cancelled");
        }

        if (!reservation.getSlot().getStartTime()
                .isAfter(LocalDateTime.now())) {

            throw new BookingConflictException(
                    "The reserved slot has already started");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancellationReason(reason);
        reservation.setCancelledAt(LocalDateTime.now());

        repository.saveAndFlush(reservation);
        refreshSlotStatus(reservation.getSlot());

        return toResponse(reservation);
    }

    @Override
    @Transactional
    public FacilityReservationResponse completeReservation(Long id) {

        FacilityReservation reservation = lockReservation(id);

        if (reservation.getStatus() != ReservationStatus.APPROVED
                || reservation.getSlot().getEndTime()
                .isAfter(LocalDateTime.now())) {

            throw new BookingConflictException(
                    "Reservation cannot be completed yet");
        }

        reservation.setStatus(ReservationStatus.COMPLETED);

        repository.saveAndFlush(reservation);
        refreshSlotStatus(reservation.getSlot());

        return toResponse(reservation);
    }
}