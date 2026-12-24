package com.urbanpulse.smartplacesservice.service.impl;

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
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacilityReviewServiceImpl implements FacilityReviewService {

    private final FacilityReviewRepository repository;
    private final PublicFacilityRepository facilityRepository;

    private FacilityReview findReview(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Review not found: " + id));
    }

    private FacilityReviewResponse toResponse(FacilityReview r) {

        return new FacilityReviewResponse(
                r.getId(),
                r.getFacility().getId(),
                r.getFacility().getName(),
                r.getCitizenId(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public FacilityReviewResponse createReview(
            FacilityReviewRequest request) {

        PublicFacility facility = facilityRepository
                .findById(request.facilityId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found"));

        // One review per citizen and facility
        if (repository.existsByCitizenIdAndFacility_Id(
                request.citizenId(), request.facilityId())) {

            throw new BookingConflictException(
                    "Citizen already reviewed this facility");
        }

        FacilityReview review = FacilityReview.builder()
                .facility(facility)
                .citizenId(request.citizenId())
                .rating(request.rating())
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
    public FacilityReviewResponse updateReview(
            Long id, FacilityReviewUpdateRequest request) {

        FacilityReview review = findReview(id);

        review.setRating(request.rating());
        review.setComment(request.comment());

        return toResponse(repository.saveAndFlush(review));
    }

    @Override
    public FacilityReviewResponse getReviewById(Long id) {
        return toResponse(findReview(id));
    }

    @Override
    public List<FacilityReviewResponse> getAllReviews() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<FacilityReviewResponse> getReviewsByFacility(Long facilityId) {

        return repository.findByFacility_IdOrderByCreatedAtDesc(facilityId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<FacilityReviewResponse> getReviewsByCitizen(String citizenId) {

        return repository.findByCitizenId(citizenId)
                .stream().map(this::toResponse).toList();
    }

    @Override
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
    public void deleteReview(Long id) {
        repository.delete(findReview(id));
    }
}