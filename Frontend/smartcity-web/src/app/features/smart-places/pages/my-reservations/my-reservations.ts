import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import { AuthService } from '../../../../auth';
import { eligibleActions, FacilityReservationResponse, initialFilters } from '../../models/reservation.model';
import { ReservationService, citizenReservationError } from '../../services/reservation.service';
import { ListState } from '../../services/list-state';
import { activityClock } from '../../services/activity-clock';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { ReasonDialog } from '../../components/reason-dialog/reason-dialog';
import { ReservationFilters } from '../../components/reservation-filters/reservation-filters';
import { ReservationDetails } from '../../components/reservation-details/reservation-details';
import { LoadState } from '../../components/load-state/load-state';

@Component({
  selector: 'sp-my-reservations',
  standalone: true,
  imports: [DatePipe, RouterLink, StatusBadge, ReasonDialog, ReservationFilters, ReservationDetails, LoadState],
  templateUrl: './my-reservations.html',
  styleUrl: './my-reservations.css',
})
export class MyReservations {
  private api = inject(ReservationService);
  private auth = inject(AuthService);
  private destroy = inject(DestroyRef);
  now = activityClock();
  loadError = signal('');
  data = new ListState<FacilityReservationResponse>(() => this.api.mine().pipe(
    tap({ error: e => this.loadError.set(citizenReservationError(e, 'list')) }),
  ));
  filters = signal(initialFilters);
  ascending = signal(false);
  selected = signal<FacilityReservationResponse | null>(null);
  busy = signal(false);
  notice = signal('');
  error = signal('');
  visible = computed(() => {
    const { query, date, status, facilityId } = this.filters();
    const term = query.trim().toLowerCase();
    const direction = this.ascending() ? 1 : -1;
    return this.data.value().filter(r =>
      (!facilityId || r.facilityId === facilityId) &&
      (!status || r.status === status) && (!date || r.startTime.startsWith(date)) &&
      (r.facilityName.toLowerCase().includes(term) || ('#' + r.id).includes(term))
    ).sort((a, b) => direction * (a.startTime.localeCompare(b.startTime) || a.id - b.id));
  });

  eligible(row: FacilityReservationResponse, now: number) {
    return row.citizenId === this.auth.subject && eligibleActions(row, false, now).includes('cancel');
  }

  open(row: FacilityReservationResponse) {
    this.notice.set('');
    this.error.set('');
    this.selected.set(row);
  }

  cancel(reason: string) {
    const row = this.selected();
    if (!row || this.busy() || !reason.trim() || reason.length > 1000) return;
    if (!this.eligible(row, Date.now())) {
      this.selected.set(null);
      this.error.set('This reservation can no longer be cancelled.');
      this.data.reload();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.api.cancel(row.id, { reason: reason.trim() }).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: () => {
        this.busy.set(false);
        this.selected.set(null);
        this.notice.set('Reservation #' + row.id + ' cancelled.');
        this.data.reload();
      },
      error: e => {
        this.busy.set(false);
        this.error.set(citizenReservationError(e, 'cancel'));
        if (e.status !== 400) this.selected.set(null);
        if ([404, 409, 0].includes(e.status)) this.data.reload();
      },
    });
  }
}
