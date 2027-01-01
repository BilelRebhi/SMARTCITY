import { Component, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { toSignal } from '@angular/core/rxjs-interop';
import { interval, map } from 'rxjs';
import { FacilityReservationResponse, ReservationSelection } from '../../models/reservation.model';
import { ReservationDetails } from '../reservation-details/reservation-details';
import { ReservationActions } from '../reservation-actions/reservation-actions';
import { StatusBadge } from '../status-badge/status-badge';
@Component({
  selector: 'sp-reservation-table',
  standalone: true,
  imports: [DatePipe, ReservationDetails, ReservationActions, StatusBadge],
  templateUrl: './reservation-table.html',
  styleUrl: './reservation-table.css',
})
export class ReservationTable {
  rows = input.required<FacilityReservationResponse[]>();
  activeIds = input.required<Set<number>>();
  selected = output<ReservationSelection>();
  expanded = signal<number | null>(null);
  now = toSignal(interval(15000).pipe(map(() => Date.now())), { initialValue: Date.now() });
}
