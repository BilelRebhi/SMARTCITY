import { Component, input, signal, inject, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ActivityService } from '../../services/activity.service';
import { ListState } from '../../services/list-state';
import { emptyActivityFilter, filterActivities, isUpcoming } from '../../models/activity.model';
import { ActivityCard } from '../activity-card/activity-card';
import { ActivityFilters } from '../activity-filters/activity-filters';
import { LoadState } from '../load-state/load-state';
import { activityClock } from '../../services/activity-clock';
@Component({
  selector: 'sp-upcoming-activities',
  standalone: true,
  imports: [RouterLink, ActivityCard, ActivityFilters, LoadState],
  templateUrl: './upcoming-activities.html',
  styleUrl: './upcoming-activities.css',
})
export class UpcomingActivities {
  catalogue = input(false);
  private api = inject(ActivityService);
  activities = new ListState(() => this.api.upcoming());
  private now = activityClock();
  filters = signal(emptyActivityFilter);
  upcoming = computed(() => this.activities.value().filter((a) => isUpcoming(a, this.now())));
  visible = computed(() => filterActivities(this.upcoming(), this.filters()));
}
