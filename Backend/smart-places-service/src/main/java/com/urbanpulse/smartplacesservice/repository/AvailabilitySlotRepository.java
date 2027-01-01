
package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.AvailabilitySlot;
import com.urbanpulse.smartplacesservice.enums.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvailabilitySlotRepository
        extends JpaRepository<AvailabilitySlot, Long> {

    // Find all slots of a facility
    List<AvailabilitySlot> findByFacility_Id(Long facilityId);

    // Find slots by status
    List<AvailabilitySlot> findByStatus(SlotStatus status);

    // Find facility slots by status
    List<AvailabilitySlot> findByFacility_IdAndStatus(
            Long facilityId, SlotStatus status);

    // Find upcoming available slots
    List<AvailabilitySlot>
    findByFacility_IdAndStatusAndStartTimeAfterOrderByStartTimeAsc(
            Long facilityId,
            SlotStatus status,
            LocalDateTime now);

    // Find slots overlapping a given time interval
    @Query("""
        SELECT s FROM AvailabilitySlot s
        WHERE s.facility.id = :facilityId
        AND s.startTime < :endTime
        AND s.endTime > :startTime
        """)
    List<AvailabilitySlot> findOverlappingSlots(
            @Param("facilityId") Long facilityId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Lock a slot during a reservation transaction
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AvailabilitySlot s WHERE s.id = :id")
    Optional<AvailabilitySlot> findByIdForUpdate(
            @Param("id") Long id);

    // Count slots by facility and status
    long countByFacility_IdAndStatus(
            Long facilityId, SlotStatus status);
}
