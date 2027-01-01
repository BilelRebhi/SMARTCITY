export const slotStatuses = ['AVAILABLE', 'BLOCKED', 'BOOKED'] as const;
export type SlotStatus = (typeof slotStatuses)[number];
export interface AvailabilitySlotRequest {
  facilityId: number;
  startTime: string;
  endTime: string;
  maxReservations: number;
}
export interface AvailabilitySlotResponse extends AvailabilitySlotRequest {
  id: number;
  facilityName: string;
  status: SlotStatus;
}
export interface SlotAction {
  kind: 'Block' | 'Unblock' | 'Delete';
  slot: AvailabilitySlotResponse;
}
export function validateSlot(body: AvailabilitySlotRequest, slots: AvailabilitySlotResponse[]) {
  const start = Date.parse(body.startTime),
    end = Date.parse(body.endTime);
  if (!Number.isFinite(start) || !Number.isFinite(end))
    return 'Choose both a start and an end date and time.';
  if (start <= Date.now()) return 'Choose a start time in the future.';
  if (end <= start) return 'End time must be after start time.';
  if (
    !Number.isInteger(body.maxReservations) ||
    body.maxReservations < 1 ||
    body.maxReservations > 2147483647
  )
    return 'Maximum reservations must be a whole number from 1 to 2,147,483,647.';
  if (
    slots.some(
      (s) =>
        s.facilityId === body.facilityId &&
        Date.parse(s.startTime) < end &&
        Date.parse(s.endTime) > start,
    )
  )
    return 'This time overlaps an existing slot. Choose another interval.';
  return '';
}
