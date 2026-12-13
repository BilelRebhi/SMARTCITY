import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { DashboardStats, Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Agent home: waiting reports, already-validated incidents and global counters. */
@Component({
  selector: 'app-agent-dashboard',
  imports: [RouterLink, DatePipe, UiIcon],
  templateUrl: './agent-dashboard.html',
  styleUrls: ['./agent-dashboard.css', '../../../shared/urban-shared.css']
})
export class AgentDashboard implements OnInit {
  private readonly service = inject(UrbanIncidentService);

  readonly stats = signal<DashboardStats | null>(null);
  readonly waiting = signal<Incident[]>([]);
  readonly reviewed = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getStats().subscribe({
      next: s => this.stats.set(s),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
    this.service.getAgentQueue().subscribe({
      next: queue => {
        this.waiting.set(queue);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
    this.service.getIncidents().subscribe({
      next: all => this.reviewed.set(
        all.filter(i => i.reviewedAt)
          .sort((a, b) => +new Date(b.reviewedAt!) - +new Date(a.reviewedAt!))
          .slice(0, 6)),
      error: () => { /* optional panel */ }
    });
  }
}
