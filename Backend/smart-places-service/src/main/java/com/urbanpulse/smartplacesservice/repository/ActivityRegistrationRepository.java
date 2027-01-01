
package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.ActivityRegistration;
import com.urbanpulse.smartplacesservice.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;
import java.util.Collection;

@Repository
public interface ActivityRegistrationRepository
        extends JpaRepository<ActivityRegistration, Long> {

    @Query("""
        select r.citizenId from ActivityRegistration r
        where r.citizenId = :subject and r.activity.facility.id = :facilityId and r.status = :status
        """)
    List<String> findUsageSubjects(@Param("subject") String subject,
                                   @Param("facilityId") Long facilityId,
                                   @Param("status") RegistrationStatus status);

    // Find all registrations of a citizen
    List<ActivityRegistration> findByCitizenId(String citizenId);

    // Find all registrations for an activity
    List<ActivityRegistration> findByActivity_Id(Long activityId);

    // Find registrations by status
    List<ActivityRegistration> findByStatus(
            RegistrationStatus status);

    // Find activity registrations by status
    List<ActivityRegistration> findByActivity_IdAndStatus(
            Long activityId, RegistrationStatus status);

    // Check if the citizen already has a registration
    boolean existsByCitizenIdAndActivity_Id(
            String citizenId, Long activityId);

    // Retrieve an existing registration
    Optional<ActivityRegistration> findByCitizenIdAndActivity_Id(
            String citizenId, Long activityId);

    // Count all registrations for an activity
    long countByActivity_Id(Long activityId);

    // Count registrations by activity and status
    long countByActivity_IdAndStatus(
            Long activityId, RegistrationStatus status);

    // Count registrations occupying activity capacity
    long countByActivity_IdAndStatusIn(
            Long activityId,
            Collection<RegistrationStatus> statuses);

    // Count registrations by status
    long countByStatus(RegistrationStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ActivityRegistration r WHERE r.id = :id")
    Optional<ActivityRegistration> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT r.activity.id FROM ActivityRegistration r WHERE r.id = :id")
    Optional<Long> findActivityIdByRegistrationId(@Param("id") Long id);
}
