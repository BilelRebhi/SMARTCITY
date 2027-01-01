import { Component, input } from '@angular/core';
import { FacilityStatus, label } from '../../models/facility.model';
import { SlotStatus } from '../../models/slot.model';
import { ReservationStatus } from '../../models/reservation.model';
import { ActivityStatus } from '../../models/activity.model';
import { RegistrationStatus } from '../../models/registration.model';
@Component({
  selector: 'sp-status-badge',
  standalone: true,
  imports: [],
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.css',
})
export class StatusBadge {
  status = input.required<
    FacilityStatus | SlotStatus | ReservationStatus | ActivityStatus | RegistrationStatus
  >();
  label = label;
}
