import { Component, input, output, signal, computed } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AvailabilitySlotResponse, SlotAction } from '../../models/slot.model';
import { SlotCard } from '../slot-card/slot-card';
import { LoadState } from '../load-state/load-state';
@Component({
  selector: 'sp-slot-calendar',
  standalone: true,
  imports: [DatePipe, SlotCard, LoadState],
  templateUrl: './slot-calendar.html',
  styleUrl: './slot-calendar.css',
})
export class SlotCalendar {
  slots = input.required<AvailabilitySlotResponse[]>();
  staff = input(false);
  selectable = input(false);
  busy = input(false);
  selectedId = input<number | undefined>();
  choose = output<AvailabilitySlotResponse>();
  action = output<SlotAction>();
  date = signal('');
  dateChanged = output<string>();
  changeDate(value: string) {
    this.date.set(value);
    this.dateChanged.emit(value);
  }
  days = computed(() => {
    const days = new Map<string, AvailabilitySlotResponse[]>();
    for (const slot of [...this.slots()].sort((a, b) => a.startTime.localeCompare(b.startTime))) {
      const day = slot.startTime.slice(0, 10);
      if (!days.has(day)) days.set(day, []);
      days.get(day)!.push(slot);
    }
    return Array.from(days, ([date, items]) => ({ date, items }));
  });
  visible = computed(() => this.days().filter((day) => !this.date() || day.date === this.date()));
}
