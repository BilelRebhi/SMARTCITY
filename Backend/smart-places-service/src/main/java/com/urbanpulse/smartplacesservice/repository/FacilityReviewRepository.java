
package com.urbanpulse.smartplacesservice.repository;

import com.urbanpulse.smartplacesservice.entity.FacilityReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacilityReviewRepository
        extends JpaRepository<FacilityReview, Long> {

    // Find all reviews of a facility
    List<FacilityReview> findByFacility_Id(Long facilityId);

    // Find reviews ordered from newest to oldest
    List<FacilityReview>
    findByFacility_IdOrderByCreatedAtDesc(Long facilityId);

    // Find reviews written by a citizen
    List<FacilityReview> findByCitizenId(String citizenId);

    // Check if the citizen already reviewed this facility
    boolean existsByCitizenIdAndFacility_Id(
            String citizenId, Long facilityId);

    // Retrieve an existing review
    Optional<FacilityReview> findByCitizenIdAndFacility_Id(
            String citizenId, Long facilityId);

    // Find reviews by rating
    List<FacilityReview> findByFacility_IdAndRating(
            Long facilityId, Integer rating);

    // Count reviews of a facility
    long countByFacility_Id(Long facilityId);

    // Count reviews for each rating
    long countByFacility_IdAndRating(
            Long facilityId, Integer rating);

    // Calculate the average rating of a facility
    @Query("""
        SELECT AVG(r.rating)
        FROM FacilityReview r
        WHERE r.facility.id = :facilityId
        """)
    Double findAverageRatingByFacilityId(
            @Param("facilityId") Long facilityId);

    // Calculate the global average rating
    @Query("SELECT AVG(r.rating) FROM FacilityReview r")
    Double findGlobalAverageRating();
}
