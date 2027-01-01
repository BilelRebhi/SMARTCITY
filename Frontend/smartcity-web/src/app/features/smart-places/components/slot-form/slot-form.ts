import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { SlotService, slotError } from '../../services/slot.service';
import { AvailabilitySlotResponse, validateSlot } from '../../models/slot.model';
import { PublicFacilityResponse } from '../../models/facility.model';
@Component({
  selector: 'sp-slot-form',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './slot-form.html',
  styleUrl: './slot-form.css',
})
export class SlotForm {
  facility = input.required<PublicFacilityResponse>();
  slots = input.required<AvailabilitySlotResponse[]>();
  created = output<AvailabilitySlotResponse>();
  cancelled = output<void>();
  private api = inject(SlotService);
  saving = signal(false);
  error = signal('');
  startTime = '';
  endTime = '';
  maxReservations = 1;
  save() {
    if (this.saving()) return;
    const p = this.facility();
    const body = {
      facilityId: p.id,
      startTime: this.startTime,
      endTime: this.endTime,
      maxReservations: this.maxReservations,
    };
    this.error.set(
      p.status === 'ACTIVE'
        ? validateSlot(body, this.slots())
        : 'Activate the facility before adding slots.',
    );
    if (this.error()) return;
    this.saving.set(true);
    this.api
      .create(body)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (s) => this.created.emit(s),
        error: (e) => this.error.set(slotError(e, 'Create')),
      });
  }
}
