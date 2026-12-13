import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import {
  INCIDENT_CATEGORIES, Incident, PRIORITIES, Priority, SEVERITIES, Severity
} from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Agent page opened from the queue: check the report, accept/reject, set category & priority. */
@Component({
  selector: 'app-agent-review',
  imports: [RouterLink, DatePipe, FormsModule, UiIcon, MiniMap],
  templateUrl: './agent-review.html',
  styleUrls: ['./agent-review.css', '../../../shared/urban-shared.css']
})
export class AgentReview implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly incident = signal<Incident | null>(null);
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

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.service.getIncident(id).subscribe({
      next: inc => {
        this.incident.set(inc);
        this.category = inc.category || String(INCIDENT_CATEGORIES[0]);
        if (inc.priority) this.priority = inc.priority;
        this.loading.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  submit(): void {
    const inc = this.incident();
    if (!inc) return;
    if (this.decision === 'REJECT' && !this.rejectionReason.trim()) {
      this.error.set('A rejection reason is required when you reject a report.');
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
