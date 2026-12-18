package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.dto.facility.*;
import com.urbanpulse.smartplacesservice.entity.PublicFacility;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.ResourceNotFoundException;
import com.urbanpulse.smartplacesservice.repository.PublicFacilityRepository;
import com.urbanpulse.smartplacesservice.service.PublicFacilityService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicFacilityServiceImpl implements PublicFacilityService {

    private final PublicFacilityRepository repository;

    private PublicFacility findFacility(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Facility not found: " + id));
    }

    private PublicFacilityResponse toResponse(PublicFacility f) {
        return new PublicFacilityResponse(
                f.getId(),
                f.getName(),
                f.getType(),
                f.getDescription(),
                f.getAddress(),
                f.getCapacity(),
                f.getOpeningHours(),
                f.getStatus(),
                f.getManagerId(),
                f.getLatitude(),
                f.getLongitude(),
                f.getImageUrl(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }

    private void applyRequest(
            PublicFacility facility, PublicFacilityRequest request) {

        facility.setName(request.name());
        facility.setType(request.type());
        facility.setDescription(request.description());
        facility.setAddress(request.address());
        facility.setCapacity(request.capacity());
        facility.setOpeningHours(request.openingHours());
        facility.setManagerId(request.managerId());
        facility.setLatitude(request.latitude());
        facility.setLongitude(request.longitude());
        facility.setImageUrl(request.imageUrl());
    }

    @Override
    @Transactional
    public PublicFacilityResponse createFacility(
            PublicFacilityRequest request) {

        PublicFacility facility = new PublicFacility();

        applyRequest(facility, request);
        facility.setStatus(FacilityStatus.ACTIVE);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    @Transactional
    public PublicFacilityResponse updateFacility(
            Long id, PublicFacilityRequest request) {

        PublicFacility facility = findFacility(id);

        applyRequest(facility, request);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    public PublicFacilityResponse getFacilityById(Long id) {
        return toResponse(findFacility(id));
    }

    @Override
    public List<PublicFacilityResponse> getAllFacilities() {
        return repository.findAll()
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> getFacilitiesByType(
            FacilityType type) {

        return repository.findByType(type)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> getFacilitiesByStatus(
            FacilityStatus status) {

        return repository.findByStatus(status)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> searchFacilities(String name) {
        return repository.findByNameContainingIgnoreCase(name)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<PublicFacilityResponse> getFacilitiesByManager(
            String managerId) {

        return repository.findByManagerId(managerId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public PublicFacilityResponse updateStatus(
            Long id, FacilityStatus status) {

        PublicFacility facility = findFacility(id);
        facility.setStatus(status);

        return toResponse(repository.saveAndFlush(facility));
    }

    @Override
    @Transactional
    public void deleteFacility(Long id) {

        PublicFacility facility = findFacility(id);

        // Preserve existing reservations and reviews
        facility.setStatus(FacilityStatus.INACTIVE);

        repository.save(facility);
    }
}