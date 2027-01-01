package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.entity.AvailabilitySlot;
import com.urbanpulse.smartplacesservice.enums.ReservationStatus;
import com.urbanpulse.smartplacesservice.enums.SlotStatus;

import java.util.List;

final class SlotCapacity {
    static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

    private SlotCapacity() {}

    static void refresh(AvailabilitySlot slot, long bookings, long participants, int capacity) {
        if (slot.getStatus() != SlotStatus.BLOCKED) {
            boolean full = bookings >= slot.getMaxReservations() || participants >= capacity;
            slot.setStatus(full ? SlotStatus.BOOKED : SlotStatus.AVAILABLE);
        }
    }
}
