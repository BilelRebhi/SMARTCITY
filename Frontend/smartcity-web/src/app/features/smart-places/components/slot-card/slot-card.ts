import { Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AvailabilitySlotResponse, SlotAction } from '../../models/slot.model';
import { StatusBadge } from '../status-badge/status-badge';
@Component({
  selector: 'sp-slot-card',
  standalone: true,
  imports: [DatePipe, StatusBadge],
  templateUrl: './slot-card.html',
  styleUrl: './slot-card.css',
})
export class SlotCard {
  slot = input.required<AvailabilitySlotResponse>();
  staff = input(false);
  action = output<SlotAction>();
}
