package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.slot.*;
import com.urbanpulse.smartplacesservice.enums.SlotStatus;

import java.util.List;

public interface AvailabilitySlotService {

    AvailabilitySlotResponse createSlot(AvailabilitySlotRequest request);

    AvailabilitySlotResponse getSlotById(Long id);

    List<AvailabilitySlotResponse> getAllSlots();

    List<AvailabilitySlotResponse> getSlotsByFacility(Long facilityId);

    List<AvailabilitySlotResponse> getAvailableSlots(Long facilityId);

    AvailabilitySlotResponse updateStatus(Long id, SlotStatus status);

    void deleteSlot(Long id);
}