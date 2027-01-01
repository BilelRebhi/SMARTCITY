package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.PublicFacility;
import com.urbanpulse.smartplacesservice.enums.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

// Project inventory labels for the selector and aggregate facts independently.
// Joining reservations, registrations and reviews together would multiply totals.
public interface StatisticsRepository extends Repository<PublicFacility, Long> {
    interface Inventory {
        Long getFacilityId();
        String getFacilityName();
        FacilityType getKind();
        FacilityStatus getState();
    }

    @Query("""
        select f.id as facilityId, f.name as facilityName, f.type as kind, f.status as state
        from PublicFacility f order by f.name, f.id
        """)
    List<Inventory> inventory();

    interface Supply {
        Long getFacilityId();
        long getPlaces();
    }

    @Query("""
        select f.id as facilityId, sum(f.capacity) as places
        from AvailabilitySlot s join s.facility f
        where (:host is null or f.id = :host) and s.status <> :blocked
          and (:since is null or s.startTime >= :since) and (:until is null or s.startTime < :until)
        group by f.id
        """)
    List<Supply> supply(@Param("host") Long host, @Param("since") LocalDateTime since,
                        @Param("until") LocalDateTime until, @Param("blocked") SlotStatus blocked);

    interface Booking {
        Long getFacilityId();
        ReservationStatus getState();
        SlotStatus getSlotState();
        int getPeriodYear();
        int getPeriodMonth();
        long getQuantity();
        long getParticipants();
    }

    @Query("""
        select s.facility.id as facilityId, r.status as state, s.status as slotState,
               year(s.startTime) as periodYear, month(s.startTime) as periodMonth,
               count(r) as quantity, sum(r.numberOfParticipants) as participants
        from FacilityReservation r join r.slot s
        where (:host is null or s.facility.id = :host)
          and (:since is null or s.startTime >= :since) and (:until is null or s.startTime < :until)
        group by s.facility.id, r.status, s.status, year(s.startTime), month(s.startTime)
        """)
    List<Booking> bookings(@Param("host") Long host, @Param("since") LocalDateTime since,
                           @Param("until") LocalDateTime until);

    interface Activities {
        ActivityStatus getState();
        long getQuantity();
        long getUpcoming();
    }

    @Query("""
        select a.status as state, count(a) as quantity,
               sum(case when a.status = :published and a.startTime > :now and f.status = :active
                        then 1 else 0 end) as upcoming
        from CommunityActivity a join a.facility f
        where (:host is null or f.id = :host)
          and (:since is null or a.startTime >= :since) and (:until is null or a.startTime < :until)
        group by a.status
        """)
    List<Activities> activities(@Param("host") Long host, @Param("since") LocalDateTime since,
                                @Param("until") LocalDateTime until, @Param("now") LocalDateTime now,
                                @Param("published") ActivityStatus published, @Param("active") FacilityStatus active);

    interface Participation {
        Long getActivityId();
        String getTitle();
        RegistrationStatus getState();
        int getPeriodYear();
        int getPeriodMonth();
        long getQuantity();
    }

    @Query("""
        select a.id as activityId, a.title as title, r.status as state,
               year(a.startTime) as periodYear, month(a.startTime) as periodMonth, count(r) as quantity
        from ActivityRegistration r join r.activity a
        where (:host is null or a.facility.id = :host)
          and (:since is null or a.startTime >= :since) and (:until is null or a.startTime < :until)
        group by a.id, a.title, r.status, year(a.startTime), month(a.startTime)
        """)
    List<Participation> participation(@Param("host") Long host, @Param("since") LocalDateTime since,
                                     @Param("until") LocalDateTime until);

    interface Ratings {
        Long getFacilityId();
        int getStars();
        long getQuantity();
    }

    @Query("""
        select r.facility.id as facilityId, r.rating as stars, count(r) as quantity
        from FacilityReview r
        where (:host is null or r.facility.id = :host)
          and (:since is null or r.createdAt >= :since) and (:until is null or r.createdAt < :until)
        group by r.facility.id, r.rating
        """)
    List<Ratings> ratings(@Param("host") Long host, @Param("since") LocalDateTime since,
                          @Param("until") LocalDateTime until);
}
