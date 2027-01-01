package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import com.urbanpulse.smartplacesservice.enums.RegistrationStatus;
import com.urbanpulse.smartplacesservice.enums.ReservationStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;

import com.urbanpulse.smartplacesservice.dto.review.*;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.exception.*;
import com.urbanpulse.smartplacesservice.repository.*;
import com.urbanpulse.smartplacesservice.service.FacilityReviewService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

@Service
@PreAuthorize(PlacesAccess.STAFF)
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacilityReviewServiceImpl implements FacilityReviewService {

    private final FacilityReviewRepository repository;
    private final PublicFacilityRepository facilityRepository;
    private final FacilityReservationRepository reservations;
    private final ActivityRegistrationRepository registrations;
    private static final String USAGE_REQUIRED =
            "Complete a reservation or attend an activity at this facility before reviewing it.";

    private boolean hasUsedFacility(String subject, Long facilityId) {
        // Verify exact JWT subjects even if the database collation ignores case.
        return reservations.findUsageSubjects(subject, facilityId, ReservationStatus.COMPLETED)
                .contains(subject)
                || registrations.findUsageSubjects(subject, facilityId, RegistrationStatus.ATTENDED)
                .contains(subject);
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public ReviewEligibilityResponse eligibility(Long facilityId) {
        String subject = PlacesAccess.creator(null);
        if (!facilityRepository.existsById(facilityId)) {
            throw new ResourceNotFoundException("Facility not found: " + facilityId);
        }
        var existing = repository.findByCitizenIdAndFacility_Id(subject, facilityId)
                .filter(review -> subject.equals(review.getCitizenId()));
        if (existing.isPresent()) {
            return new ReviewEligibilityResponse(false, true, existing.get().getId(),
                    "You have already reviewed this facility.");
        }
        boolean eligible = hasUsedFacility(subject, facilityId);
        return new ReviewEligibilityResponse(eligible, false, null, eligible ? null : USAGE_REQUIRED);
    }

    private FacilityReview findReview(Long id) {
        FacilityReview review = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Review not found: " + id));
        PlacesAccess.requireOwnerOrStaff(review.getCitizenId());
        return review;
    }

    private FacilityReviewResponse toResponse(FacilityReview r) {
        return toResponse(r, r.getCitizenId());
    }

    private FacilityReviewResponse toResponse(FacilityReview r, String citizenId) {

        return new FacilityReviewResponse(
                r.getId(),
                r.getFacility().getId(),
                r.getFacility().getName(),
                citizenId,
                r.getRating(),
                r.getComment(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    @PreAuthorize(PlacesAccess.MEMBER)
    public FacilityReviewResponse createReview(
            FacilityReviewRequest request) {
        String citizenId = PlacesAccess.creator(request.citizenId());

        PublicFacility facility = facilityRepository
                .findById(request.facilityId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found"));

        // One review per citizen and facility
        if (repository.existsByCitizenIdAndFacility_Id(
                citizenId, request.facilityId())) {

            throw new BookingConflictException(
                    "Citizen already reviewed this facility");
        }

        if (!hasUsedFacility(citizenId, request.facilityId())) {
            throw new AccessDeniedException(USAGE_REQUIRED);
        }

        FacilityReview review = FacilityReview.builder()
                .facility(facility)
                .citizenId(citizenId)
                .rating(request.rating().intValueExact())
                .comment(request.comment())
                .build();

        try {
            return toResponse(repository.saveAndFlush(review));

        } catch (DataIntegrityViolationException e) {

            throw new BookingConflictException(
                    "Review conflicts with existing data");
        }
    }

    @Override
    @Transactional
    @PreAuthorize(PlacesAccess.MEMBER)
    public FacilityReviewResponse updateReview(
            Long id, FacilityReviewUpdateRequest request) {

        FacilityReview review = findReview(id);

        review.setRating(request.rating().intValueExact());
        review.setComment(request.comment());

        return toResponse(repository.saveAndFlush(review));
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public FacilityReviewResponse getReviewById(Long id) {
        return toResponse(findReview(id));
    }

    @Override
    public List<FacilityReviewResponse> getAllReviews() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public List<FacilityReviewResponse> getReviewsByFacility(Long facilityId) {

        return repository.findByFacility_IdOrderByCreatedAtDesc(facilityId)
                .stream().map(review -> toResponse(review, null)).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public List<FacilityReviewResponse> getReviewsByCitizen(String citizenId) {

        PlacesAccess.requireOwnerOrStaff(citizenId);
        return repository.findByCitizenId(citizenId)
                .stream().filter(row -> citizenId.equals(row.getCitizenId()))
                .map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize(PlacesAccess.MEMBER)
    public RatingResponse getAverageRating(Long facilityId) {

        if (!facilityRepository.existsById(facilityId)) {
            throw new ResourceNotFoundException(
                    "Facility not found: " + facilityId);
        }

        Double average = repository.findAverageRatingByFacilityId(facilityId);

        long total = repository.countByFacility_Id(facilityId);

        return new RatingResponse(facilityId, average, total);
    }

    @Override
    @Transactional
    @PreAuthorize(PlacesAccess.MEMBER)
    public void deleteReview(Long id) {
        repository.delete(findReview(id));
    }
}
