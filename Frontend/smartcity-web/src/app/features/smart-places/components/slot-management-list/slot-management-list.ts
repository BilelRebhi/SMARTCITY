import {
  Component,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
  ElementRef,
} from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, map, Observable } from 'rxjs';
import {
  AvailabilitySlotResponse,
  SlotAction,
  SlotStatus,
  slotStatuses,
} from '../../models/slot.model';
import { SlotService, slotError } from '../../services/slot.service';
import { SlotCalendar } from '../slot-calendar/slot-calendar';
import { label } from '../../models/facility.model';
@Component({
  selector: 'sp-slot-management-list',
  standalone: true,
  imports: [SlotCalendar, DatePipe, FormsModule],
  templateUrl: './slot-management-list.html',
  styleUrl: './slot-management-list.css',
})
export class SlotManagementList {
  slots = input.required<AvailabilitySlotResponse[]>();
  changed = output<{ id: number; slot: AvailabilitySlotResponse | null; message: string }>();
  private api = inject(SlotService);
  private dialog = viewChild.required<ElementRef<HTMLDialogElement>>('confirm');
  pending = signal<SlotAction | null>(null);
  saving = signal(false);
  error = signal('');
  status = signal<SlotStatus | ''>('');
  statuses = slotStatuses;
  label = label;
  filtered = computed(() =>
    this.slots().filter((s) => !this.status() || s.status === this.status()),
  );
  open(action: SlotAction) {
    if (action.slot.status === 'BOOKED') return;
    this.error.set('');
    this.pending.set(action);
    this.dialog().nativeElement.showModal();
  }
  close() {
    this.dialog().nativeElement.close();
    this.pending.set(null);
  }
  submit() {
    const a = this.pending();
    if (!a || this.saving()) return;
    const id = a.slot.id;
    const request: Observable<AvailabilitySlotResponse | null> =
      a.kind === 'Delete'
        ? this.api.delete(id).pipe(map(() => null))
        : this.api.updateStatus(id, a.kind === 'Block' ? 'BLOCKED' : 'AVAILABLE');
    this.saving.set(true);
    this.error.set('');
    request.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: (slot) => {
        this.close();
        this.changed.emit({
          id,
          slot,
          message:
            a.kind === 'Delete'
              ? 'Slot deleted.'
              : a.kind === 'Block'
                ? 'Slot blocked.'
                : 'Slot unblocked.',
        });
      },
      error: (e) => this.error.set(slotError(e, a.kind)),
    });
  }
}
