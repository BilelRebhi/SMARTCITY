import { Component, computed, input, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, forkJoin, switchMap, map, of } from 'rxjs';
import { AuthService } from '../../../../auth';
import { RegistrationService } from '../../services/registration.service';
import { CitizenRegistration, RegistrationFeedback } from '../../components/citizen-registration/citizen-registration';
import { ActivityService } from '../../services/activity.service';
import { FacilityService } from '../../services/facility.service';
import { activityClock } from '../../services/activity-clock';
import { isUpcoming, duration } from '../../models/activity.model';
import { FacilityImage } from '../../components/facility-image/facility-image';
import { ActivityCapacity } from '../../components/activity-capacity/activity-capacity';
import { LoadState } from '../../components/load-state/load-state';
import { StatusBadge } from '../../components/status-badge/status-badge';
@Component({
  selector: 'sp-activity-detail',
  standalone: true,
  imports: [RouterLink, DatePipe, FacilityImage, ActivityCapacity, LoadState, StatusBadge, CitizenRegistration],
  templateUrl: './activity-detail.html',
  styleUrl: './activity-detail.css',
})
export class ActivityDetail {
  id = input.required<string>();
  private api = inject(ActivityService);
  private facilities = inject(FacilityService);
  private auth = inject(AuthService);
  private registrations = inject(RegistrationService);
  citizen = computed(() => this.auth.roles().includes('CITIZEN'));
  now = activityClock();
  feedback = signal<RegistrationFeedback | null>(null);
  refresh(result: RegistrationFeedback) {
    if (result.activityId !== +this.id()) return;
    this.feedback.set(result);
    this.detail.reload();
  }
  duration = duration;
  detail = rxResource({
    params: () => ({ id: this.id(), citizen: this.citizen() }),
    stream: ({ params: { id: params, citizen } }) => {
      if (!/^[1-9]\d*$/.test(params) || !Number.isSafeInteger(+params)) return of(null);
      return this.api
        .get(+params)
        .pipe(
          switchMap((activity) =>
            isUpcoming(activity, Date.now())
              ? this.facilities
                  .get(activity.facilityId)
                  .pipe(
                    switchMap(facility => {
                      if (facility.status !== 'ACTIVE') return of(null);
                      if (!citizen) return of({ activity, facility, registration: undefined, unavailable: false });
                      return forkJoin({
                        rows: this.registrations.mine(),
                        remaining: this.registrations.remaining(activity.id),
                      }).pipe(
                        map(({ rows, remaining }) => ({
                          facility,
                          activity: {
                            ...activity,
                            remainingPlaces: remaining,
                            registeredParticipants: activity.capacity - remaining,
                          },
                          registration: rows.find(r => r.activityId === activity.id),
                          unavailable: false,
                        })),
                        // Keep the activity readable, but never assume a failed history lookup means no booking.
                        catchError(() => of({ activity, facility, registration: undefined, unavailable: true })),
                      );
                    }),
                  )
              : of(null),
          ),
        );
    },
  });
  visible = computed(() => {
    const data = this.detail.hasValue() ? this.detail.value() : null;
    return data && isUpcoming(data.activity, this.now()) ? data : null;
  });
  missing() {
    const error = this.detail.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  }
}
