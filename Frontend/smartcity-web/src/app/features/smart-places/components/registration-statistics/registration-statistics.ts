import { Component, computed, input } from '@angular/core';
import {
  RegistrationRow,
  RegistrationStatus,
  registrationStatuses,
} from '../../models/registration.model';
import { CommunityActivityResponse } from '../../models/activity.model';
import { ActivityCapacity } from '../activity-capacity/activity-capacity';
import { label } from '../../models/facility.model';
@Component({
  selector: 'sp-registration-statistics',
  standalone: true,
  imports: [ActivityCapacity],
  templateUrl: './registration-statistics.html',
  styleUrl: './registration-statistics.css',
})
export class RegistrationStatistics {
  activity = input.required<CommunityActivityResponse>();
  rows = input.required<RegistrationRow[]>();
  label = label;
  statuses = registrationStatuses;
  counts = computed(() => {
    const totals: Record<RegistrationStatus, number> = {
      PENDING: 0,
      CONFIRMED: 0,
      CANCELLED: 0,
      ATTENDED: 0,
      ABSENT: 0,
    };
    for (const r of this.rows()) totals[r.status]++;
    return totals;
  });
}
