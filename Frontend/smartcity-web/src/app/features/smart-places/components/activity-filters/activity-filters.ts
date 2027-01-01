import { Component, input, model, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  CommunityActivityResponse,
  ActivityFilter,
  activityStatuses,
  emptyActivityFilter,
} from '../../models/activity.model';
import { label } from '../../models/facility.model';
@Component({
  selector: 'sp-activity-filters',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './activity-filters.html',
  styleUrl: './activity-filters.css',
})
export class ActivityFilters {
  activities = input.required<CommunityActivityResponse[]>();
  staff = input(false);
  filters = model<ActivityFilter>(emptyActivityFilter);
  reset = emptyActivityFilter;
  label = label;
  statuses = activityStatuses;
  facilities = computed(() =>
    Array.from(new Map(this.activities().map((a) => [a.facilityId, a.facilityName]))).sort((a, b) =>
      a[1].localeCompare(b[1]),
    ),
  );
  change(patch: Partial<ActivityFilter>) {
    this.filters.update((f) => ({ ...f, ...patch }));
  }
}
