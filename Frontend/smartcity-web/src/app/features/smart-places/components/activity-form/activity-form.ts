import { Component, computed, input, output, inject, signal, DestroyRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { AuthService } from '../../../../auth';
import {
  CommunityActivityRequest,
  CommunityActivityResponse,
  validateActivity,
} from '../../models/activity.model';
import { PublicFacilityResponse } from '../../models/facility.model';
import { SlotService } from '../../services/slot.service';
import { ActivityService, activityError } from '../../services/activity.service';
import { ReasonDialog } from '../reason-dialog/reason-dialog';
import { LoadState } from '../load-state/load-state';
@Component({
  selector: 'sp-activity-form',
  standalone: true,
  imports: [FormsModule, LoadState, ReasonDialog],
  templateUrl: './activity-form.html',
  styleUrl: './activity-form.css',
})
export class ActivityForm {
  facilities = input.required<PublicFacilityResponse[]>();
  activities = input.required<CommunityActivityResponse[]>();
  editing = input<CommunityActivityResponse | null>(null);
  updated = output<CommunityActivityResponse>();
  stale = output<string>();
  confirming = signal(false);
  fixedSchedule = computed(() => {
    const a = this.editing();
    return a?.status === 'PUBLISHED' && a.registeredParticipants > 0;
  });
  organizerId = '';
  ngOnInit() {
    const a = this.editing();
    if (!a) return;
    this.facilityId.set(a.facilityId);
    this.title = a.title;
    this.description = a.description ?? '';
    this.imageUrl = a.imageUrl ?? '';
    this.organizerId = a.organizerId;
    this.capacity = a.capacity;
    this.startTime = a.startTime;
    this.endTime = a.endTime;
  }

  created = output<CommunityActivityResponse>();
  dismissed = output<void>();
  private auth = inject(AuthService);
  private api = inject(ActivityService);
  private slotApi = inject(SlotService);
  private destroy = inject(DestroyRef);
  active = computed(() => this.facilities().filter((f) => f.status === 'ACTIVE'));
  facilityId = signal<number | null>(null);
  host = computed(() => this.active().find((f) => f.id === this.facilityId()));
  slots = rxResource({
    params: () => this.host()?.id,
    stream: ({ params }) => this.slotApi.byFacility(params),
  });
  title = '';
  description = '';
  imageUrl = '';
  startTime = '';
  endTime = '';
  capacity = 1;
  error = signal('');
  saving = signal(false);
  save(confirmed = false) {
    if (!this.auth.staff() || this.saving()) return;
    if (!this.host()) {
      this.error.set('Select an active hosting facility.');
      return;
    }
    if (!this.slots.hasValue() || this.slots.isLoading()) return;
    const existing = this.editing();
    const body: CommunityActivityRequest = {
      title: this.title.trim(),
      description: this.description.trim() || null,
      imageUrl: this.imageUrl.trim() || null,
      facilityId: this.host()!.id,
      organizerId: existing ? this.organizerId.trim() : this.auth.subject ?? '',
      startTime: this.startTime,
      endTime: this.endTime,
      capacity: this.capacity,
    };
    const others = this.activities().filter(a => a.id !== existing?.id);
    this.error.set(validateActivity(body, this.host(), others, this.slots.value()));
    if (existing && !this.organizerId.trim()) this.error.set('Enter an organizer ID.');
    if (existing && body.capacity < existing.registeredParticipants) {
      this.error.set('Capacity cannot be lower than the active registration count.');
    }
    if (this.error()) {
      this.confirming.set(false);
      return;
    }
    if (existing && !confirmed) {
      this.confirming.set(true);
      return;
    }
    this.saving.set(true);
    const request = existing ? this.api.update(existing.id, body) : this.api.create(body);
    request
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: (a) => existing ? this.updated.emit(a) : this.created.emit(a),
        error: (e) => {
          this.confirming.set(false);
          if (existing && (e.status === 409 || e.status === 404)) {
            this.stale.emit(activityError(e));
            return;
          }
          this.error.set(activityError(e));
          if (e.status === 409) this.slots.reload();
        },
      });
  }
}
