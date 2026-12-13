import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';

import {
  DEMO_CITIZEN_NAME, Incident, ResolutionConfirmation, TimelineEvent
} from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Citizen page opened from My Reports: full status tracking + resolution verification. */
@Component({
  selector: 'app-citizen-track',
  imports: [RouterLink, DatePipe, FormsModule, UiIcon],
  templateUrl: './citizen-track.html',
  styleUrls: ['./citizen-track.css', '../../../shared/urban-shared.css']
})
export class CitizenTrack implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  private readonly route = inject(ActivatedRoute);

  readonly incident = signal<Incident | null>(null);
  readonly timeline = signal<TimelineEvent[]>([]);
  readonly confirmation = signal<ResolutionConfirmation | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly verifying = signal(false);

  feedback = '';

  readonly steps = ['Reported', 'Reviewed', 'Assigned', 'In progress', 'Resolved', 'Verified'];
  readonly actorColors: Record<string, string> = {
    CITIZEN: '#ff7a45',
    'MUNICIPALITY AGENT': '#0fb5ba',
    'MUNICIPALITY RESPONSIBLE': '#7c5cff',
    TECHNICIAN: '#ffb020',
    RESOLUTION: '#1fbf8f'
  };

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.load(id);
  }

  load(id: number): void {
    this.loading.set(true);
    this.service.getIncident(id).subscribe({
      next: inc => {
        this.incident.set(inc);
        this.loading.set(false);
        this.service.getTimeline(id).subscribe({ next: tl => this.timeline.set(tl), error: () => this.timeline.set([]) });
        this.service.getConfirmationByIncident(id).subscribe({
          next: c => this.confirmation.set(c),
          error: () => this.confirmation.set(null)
        });
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  stepIndex(inc: Incident): number {
    const map: Record<string, number> = {
      REPORTED: 0, UNDER_REVIEW: 1, ACCEPTED: 1, REJECTED: 1, ASSIGNED: 2,
      IN_PROGRESS: 3, RESOLVED: 4, VERIFIED: 5, CLOSED: 5, CANCELLED: 0
    };
    return map[inc.status] ?? 0;
  }

  verify(resolved: boolean): void {
    const inc = this.incident();
    if (!inc) return;
    this.verifying.set(true);
    this.error.set(null);
    this.service.createConfirmation({
      incidentId: inc.id,
      isResolved: resolved,
      feedback: this.feedback.trim() || (resolved ? 'Verified by the citizen.' : 'The problem is still there.'),
      confirmedBy: DEMO_CITIZEN_NAME
    }).subscribe({
      next: () => {
        this.success.set(resolved
          ? 'Thank you! Resolution verified — this incident is now VERIFIED.'
          : 'Marked as not fixed — the technician team will resume work on this incident.');
        this.verifying.set(false);
        this.load(inc.id);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.verifying.set(false); }
    });
  }
}
