import {
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, throwError, finalize } from 'rxjs';
import { AuthService } from '../../../../auth';
import {
  RegistrationSelection,
  emptyRegistrationFilter,
  registrationActions,
  registrationLabels,
} from '../../models/registration.model';
import { ActivityService } from '../../services/activity.service';
import { RegistrationService, registrationError } from '../../services/registration.service';
import { RegistrationStatistics } from '../../components/registration-statistics/registration-statistics';
import { RegistrationFilters } from '../../components/registration-filters/registration-filters';
import { RegistrationTable } from '../../components/registration-table/registration-table';
import { LoadState } from '../../components/load-state/load-state';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { ReasonDialog } from '../../components/reason-dialog/reason-dialog';
@Component({
  selector: 'sp-activity-participants',
  standalone: true,
  imports: [
    RouterLink,
    DatePipe,
    RegistrationStatistics,
    RegistrationFilters,
    RegistrationTable,
    LoadState,
    StatusBadge,
    ReasonDialog,
  ],
  templateUrl: './activity-participants.html',
  styleUrl: './activity-participants.css',
})
export class ActivityParticipants {
  readonly activityId = input.required<string>();
  readonly auth = inject(AuthService);
  private readonly activities = inject(ActivityService);
  private readonly registrations = inject(RegistrationService);
  private readonly destroy = inject(DestroyRef);
  readonly labels = registrationLabels;
  readonly saving = signal(false);
  private readonly key = computed(() => (this.auth.staff() ? this.activityId() : undefined));
  readonly filters = linkedSignal({ source: this.key, computation: () => emptyRegistrationFilter });
  readonly selection = linkedSignal({
    source: this.key,
    computation: (): RegistrationSelection | null => null,
  });
  readonly notice = linkedSignal({ source: this.key, computation: () => '' });
  readonly error = linkedSignal({ source: this.key, computation: () => '' });
  readonly data = rxResource({
    params: this.key,
    stream: ({ params }) => {
      if (!/^[1-9]\d*$/.test(params) || !Number.isSafeInteger(+params))
        return throwError(() => new HttpErrorResponse({ status: 404 }));
      return forkJoin({
        activity: this.activities.get(+params),
        rows: this.registrations.byActivity(+params),
      });
    },
  });
  readonly visible = computed(() => {
    if (!this.data.hasValue()) return [];
    const { query, status } = this.filters();
    const term = query.trim().replace(/^#/, '');
    return this.data
      .value()
      .rows.filter((r) => (!status || r.status === status) && String(r.id).includes(term));
  });
  missing() {
    const e = this.data.error();
    return e instanceof HttpErrorResponse && e.status === 404;
  }
  resetMessages() {
    this.notice.set('');
    this.error.set('');
  }
  confirm() {
    const choice = this.selection();
    if (!choice || !this.auth.staff() || this.saving() || !this.data.hasValue()) return;
    const { row, action } = choice;
    const { activity, rows } = this.data.value();
    const current = rows.find((r) => r.id === row.id);
    if (!current || !registrationActions(current, activity, Date.now()).includes(action)) {
      this.selection.set(null);
      this.error.set(
        'This action is no longer available. Check the activity start time and registration status.',
      );
      this.data.reload();
      return;
    }
    this.saving.set(true);
    const request =
      action === 'cancel'
        ? this.registrations.cancel(row.id)
        : this.registrations.markAttendance(row.id, action === 'attended');
    request
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: () => {
          if (this.key() !== String(activity.id)) return;
          this.selection.set(null);
          this.notice.set(
            'Registration #' +
              row.id +
              (action === 'cancel' ? ' cancelled.' : ' marked ' + action + '.'),
          );
          this.data.reload();
        },
        error: (e: HttpErrorResponse) => {
          if (this.key() !== String(activity.id)) return;
          this.selection.set(null);
          this.error.set(registrationError(e, action));
          if (e.status === 409 || e.status === 404) this.data.reload();
        },
      });
  }
}
