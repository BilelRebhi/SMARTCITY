package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.dto.AccessiblePlaceRequest;
import com.campusverse.smartmobility.dto.AccessiblePlaceResponse;
import com.campusverse.smartmobility.entity.AccessiblePlace;
import com.campusverse.smartmobility.repository.AccessiblePlaceRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AccessiblePlaceService {

    private final AccessiblePlaceRepository repository;

    public AccessiblePlaceResponse create(AccessiblePlaceRequest request) {
        AccessiblePlace place = AccessiblePlace.builder()
                .name(request.getName())
                .accessibilityType(request.getAccessibilityType())
                .build();
        return toResponse(repository.save(place));
    }

    @Transactional(readOnly = true)
    public List<AccessiblePlaceResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AccessiblePlaceResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<AccessiblePlaceResponse> findByType(String accessibilityType) {
        return repository.findByAccessibilityType(accessibilityType).stream().map(this::toResponse).toList();
    }

    public AccessiblePlaceResponse update(Long id, AccessiblePlaceRequest request) {
        AccessiblePlace place = getOrThrow(id);
        place.setName(request.getName());
        place.setAccessibilityType(request.getAccessibilityType());
        return toResponse(repository.save(place));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("AccessiblePlace not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private AccessiblePlace getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("AccessiblePlace not found with id: " + id));
    }

    private AccessiblePlaceResponse toResponse(AccessiblePlace place) {
        return AccessiblePlaceResponse.builder()
                .id(place.getId())
                .name(place.getName())
                .accessibilityType(place.getAccessibilityType())
                .build();
    }
}
