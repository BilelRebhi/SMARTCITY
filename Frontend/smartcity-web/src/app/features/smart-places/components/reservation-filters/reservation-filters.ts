import { Component, input, model, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  FacilityReservationResponse,
  ReservationFiltersValue,
  initialFilters,
  reservationStatuses,
} from '../../models/reservation.model';
import { label } from '../../models/facility.model';
@Component({
  selector: 'sp-reservation-filters',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './reservation-filters.html',
  styleUrl: './reservation-filters.css',
})
export class ReservationFilters {
  reservations = input.required<FacilityReservationResponse[]>();
  filters = model<ReservationFiltersValue>(initialFilters);
  reset = initialFilters;
  statuses = reservationStatuses;
  label = label;
  facilities = computed(() =>
    Array.from(new Map(this.reservations().map((r) => [r.facilityId, r.facilityName]))).sort(
      (a, b) => a[1].localeCompare(b[1]),
    ),
  );
  change(patch: Partial<ReservationFiltersValue>) {
    this.filters.update((f) => ({ ...f, ...patch }));
  }
}
