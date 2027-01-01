package com.urbanpulse.smartplacesservice;

import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.service.StatisticsService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:places_stats;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@Transactional
class StatisticsTests {
    @Autowired EntityManager em;
    @Autowired StatisticsService service;

    @BeforeEach
    void staff() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("staff", "unused", "ROLE_ADMIN"));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private PublicFacility host(String name, FacilityStatus status) {
        var f = PublicFacility.builder().name(name).type(FacilityType.LIBRARY)
                .address("Main").status(status).capacity(20).build();
        em.persist(f);
        return f;
    }

    private AvailabilitySlot slot(PublicFacility f, LocalDateTime start, SlotStatus status) {
        var s = AvailabilitySlot.builder().facility(f).startTime(start).endTime(start.plusHours(1))
                .status(status).maxReservations(10).build();
        em.persist(s);
        return s;
    }

    private void book(AvailabilitySlot s, ReservationStatus status, int size) {
        em.persist(FacilityReservation.builder().slot(s).citizenId(status.name())
                .reservationDate(s.getStartTime()).status(status).numberOfParticipants(size).build());
    }

    private CommunityActivity activity(PublicFacility f, LocalDateTime start, ActivityStatus status) {
        var a = CommunityActivity.builder().facility(f).organizerId("staff").title("Reading")
                .startTime(start).endTime(start.plusHours(1)).status(status).capacity(10).build();
        em.persist(a);
        return a;
    }

    private void register(CommunityActivity a, RegistrationStatus status) {
        em.persist(ActivityRegistration.builder().activity(a).citizenId(status.name()).status(status).build());
    }

    private void rate(PublicFacility f, String user, int stars) {
        em.persist(FacilityReview.builder().citizenId(user).facility(f).rating(stars).build());
    }

    @Test
    void noDataHasZeroCountsAndUndefinedRates() {
        var d = service.overview(null, null, null);
        assertEquals(0, d.totalFacilities());
        assertEquals(0, d.totalReservations());
        assertEquals(0, d.totalActivities());
        assertEquals(0, d.totalReviews());
        assertEquals(5, d.ratings().size());
        assertNull(d.approvalRate());
        assertNull(d.cancellationRate());
        assertNull(d.attendanceRate());
        assertNull(d.utilizationRate());
        assertNull(d.averageRating());
    }

    @Test
    void countsPlacesOncePerNonBlockedSlotAndUsesInclusiveLocalDays() {
        var f = host("Central", FacilityStatus.ACTIVE);
        var other = host("West", FacilityStatus.INACTIVE);
        LocalDate date = LocalDate.of(2025, 1, 31);
        var first = slot(f, date.atStartOfDay(), SlotStatus.AVAILABLE);
        book(first, ReservationStatus.APPROVED, 3);
        book(first, ReservationStatus.COMPLETED, 5);
        book(first, ReservationStatus.CANCELLED, 2);
        book(first, ReservationStatus.PENDING, 1);
        book(first, ReservationStatus.REJECTED, 4);
        slot(f, date.atTime(12, 0), SlotStatus.BLOCKED);
        slot(f, date.atTime(23, 0), SlotStatus.AVAILABLE);
        book(slot(f, date.plusDays(1).atStartOfDay(), SlotStatus.AVAILABLE), ReservationStatus.APPROVED, 4);
        book(slot(other, date.atStartOfDay(), SlotStatus.AVAILABLE), ReservationStatus.APPROVED, 7);
        em.flush();
        var d = service.overview(date, date, f.getId());
        assertEquals(1, d.totalFacilities());
        assertEquals(5, d.totalReservations());
        for (var state : ReservationStatus.values()) assertEquals(1L, d.reservationStatuses().get(state));
        assertEquals(5L, d.reservationsByMonth().get("2025-01"));
        assertEquals(1, d.reservationsByMonth().size());
        assertEquals(15, d.requestedParticipants());
        assertEquals(8, d.bookedParticipants());
        assertEquals(40, d.offeredPlaces());
        assertEquals(20.0, d.utilizationRate(), 0.001);
        assertEquals(20.0, d.cancellationRate(), 0.001);
        assertEquals(200.0 / 3, d.approvalRate(), 0.001);
        assertEquals(2, d.facilities().get(0).acceptedReservations());
        assertEquals(f.getId(), d.popularFacilities().get(0).id());
        assertEquals(2L, d.popularFacilities().get(0).acceptedReservations());
        assertTrue(d.topRatedFacilities().isEmpty());
        assertEquals(1L, service.overview(date.plusDays(1), null, null).totalReservations());
        assertEquals(6L, service.overview(null, date, null).totalReservations());
    }

    @Test
    void participationExcludesCancellationsAndUsesActivityMonth() {
        var f = host("Central", FacilityStatus.ACTIVE);
        var past = LocalDateTime.of(2020, 3, 1, 10, 0);
        var a = activity(f, past, ActivityStatus.COMPLETED);
        register(a, RegistrationStatus.ATTENDED);
        register(a, RegistrationStatus.ABSENT);
        register(a, RegistrationStatus.CANCELLED);
        var future = LocalDateTime.now().plusDays(5);
        register(activity(f, future, ActivityStatus.PUBLISHED), RegistrationStatus.CONFIRMED);
        activity(f, future.plusHours(2), ActivityStatus.DRAFT);
        em.flush();
        var d = service.overview(null, null, null);
        assertEquals(3, d.totalActivities());
        assertEquals(1L, d.activityStatuses().get(ActivityStatus.COMPLETED));
        assertEquals(1, d.upcomingActivities());
        assertEquals(4, d.totalRegistrations());
        assertEquals(1L, d.registrationStatuses().get(RegistrationStatus.CANCELLED));
        assertEquals(50.0, d.attendanceRate(), 0.001);
        assertEquals(1L, d.participationByMonth().get(YearMonth.from(past).toString()));
        assertEquals(2, d.popularActivities().size());
        var historical = service.overview(past.toLocalDate(), past.toLocalDate(), f.getId());
        assertEquals(3, historical.totalRegistrations());
        assertEquals(1, historical.popularActivities().get(0).participants());
    }

    @Test
    void weightsIndividualReviewsAndPreservesUnratedFacilities() {
        var first = host("A", FacilityStatus.ACTIVE);
        var second = host("B", FacilityStatus.UNDER_MAINTENANCE);
        host("C", FacilityStatus.CLOSED);
        rate(first, "one", 5);
        rate(first, "two", 5);
        rate(second, "three", 2);
        em.flush();
        var d = service.overview(null, null, null);
        assertEquals(3L, d.facilityTypes().get(FacilityType.LIBRARY));
        assertEquals(1L, d.facilityStatuses().get(FacilityStatus.CLOSED));
        assertEquals(1L, d.facilityStatuses().get(FacilityStatus.UNDER_MAINTENANCE));
        assertEquals(4.0, d.averageRating(), 0.001);
        assertEquals(2L, d.ratings().get(5));
        assertEquals(1L, d.ratings().get(2));
        assertEquals(2L, d.facilities().get(0).reviews());
        assertNull(d.facilities().get(2).averageRating());
        assertEquals(2, d.topRatedFacilities().size());
        assertEquals(first.getId(), d.topRatedFacilities().get(0).id());
        assertEquals(2L, d.topRatedFacilities().get(0).reviews());
        assertTrue(d.popularFacilities().isEmpty());
        assertEquals(2.0, service.overview(null, null, second.getId()).averageRating(), 0.001);
        assertEquals(0, service.overview(null, LocalDate.of(2000, 1, 1), null).totalReviews());
    }
}
