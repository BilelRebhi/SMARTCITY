package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.reservation.*;
import com.urbanpulse.smartplacesservice.enums.ReservationStatus;

import java.util.List;

public interface FacilityReservationService {

    FacilityReservationResponse createReservation(
            FacilityReservationRequest request);

    FacilityReservationResponse getReservationById(Long id);

    List<FacilityReservationResponse> getAllReservations();

    List<FacilityReservationResponse> getReservationsByCitizen(
            String citizenId);

    List<FacilityReservationResponse> getReservationsByFacility(
            Long facilityId);

    List<FacilityReservationResponse> getReservationsByStatus(
            ReservationStatus status);

    FacilityReservationResponse approveReservation(Long id);

    FacilityReservationResponse rejectReservation(Long id, String reason);

    FacilityReservationResponse cancelReservation(Long id, String reason);

    FacilityReservationResponse completeReservation(Long id);
}