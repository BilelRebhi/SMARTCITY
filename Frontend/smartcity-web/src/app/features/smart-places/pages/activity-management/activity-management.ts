import { Component, computed, inject, signal, DestroyRef } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../../../auth';
import { ActivityService, activityError } from '../../services/activity.service';
import { FacilityService } from '../../services/facility.service';
import {
  CommunityActivityResponse,
  ActivityChange,
  activityLabels,
  allowedTargets,
  emptyActivityFilter,
  filterActivities,
} from '../../models/activity.model';
import { ActivityFilters } from '../../components/activity-filters/activity-filters';
import { ActivityForm } from '../../components/activity-form/activity-form';
import { ActivityTable } from '../../components/activity-table/activity-table';
import { LoadState } from '../../components/load-state/load-state';
import { ReasonDialog } from '../../components/reason-dialog/reason-dialog';
@Component({
  selector: 'sp-activity-management',
  standalone: true,
  imports: [
    RouterLink,
    DatePipe,
    ActivityFilters,
    ActivityForm,
    ActivityTable,
    LoadState,
    ReasonDialog,
  ],
  templateUrl: './activity-management.html',
  styleUrl: './activity-management.css',
})
export class ActivityManagement {
  readonly auth = inject(AuthService);
  private api = inject(ActivityService);
  private facilities = inject(FacilityService);
  private destroy = inject(DestroyRef);
  labels = activityLabels;
  adding = signal(false);
  editing = signal<CommunityActivityResponse | null>(null);
  formOpen = computed(() => this.adding() || !!this.editing());

  closeForm() {
    this.editing.set(null);
    this.adding.set(false);
  }

  updated(activity: CommunityActivityResponse) {
    this.closeForm();
    this.notice.set('Changes saved for ' + activity.title + '.');
    this.data.reload();
  }

  stale(message: string) {
    this.closeForm();
    this.error.set(message + ' Changes were not saved. Reopen the refreshed activity to edit it.');
    this.data.reload();
  }
  selection = signal<ActivityChange | null>(null);
  saving = signal(false);
  notice = signal('');
  error = signal('');
  filters = signal(emptyActivityFilter);
  data = rxResource({
    params: () => (this.auth.staff() ? true : undefined),
    stream: () => forkJoin({ activities: this.api.list(), facilities: this.facilities.list() }),
  });
  hosts = computed(
    () => new Map((this.data.hasValue() ? this.data.value().facilities : []).map((f) => [f.id, f])),
  );
  visible = computed(() =>
    filterActivities(this.data.hasValue() ? this.data.value().activities : [], this.filters()),
  );
  resetMessages() {
    this.notice.set('');
    this.error.set('');
  }
  created(activity: CommunityActivityResponse) {
    this.adding.set(false);
    this.filters.set(emptyActivityFilter);
    this.data.update((data) => data && { ...data, activities: [activity, ...data.activities] });
    this.notice.set('Draft saved for “' + activity.title + '”.');
  }
  confirm() {
    const choice = this.selection();
    if (!choice || !this.auth.staff() || this.saving()) return;
    const { activity, target } = choice;
    if (
      !allowedTargets(activity, this.hosts().get(activity.facilityId), Date.now()).includes(target)
    ) {
      this.selection.set(null);
      this.error.set('This action is no longer available. Check the schedule and activity status.');
      this.data.reload();
      return;
    }
    this.saving.set(true);
    this.api
      .changeStatus(activity.id, target)
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: (updated) => {
          this.selection.set(null);
          this.notice.set(
            '“' +
              updated.title +
              '” ' +
              {
                PUBLISHED: 'published',
                ONGOING: 'started',
                COMPLETED: 'completed',
                CANCELLED: 'cancelled',
              }[target] +
              '.',
          );
          this.data.update(
            (data) =>
              data && {
                ...data,
                activities: data.activities.map((a) => (a.id === updated.id ? updated : a)),
              },
          );
        },
        error: (e) => {
          this.selection.set(null);
          this.error.set(activityError(e, target));
          if (e.status === 409 || e.status === 404) this.data.reload();
        },
      });
  }
}
