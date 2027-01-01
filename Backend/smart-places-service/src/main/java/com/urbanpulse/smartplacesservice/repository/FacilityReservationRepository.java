
package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.FacilityReservation;
import com.urbanpulse.smartplacesservice.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;

@Repository
public interface FacilityReservationRepository
        extends JpaRepository<FacilityReservation, Long> {

    @Query("""
        select r.citizenId from FacilityReservation r
        where r.citizenId = :subject and r.slot.facility.id = :facilityId and r.status = :status
        """)
    List<String> findUsageSubjects(@Param("subject") String subject,
                                   @Param("facilityId") Long facilityId,
                                   @Param("status") ReservationStatus status);

    @Query("""
        select r from FacilityReservation r join fetch r.slot
        where r.slot.facility.id = :facilityId and r.slot.endTime > :now
          and r.status in :statuses
        """)
    List<FacilityReservation> findActiveForFacility(
            @Param("facilityId") Long facilityId, @Param("now") LocalDateTime now,
            @Param("statuses") List<ReservationStatus> statuses);

    boolean existsBySlot_Facility_IdAndSlot_EndTimeAfterAndStatusIn(
            Long facilityId, LocalDateTime now, List<ReservationStatus> statuses);

    // Find reservations made by a citizen
    List<FacilityReservation> findByCitizenId(String citizenId);

    // Find reservations of a specific slot
    List<FacilityReservation> findBySlot_Id(Long slotId);

    // Find reservations by status
    List<FacilityReservation> findByStatus(
            ReservationStatus status);

    // Find citizen reservations by status
    List<FacilityReservation> findByCitizenIdAndStatus(
            String citizenId, ReservationStatus status);

    // Find all reservations of a facility
    List<FacilityReservation> findBySlot_Facility_Id(
            Long facilityId);

    // Find facility reservations by status
    List<FacilityReservation> findBySlot_Facility_IdAndStatus(
            Long facilityId, ReservationStatus status);

    // Prevent duplicate active reservations
    boolean existsByCitizenIdAndSlot_IdAndStatusIn(
            String citizenId,
            Long slotId,
            Collection<ReservationStatus> statuses);

    // Count reservations consuming slot availability
    long countBySlot_IdAndStatusIn(
            Long slotId,
            Collection<ReservationStatus> statuses);

    // Count reservations by status
    long countByStatus(ReservationStatus status);

    // Count reservations of a facility
    long countBySlot_Facility_Id(Long facilityId);

    // Find reservations created during a period
    List<FacilityReservation> findByCreatedAtBetween(
            LocalDateTime startDate,
            LocalDateTime endDate);

    // Calculate total participants for a slot
    @Query("""
        SELECT COALESCE(SUM(r.numberOfParticipants), 0)
        FROM FacilityReservation r
        WHERE r.slot.id = :slotId
        AND r.status IN :statuses
        """)
    long sumParticipantsBySlotAndStatuses(
            @Param("slotId") Long slotId,
            @Param("statuses")
            Collection<ReservationStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM FacilityReservation r WHERE r.id = :id")
    Optional<FacilityReservation> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT r.slot.id FROM FacilityReservation r WHERE r.id = :id")
    Optional<Long> findSlotIdByReservationId(@Param("id") Long id);
}
