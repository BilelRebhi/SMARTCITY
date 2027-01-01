import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';

import {
  DEMO_CITIZEN_NAME, Incident, ResolutionConfirmation, TimelineEvent
} from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { CitizenApiService } from '../../../services/citizen-api.service';

/** Citizen page opened from My Reports: full status tracking + resolution verification. */
@Component({
  selector: 'app-citizen-track',
  imports: [RouterLink, DatePipe, DecimalPipe, FormsModule],
  templateUrl: './citizen-track.html',
  styleUrls: ['./citizen-track.css', '../../../shared/urban-shared.css']
})
export class CitizenTrack implements OnInit {
  private readonly service = inject(CitizenApiService);
  private readonly route = inject(ActivatedRoute);

  readonly incident = signal<Incident | null>(null);
  readonly timeline = signal<TimelineEvent[]>([]);
  readonly confirmation = signal<ResolutionConfirmation | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly verifying = signal(false);

  feedback = '';

  readonly beforePhoto = signal<string | null>(null);
  readonly afterPhoto = signal<string | null>(null);
  readonly safetyMeasures = signal<any[]>([]);
  readonly comparePct = signal(50);
  readonly verifyFiles = signal<File[]>([]);
  readonly verifyPreviews = signal<string[]>([]);

  readonly steps = ['Reported', 'Accepted', 'Scheduled', 'On site', 'Fixed', 'Verified'];
  readonly actorColors: Record<string, string> = {
    CITIZEN: '#f26500',
    'MUNICIPALITY AGENT': '#0ea5e9',
    'MUNICIPALITY RESPONSIBLE': '#7c5cff',
    TECHNICIAN: '#f59e0b',
    RESOLUTION: '#10b981'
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
        this.service.getConfirmation(id).subscribe({
          next: c => this.confirmation.set(c),
          error: () => this.confirmation.set(null)
        });
        this.beforePhoto.set(inc.photoUrls?.[0] ?? null);
        this.service.getSafetyMeasures(id).subscribe({
          next: list => this.safetyMeasures.set(list),
          error: () => this.safetyMeasures.set([])
        });
        this.service.getWorkOrdersByIncident(id).subscribe({
          next: wos => {
            const wo = wos?.[0];
            if (!wo) return;
            this.service.getInterventionByWorkOrder(wo.id).subscribe({
              next: iv => this.afterPhoto.set(iv?.resultPhotoUrls?.[0] ?? null),
              error: () => this.afterPhoto.set(null)
            });
          },
          error: () => { /* photos optional */ }
        });
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  clampCompare(delta: number): void {
    this.comparePct.set(Math.max(2, Math.min(98, this.comparePct() + delta)));
  }

  stepIndex(inc: Incident): number {
    const map: Record<string, number> = {
      REPORTED: 0, UNDER_REVIEW: 1, ACCEPTED: 1, REJECTED: 1, ASSIGNED: 2, REOPENED: 2,
      IN_PROGRESS: 3, RESOLVED: 4, VERIFIED: 5, CLOSED: 5, CANCELLED: 0
    };
    return map[inc.status] ?? 0;
  }

  statusLabel(status: string): string {
    if (status === 'RESOLVED') return 'TO VERIFY';
    if (status === 'CLOSED') return 'CLOSED ✓ FIXED';
    return status.replace('_', ' ');
  }

  private baDragging = false;

  startBaDrag(event: PointerEvent): void {
    this.baDragging = true;
    this.moveBaDrag(event);
  }

  moveBaDrag(event: PointerEvent): void {
    if (!this.baDragging) return;
    const target = (event.currentTarget as HTMLElement) || (event.target as HTMLElement).closest('.ba-slider') as HTMLElement;
    const host = target || document.querySelector('.ba-slider') as HTMLElement;
    if (!host) return;
    const rect = host.getBoundingClientRect();
    const pct = ((event.clientX - rect.left) / rect.width) * 100;
    this.comparePct.set(Math.max(2, Math.min(98, Math.round(pct))));
  }

  stopBaDrag(): void {
    this.baDragging = false;
  }

  onVerifyFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? [...input.files] : [];
    this.verifyFiles.set(files);
    const previews: string[] = [];
    files.forEach(f => {
      const reader = new FileReader();
      reader.onload = () => { previews.push(String(reader.result)); this.verifyPreviews.set([...previews]); };
      reader.readAsDataURL(f);
    });
    if (!files.length) this.verifyPreviews.set([]);
  }

  verify(resolved: boolean): void {
    const inc = this.incident();
    if (!inc) return;
    this.verifying.set(true);
    this.error.set(null);
    const files = this.verifyFiles();
    const uploads = files.length
      ? forkJoin(files.map(f => this.service.uploadMedia(f)))
      : of([]);
    uploads.subscribe({
      next: uploaded => {
        this.service.confirmResolution({
          incidentId: inc.id,
          isResolved: resolved,
          feedback: this.feedback.trim() || (resolved ? 'Verified by the citizen.' : 'The problem is still there.'),
          confirmedBy: DEMO_CITIZEN_NAME,
          photoUrls: uploaded.map(u => u.url)
        }).subscribe({
          next: () => {
            this.success.set(resolved
              ? 'Thank you! You confirmed it is fixed — this incident is now CLOSED.'
              : 'Marked as still broken — the incident is REOPENED and the responsible will create a follow-up work order.');
            this.verifying.set(false);
            this.verifyFiles.set([]);
            this.verifyPreviews.set([]);
            this.load(inc.id);
          },
          error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.verifying.set(false); }
        });
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.verifying.set(false); }
    });
  }
}
