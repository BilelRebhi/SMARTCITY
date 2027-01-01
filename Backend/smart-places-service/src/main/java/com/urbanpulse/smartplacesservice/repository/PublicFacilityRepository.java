
package com.urbanpulse.smartplacesservice.repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import com.urbanpulse.smartplacesservice.entity.PublicFacility;
import com.urbanpulse.smartplacesservice.enums.FacilityType;
import com.urbanpulse.smartplacesservice.enums.FacilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PublicFacilityRepository
        extends JpaRepository<PublicFacility, Long> {

    // Lock only the parent before accessing any mutable schedule rows.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from PublicFacility f where f.id = (select s.facility.id from AvailabilitySlot s where s.id = :id)")
    Optional<PublicFacility> lockForSlot(@Param("id") Long id);

    // Find facilities by type
    List<PublicFacility> findByType(FacilityType type);

    // Find facilities by status
    List<PublicFacility> findByStatus(FacilityStatus status);

    // Filter by type and status
    List<PublicFacility> findByTypeAndStatus(
            FacilityType type, FacilityStatus status);

    // Search facilities by name
    List<PublicFacility> findByNameContainingIgnoreCase(String name);

    // Search facilities by location
    List<PublicFacility> findByAddressContainingIgnoreCase(String address);

    // Find facilities managed by a specific manager
    List<PublicFacility> findByManagerId(String managerId);

    // Find facilities with sufficient capacity
    List<PublicFacility> findByCapacityGreaterThanEqual(Integer capacity);

    // Count facilities by status
    long countByStatus(FacilityStatus status);

    // Count facilities by type
    long countByType(FacilityType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM PublicFacility f WHERE f.id = :id")
    Optional<PublicFacility> findByIdForUpdate(@Param("id") Long id);

}
