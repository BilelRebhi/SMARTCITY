import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DestroyRef } from '@angular/core';
import { forkJoin, finalize, map } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../../../auth';
import { FacilityService } from '../../services/facility.service';
import { SlotService } from '../../services/slot.service';
import { ReservationService, reservationError } from '../../services/reservation.service';
import {
  ReservationSelection,
  initialFilters,
  eligibleActions,
  requiresReason,
  actionLabels,
  successLabels,
} from '../../models/reservation.model';
import { ReservationTable } from '../../components/reservation-table/reservation-table';
import { ReservationFilters } from '../../components/reservation-filters/reservation-filters';
import { ReasonDialog } from '../../components/reason-dialog/reason-dialog';
import { LoadState } from '../../components/load-state/load-state';
import { StatusBadge } from '../../components/status-badge/status-badge';
@Component({
  selector: 'sp-reservation-management',
  standalone: true,
  imports: [
    RouterLink,
    DatePipe,
    ReservationTable,
    ReservationFilters,
    ReasonDialog,
    LoadState,
    StatusBadge,
  ],
  templateUrl: './reservation-management.html',
  styleUrl: './reservation-management.css',
})
export class ReservationManagement {
  readonly auth = inject(AuthService);
  private readonly api = inject(ReservationService);
  private readonly facilities = inject(FacilityService);
  private readonly slots = inject(SlotService);
  private readonly destroyRef = inject(DestroyRef);
  readonly filters = signal(initialFilters);
  readonly selected = signal<ReservationSelection | null>(null);
  readonly saving = signal(false);
  readonly notice = signal('');
  readonly error = signal('');
  readonly dialogError = signal('');
  readonly labels = actionLabels;
  readonly needsReason = requiresReason;
  private readonly affected = signal<{ facilityId: number; slotId: number } | undefined>(undefined);
  readonly data = rxResource({
    params: () => (this.auth.staff() ? true : undefined),
    stream: () =>
      forkJoin({
        rows: this.api.list(),
        activeIds: this.facilities
          .list()
          .pipe(map((all) => new Set(all.filter((f) => f.status === 'ACTIVE').map((f) => f.id)))),
      }),
  });
  readonly updatedSlot = rxResource({
    params: () => (this.auth.staff() ? this.affected() : undefined),
    stream: ({ params }) =>
      this.slots
        .byFacility(params.facilityId)
        .pipe(map((slots) => slots.find((s) => s.id === params.slotId) ?? null)),
  });
  readonly visible = computed(() => {
    const { query, facilityId, date, status } = this.filters();
    const q = query.trim().toLowerCase();
    if (!this.data.hasValue()) return [];
    return this.data
      .value()
      .rows.filter(
        (r) =>
          (!facilityId || facilityId === r.facilityId) &&
          (!status || status === r.status) &&
          (!date || r.startTime.startsWith(date)) &&
          (!q || r.facilityName.toLowerCase().includes(q) || ('#' + r.id).includes(q)),
      );
  });
  refresh() {
    this.notice.set('');
    this.error.set('');
    this.affected.set(undefined);
    this.data.reload();
  }
  open(selection: ReservationSelection) {
    this.dialogError.set('');
    this.error.set('');
    this.notice.set('');
    this.affected.set(undefined);
    this.selected.set(selection);
  }
  private conflict(message: string) {
    this.selected.set(null);
    this.error.set(message);
    this.data.reload();
  }
  confirm(reason: string) {
    const choice = this.selected();
    if (!choice || !this.auth.staff() || this.saving() || !this.data.hasValue()) return;
    const { reservation: r, action } = choice;
    if (
      !eligibleActions(r, this.data.value().activeIds.has(r.facilityId), Date.now()).includes(
        action,
      )
    ) {
      this.conflict(
        'This action is no longer available. Check the slot times and reservation status.',
      );
      return;
    }
    const body = { reason: reason.trim() };
    if (requiresReason(action) && (!body.reason || reason.length > 1000)) {
      this.dialogError.set('Enter a nonblank reason of at most 1,000 characters.');
      return;
    }
    const requests = {
      approve: () => this.api.approve(r.id),
      reject: () => this.api.reject(r.id, body),
      cancel: () => this.api.cancel(r.id, body),
      complete: () => this.api.complete(r.id),
    };
    this.saving.set(true);
    this.dialogError.set('');
    requests[action]()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.selected.set(null);
          this.notice.set('Reservation #' + result.id + ' ' + successLabels[action] + '.');
          this.affected.set({ facilityId: result.facilityId, slotId: result.slotId });
          this.data.reload();
        },
        error: (e: HttpErrorResponse) => {
          const message = reservationError(e, action);
          if ([404, 409].includes(e.status)) this.conflict(message);
          else this.dialogError.set(message);
        },
      });
  }
}
