package com.urbanpulse.smartplacesservice.dto.statistics;

import com.urbanpulse.smartplacesservice.enums.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record StatisticsOverview(
        LocalDate from, LocalDate to, Long facilityId, LocalDateTime asOf,
        List<Option> facilityOptions,
        long totalFacilities, Map<FacilityStatus, Long> facilityStatuses, Map<FacilityType, Long> facilityTypes,
        List<Facility> facilities, List<Facility> popularFacilities, List<Facility> topRatedFacilities,
        long totalReservations, Map<ReservationStatus, Long> reservationStatuses,
        Map<String, Long> reservationsByMonth, long requestedParticipants, long bookedParticipants,
        long offeredPlaces, long utilizedPlaces, Double utilizationRate, Double approvalRate, Double cancellationRate,
        long totalActivities, Map<ActivityStatus, Long> activityStatuses, long upcomingActivities,
        long totalRegistrations, Map<RegistrationStatus, Long> registrationStatuses,
        Double attendanceRate, Map<String, Long> participationByMonth, List<PopularActivity> popularActivities,
        long totalReviews, Double averageRating, Map<Integer, Long> ratings
) {
    public record Option(Long id, String name) {}
    public record Facility(Long id, String name, long reservations, long acceptedReservations,
                           long utilizedPlaces, long offeredPlaces, Double utilizationRate,
                           long reviews, Double averageRating) {}
    public record PopularActivity(Long id, String title, long participants) {}
}
