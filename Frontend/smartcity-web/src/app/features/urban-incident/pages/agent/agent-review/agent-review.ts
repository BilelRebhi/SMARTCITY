import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import {
  INCIDENT_CATEGORIES, Incident, PRIORITIES, Priority, SEVERITIES, Severity, TriageResponse,
  SimilarCase, IncidentEvidence
} from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AgentApiService } from '../../../services/agent-api.service';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Agent page opened from the queue: check the report, accept/reject, set category & priority. */
@Component({
  selector: 'app-agent-review',
  imports: [RouterLink, DatePipe, FormsModule, MiniMap],
  templateUrl: './agent-review.html',
  styleUrls: ['./agent-review.css', '../../../shared/urban-shared.css']
})
export class AgentReview implements OnInit {
  private readonly service = inject(AgentApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly incident = signal<Incident | null>(null);
  readonly triage = signal<TriageResponse | null>(null);
  readonly similarCases = signal<SimilarCase[]>([]);
  readonly evidence = signal<IncidentEvidence[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly submitting = signal(false);

  readonly categories = INCIDENT_CATEGORIES;
  readonly priorities = PRIORITIES;
  readonly severities = SEVERITIES;

  decision: 'ACCEPT' | 'REJECT' = 'ACCEPT';
  category = '';
  priority: Priority = 'HIGH';
  severity: Severity = 'MODERATE';
  rejectionReason = '';
  reviewedBy = 'Nadia Agent';
  readonly reasonError = signal<string | null>(null);

  get reasonMissing(): boolean {
    return this.decision === 'REJECT' && !this.rejectionReason.trim();
  }

  onReasonInput(): void {
    if (this.rejectionReason.trim()) this.reasonError.set(null);
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.service.getIncident(id).subscribe({
      next: inc => {
        this.incident.set(inc);
        this.category = inc.category || String(INCIDENT_CATEGORIES[0]);
        if (inc.priority) this.priority = inc.priority;
        this.loading.set(false);
        if (inc) {
          this.service.triageIncident(id).subscribe({
            next: t => this.triage.set(t),
            error: () => this.triage.set(null)
          });
          this.service.getSimilarCases(id).subscribe({
            next: list => this.similarCases.set(list),
            error: () => this.similarCases.set([])
          });
          this.service.getEvidence(id).subscribe({
            next: list => this.evidence.set(list),
            error: () => this.evidence.set([])
          });
        }
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  applyTriage(): void {
    const t = this.triage();
    if (!t) return;
    this.category = t.suggestedCategory;
    this.severity = t.suggestedSeverity as Severity;
  }

  confidenceClass(tr: TriageResponse): string {
    return (tr.confidenceLabel || '').toLowerCase() || (tr.confidencePercent >= 75 ? 'high' : tr.confidencePercent >= 55 ? 'medium' : 'low');
  }

  humanCategory(cat: string): string {
    return cat.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase());
  }

  submit(): void {
    const inc = this.incident();
    if (!inc) return;
    if (this.reasonMissing) {
      this.reasonError.set('Please explain why you are rejecting this report — the citizen will read this reason.');
      document.getElementById('reason')?.focus();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.service.reviewIncident(inc.id, {
      decision: this.decision,
      category: this.category,
      priority: this.priority,
      severity: this.severity,
      rejectionReason: this.decision === 'REJECT' ? this.rejectionReason.trim() : null,
      reviewedBy: this.reviewedBy.trim() || 'Municipality Agent'
    }).subscribe({
      next: () => this.router.navigate(['/urban-incident/agent/queue']),
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.submitting.set(false); }
    });
  }
}
