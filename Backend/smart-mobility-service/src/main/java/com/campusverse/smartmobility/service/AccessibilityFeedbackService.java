package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.dto.AccessibilityFeedbackRequest;
import com.campusverse.smartmobility.dto.AccessibilityFeedbackResponse;
import com.campusverse.smartmobility.entity.AccessibilityFeedback;
import com.campusverse.smartmobility.entity.AccessiblePlace;
import com.campusverse.smartmobility.repository.AccessibilityFeedbackRepository;
import com.campusverse.smartmobility.repository.AccessiblePlaceRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AccessibilityFeedbackService {

    private final AccessibilityFeedbackRepository repository;
    private final AccessiblePlaceRepository accessiblePlaceRepository;

    public AccessibilityFeedbackResponse create(AccessibilityFeedbackRequest request) {
        AccessiblePlace place = accessiblePlaceRepository.findById(request.getAccessiblePlaceId())
                .orElseThrow(() -> new EntityNotFoundException("AccessiblePlace not found with id: " + request.getAccessiblePlaceId()));

        AccessibilityFeedback feedback = AccessibilityFeedback.builder()
                .comment(request.getComment())
                .rating(request.getRating())
                .accessiblePlace(place)
                .build();
        return toResponse(repository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<AccessibilityFeedbackResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AccessibilityFeedbackResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<AccessibilityFeedbackResponse> findByPlace(Long placeId) {
        return repository.findByAccessiblePlaceId(placeId).stream().map(this::toResponse).toList();
    }

    public AccessibilityFeedbackResponse update(Long id, AccessibilityFeedbackRequest request) {
        AccessibilityFeedback feedback = getOrThrow(id);
        AccessiblePlace place = accessiblePlaceRepository.findById(request.getAccessiblePlaceId())
                .orElseThrow(() -> new EntityNotFoundException("AccessiblePlace not found with id: " + request.getAccessiblePlaceId()));
        feedback.setComment(request.getComment());
        feedback.setRating(request.getRating());
        feedback.setAccessiblePlace(place);
        return toResponse(repository.save(feedback));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("AccessibilityFeedback not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private AccessibilityFeedback getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("AccessibilityFeedback not found with id: " + id));
    }

    private AccessibilityFeedbackResponse toResponse(AccessibilityFeedback feedback) {
        return AccessibilityFeedbackResponse.builder()
                .id(feedback.getId())
                .comment(feedback.getComment())
                .rating(feedback.getRating())
                .accessiblePlaceId(feedback.getAccessiblePlace().getId())
                .accessiblePlaceName(feedback.getAccessiblePlace().getName())
                .build();
    }
}
