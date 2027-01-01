import { Component, input, output, computed } from '@angular/core';
import {
  FacilityReservationResponse,
  ReservationSelection,
  actionLabels,
  eligibleActions,
} from '../../models/reservation.model';
@Component({
  selector: 'sp-reservation-actions',
  standalone: true,
  imports: [],
  templateUrl: './reservation-actions.html',
  styleUrl: './reservation-actions.css',
})
export class ReservationActions {
  reservation = input.required<FacilityReservationResponse>();
  active = input.required<boolean>();
  now = input.required<number>();
  selected = output<ReservationSelection>();
  labels = actionLabels;
  actions = computed(() => eligibleActions(this.reservation(), this.active(), this.now()));
}
