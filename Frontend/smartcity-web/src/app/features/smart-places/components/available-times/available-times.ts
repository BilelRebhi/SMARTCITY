import { Component, input, inject, signal, computed, DestroyRef, SimpleChanges } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReservationService, citizenReservationError } from '../../services/reservation.service';
import { AvailabilitySlotResponse } from '../../models/slot.model';
import { ListState } from '../../services/list-state';
import { SlotCalendar } from '../slot-calendar/slot-calendar';
import { SlotService } from '../../services/slot.service';
import { LoadState } from '../load-state/load-state';
@Component({
  selector: 'sp-available-times',
  standalone: true,
  imports: [SlotCalendar, LoadState, DatePipe],
  templateUrl: './available-times.html',
  styleUrl: './available-times.css',
})
export class AvailableTimes {
  facilityId = input.required<number>();
  private api = inject(SlotService);
  lazy = input(false);
  slots = new ListState(() => this.api.available(this.facilityId()), false);
  bookingCapacity = input<number | null>(null);
  private reservations = inject(ReservationService);
  private destroy = inject(DestroyRef);
  now = input<number>();
  available = computed(() => {
    if (!this.bookingCapacity()) return this.slots.value();
    const now = this.now() ?? Date.now();
    return this.slots.value().filter(s =>
      s.facilityId === this.facilityId() && s.status === 'AVAILABLE' && Date.parse(s.startTime) > now);
  });
  selected = signal<AvailabilitySlotResponse | null>(null);
  count = signal<number | null>(1);
  busy = signal(false);
  error = signal('');
  notice = signal('');
  valid = computed(() => {
    const count = this.count();
    return count !== null && Number.isInteger(count) && count > 0 && count <= (this.bookingCapacity() ?? 0);
  });

  choose(slot: AvailabilitySlotResponse) {
    if (this.busy()) return;
    this.notice.set('');
    this.error.set('');
    this.selected.set(slot);
    this.count.set(1);
  }

  changeDate(date: string) {
    if (date && this.selected() && !this.selected()?.startTime.startsWith(date)) {
      this.selected.set(null);
      this.error.set('');
    }
  }

  submit() {
    const slot = this.selected();
    const numberOfParticipants = this.count();
    if (this.busy() || !slot || numberOfParticipants === null || !this.valid()) return;
    if (!this.available().includes(slot) || Date.parse(slot.startTime) <= Date.now()) {
      this.error.set('This time is no longer available. Choose another time.');
      this.selected.set(null);
      this.slots.reload();
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.reservations.create({ slotId: slot.id, numberOfParticipants })
      .pipe(takeUntilDestroyed(this.destroy)).subscribe({
        next: row => {
          this.busy.set(false);
          if (slot.facilityId !== this.facilityId()) return;
          this.notice.set('Reservation #' + row.id + ' submitted. PENDING administrative approval.');
          this.selected.set(null);
          this.slots.reload();
        },
        error: e => {
          this.busy.set(false);
          if (slot.facilityId !== this.facilityId()) return;
          this.error.set(citizenReservationError(e, 'create'));
          if (e.status === 409 || e.status === 404) {
            this.selected.set(null);
            this.slots.reload();
          }
        },
      });
  }

  ngOnChanges(changes: SimpleChanges) {
    if (!changes['facilityId'] && !changes['lazy'] && !changes['bookingCapacity']) return;
    this.selected.set(null);
    this.notice.set('');
    this.error.set('');
    if (!this.lazy()) this.slots.reload();
  }
}
