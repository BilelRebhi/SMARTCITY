import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../../../../auth';
import { CommunityActivityResponse, isUpcoming } from '../../models/activity.model';
import { ActivityRegistrationResponse, canWithdraw } from '../../models/registration.model';
import { citizenRegistrationError, RegistrationService } from '../../services/registration.service';
import { ReasonDialog } from '../reason-dialog/reason-dialog';

export interface RegistrationFeedback {
  activityId: number;
  message: string;
  error: boolean;
}

@Component({
  selector: 'sp-citizen-registration',
  standalone: true,
  imports: [ReasonDialog],
  templateUrl: './citizen-registration.html',
})
export class CitizenRegistration {
  // Only the detail page supplies an activity, after verifying its host and available places.
  activity = input<CommunityActivityResponse>();
  row = input<ActivityRegistrationResponse>();
  now = input.required<number>();
  changed = output<RegistrationFeedback>();
  busy = signal(false);
  confirming = signal(false);
  private auth = inject(AuthService);
  private api = inject(RegistrationService);
  private destroy = inject(DestroyRef);

  canCancel(now: number) {
    const row = this.row();
    return !!row && row.citizenId === this.auth.subject && canWithdraw(row, now);
  }

  canJoin(now: number) {
    const a = this.activity();
    const row = this.row();
    return !!a && !!this.auth.subject && isUpcoming(a, now) && Date.parse(a.endTime) > now &&
      a.remainingPlaces > 0 && a.registeredParticipants < a.capacity &&
      (!row || (row.citizenId === this.auth.subject && row.activityId === a.id && row.status === 'CANCELLED'));
  }

  submit(cancel: boolean) {
    if (this.busy() || !this.auth.roles().includes('CITIZEN')) return;
    const row = this.row();
    const a = this.activity();
    const activityId = cancel ? row?.activityId : a?.id;
    if (!activityId || (cancel && !this.confirming())) return;
    if (cancel ? !this.canCancel(Date.now()) : !this.canJoin(Date.now())) {
      this.confirming.set(false);
      this.changed.emit({ activityId, error: true, message: 'This action is no longer available.' });
      return;
    }
    this.busy.set(true);
    const request = cancel ? this.api.cancel(row!.id) : this.api.register(activityId);
    request.pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: () => this.finish({
        activityId, error: false, message: cancel ? 'Registration cancelled.' : 'Registration confirmed.',
      }),
      error: e => this.finish({ activityId, error: true, message: citizenRegistrationError(e) }),
    });
  }

  private finish(result: RegistrationFeedback) {
    this.confirming.set(false);
    this.busy.set(false);
    this.changed.emit(result);
  }
}
