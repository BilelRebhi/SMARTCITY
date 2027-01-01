import { Component, input, inject, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { forkJoin, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { SlotService } from '../../services/slot.service';
import { FacilityService } from '../../services/facility.service';
import { AvailabilitySlotResponse } from '../../models/slot.model';
import { SlotManagementList } from '../../components/slot-management-list/slot-management-list';
import { SlotForm } from '../../components/slot-form/slot-form';
import { LoadState } from '../../components/load-state/load-state';
import { StatusBadge } from '../../components/status-badge/status-badge';
@Component({
  selector: 'sp-slot-management',
  standalone: true,
  imports: [RouterLink, SlotManagementList, SlotForm, StatusBadge, LoadState],
  templateUrl: './slot-management.html',
  styleUrl: './slot-management.css',
})
export class SlotManagement {
  facilityId = input.required<string>();
  private facilities = inject(FacilityService);
  private api = inject(SlotService);
  adding = linkedSignal(() => {
    this.facilityId();
    return false;
  });
  notice = linkedSignal(() => {
    this.facilityId();
    return '';
  });
  schedule = rxResource({
    params: () => this.facilityId(),
    stream: ({ params }) => {
      if (!/^[1-9]\d*$/.test(params) || !Number.isSafeInteger(+params))
        return throwError(() => new HttpErrorResponse({ status: 404 }));
      return forkJoin({
        facility: this.facilities.get(+params),
        slots: this.api.byFacility(+params),
      });
    },
  });
  missing() {
    const e = this.schedule.error();
    return e instanceof HttpErrorResponse && e.status === 404;
  }
  created(slot: AvailabilitySlotResponse) {
    this.adding.set(false);
    this.schedule.update((data) => data && { ...data, slots: [...data.slots, slot] });
    this.notice.set('Slot created. Clear any filters to see all times.');
  }
  changed({
    id,
    slot,
    message,
  }: {
    id: number;
    slot: AvailabilitySlotResponse | null;
    message: string;
  }) {
    this.schedule.update(
      (data) =>
        data && {
          ...data,
          slots: slot
            ? data.slots.map((s) => (s.id === id ? slot : s))
            : data.slots.filter((s) => s.id !== id),
        },
    );
    this.notice.set(message);
  }
}
