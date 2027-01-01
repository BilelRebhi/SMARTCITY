package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.facility.*;
import com.urbanpulse.smartplacesservice.enums.*;

import java.util.List;

public interface PublicFacilityService {

    PublicFacilityResponse createFacility(PublicFacilityRequest request);

    PublicFacilityResponse updateFacility(
            Long id, PublicFacilityRequest request);

    PublicFacilityResponse getFacilityById(Long id);

    List<PublicFacilityResponse> getAllFacilities();

    List<PublicFacilityResponse> getFacilitiesByType(FacilityType type);

    List<PublicFacilityResponse> getFacilitiesByStatus(FacilityStatus status);

    List<PublicFacilityResponse> searchFacilities(String name);

    List<PublicFacilityResponse> getFacilitiesByManager(String managerId);

    PublicFacilityResponse updateStatus(Long id, FacilityStatus status);

    void deleteFacility(Long id);
}