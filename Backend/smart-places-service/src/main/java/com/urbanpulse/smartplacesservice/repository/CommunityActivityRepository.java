
package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.CommunityActivity;
import com.urbanpulse.smartplacesservice.enums.ActivityStatus;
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
public interface CommunityActivityRepository
        extends JpaRepository<CommunityActivity, Long> {

    boolean existsByFacility_IdAndEndTimeAfterAndStatusIn(
            Long facilityId, LocalDateTime now, List<ActivityStatus> statuses);

    boolean existsByFacility_IdAndEndTimeAfterAndStatusInAndCapacityGreaterThan(
            Long facilityId, LocalDateTime now, List<ActivityStatus> statuses, Integer capacity);

    // Find activities hosted by a facility
    List<CommunityActivity> findByFacility_Id(Long facilityId);

    // Find activities created by an organizer
    List<CommunityActivity> findByOrganizerId(String organizerId);

    // Find activities by status
    List<CommunityActivity> findByStatus(ActivityStatus status);

    // Search activities by title
    List<CommunityActivity> findByTitleContainingIgnoreCase(
            String title);

    // Find upcoming activities
    List<CommunityActivity>
    findByStatusAndStartTimeAfterOrderByStartTimeAsc(
            ActivityStatus status, LocalDateTime now);

    // Find activities scheduled during a period
    List<CommunityActivity> findByStartTimeBetween(
            LocalDateTime startDate,
            LocalDateTime endDate);

    // Find overlapping non-cancelled activities
    @Query("""
        SELECT a FROM CommunityActivity a
        WHERE a.facility.id = :facilityId
        AND a.status <> :excludedStatus
        AND a.startTime < :endTime
        AND a.endTime > :startTime
        """)
    List<CommunityActivity> findOverlappingActivities(
            @Param("facilityId") Long facilityId,
            @Param("excludedStatus") ActivityStatus excludedStatus,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("select a.facility.id from CommunityActivity a where a.id = :id")
    Optional<Long> findHostId(@Param("id") Long id);

    // Lock an activity during registration
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM CommunityActivity a WHERE a.id = :id")
    Optional<CommunityActivity> findByIdForUpdate(
            @Param("id") Long id);

    // Count activities by status
    long countByStatus(ActivityStatus status);

    // Count activities hosted by a facility
    long countByFacility_Id(Long facilityId);
}
