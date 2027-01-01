import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  AvailabilitySlotRequest,
  AvailabilitySlotResponse,
  SlotStatus,
  SlotAction,
} from '../models/slot.model';
@Injectable({ providedIn: 'root' })
export class SlotService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/smartPlaces/slots';
  byFacility(id: number) {
    return this.http.get<AvailabilitySlotResponse[]>(this.base + '/facility/' + id);
  }
  available(id: number) {
    return this.http.get<AvailabilitySlotResponse[]>(this.base + '/facility/' + id + '/available');
  }
  create(body: AvailabilitySlotRequest) {
    return this.http.post<AvailabilitySlotResponse>(this.base, body);
  }
  updateStatus(id: number, status: Exclude<SlotStatus, 'BOOKED'>) {
    return this.http.patch<AvailabilitySlotResponse>(this.base + '/' + id + '/status', null, {
      params: { status },
    });
  }
  delete(id: number) {
    return this.http.delete<void>(this.base + '/' + id);
  }
}
export function slotError(e: HttpErrorResponse, action: SlotAction['kind'] | 'Create') {
  switch (e.status) {
    case 0:
      return 'Cannot reach Smart Places. Check your connection and try again.';
    case 401:
    case 403:
      return 'Staff access is required. Check your sign-in.';
    case 404:
      return 'The facility or slot is unavailable. Refresh the schedule.';
    case 400:
      return 'Check the dates and reservation limit. Both times must be in the future and the end must follow the start.';
    case 409: {
      if (action === 'Delete')
        return 'A slot with reservation history cannot be deleted, even after cancellation.';
      if (action !== 'Create')
        return 'Slots with pending or approved reservations cannot be blocked or unblocked. Refresh the schedule.';
      const detail = e.error?.message ?? e.error?.detail ?? e.error;
      if (detail === 'Facility is not active') return 'Activate the facility before adding slots.';
      if (detail === 'Slot overlaps an existing activity')
        return 'This time overlaps a community activity. Choose another interval.';
      if (detail === 'Slot overlaps an existing slot')
        return 'This time overlaps another slot. Refresh the schedule and choose a different interval.';
      return 'Check that the facility is active and the times do not overlap another slot or community activity.';
    }
    default:
      return 'The slot change could not be saved. Refresh and try again.';
  }
}
