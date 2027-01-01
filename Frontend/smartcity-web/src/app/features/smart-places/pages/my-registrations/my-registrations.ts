import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { RegistrationService } from '../../services/registration.service';
import { activityClock } from '../../services/activity-clock';
import { emptyRegistrationFilter } from '../../models/registration.model';
import { label } from '../../models/facility.model';
import { CitizenRegistration, RegistrationFeedback } from '../../components/citizen-registration/citizen-registration';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { RegistrationFilters } from '../../components/registration-filters/registration-filters';
import { LoadState } from '../../components/load-state/load-state';

@Component({
  selector: 'sp-my-registrations',
  standalone: true,
  imports: [DatePipe, RouterLink, CitizenRegistration, StatusBadge, RegistrationFilters, LoadState],
  templateUrl: './my-registrations.html',
  styleUrl: './my-registrations.css',
})
export class MyRegistrations {
  private api = inject(RegistrationService);
  now = activityClock();
  start = Date.parse;
  label = label;
  filters = signal(emptyRegistrationFilter);
  ascending = signal(false);
  feedback = signal<RegistrationFeedback | null>(null);
  history = rxResource({ stream: () => this.api.mine() });
  remaining = rxResource({
    params: () => this.feedback() ?? undefined,
    stream: ({ params }) => this.api.remaining(params.activityId),
  });
  visible = computed(() => {
    if (!this.history.hasValue()) return [];
    const { query, status } = this.filters();
    const term = query.trim().toLowerCase();
    const order = this.ascending() ? 1 : -1;
    return this.history.value().filter(r =>
      (!status || status === r.status) &&
      [r.activityTitle, r.facilityName, '#' + r.id].some(value => value.toLowerCase().includes(term))
    ).sort((a, b) => order * (a.activityStartTime.localeCompare(b.activityStartTime) || a.id - b.id));
  });

  refresh(result: RegistrationFeedback | null = null) {
    this.feedback.set(result);
    this.history.reload();
  }
}
