import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { DashboardStats, Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AgentApiService } from '../../../services/agent-api.service';

/** Agent home: waiting reports, already-validated incidents and global counters. */
@Component({
  selector: 'app-agent-dashboard',
  imports: [RouterLink, DatePipe],
  templateUrl: './agent-dashboard.html',
  styleUrls: ['./agent-dashboard.css', '../../../shared/urban-shared.css']
})
export class AgentDashboard implements OnInit {
  private readonly service = inject(AgentApiService);

  readonly stats = signal<DashboardStats | null>(null);
  readonly waiting = signal<Incident[]>([]);
  readonly reviewed = signal<Incident[]>([]);
  readonly deadlines = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  slaLabel(inc: Incident): string {
    if (!inc.deadlineAt) return '';
    const diffH = (+new Date(inc.deadlineAt) - Date.now()) / 3600000;
    if (diffH < 0) return `Overdue by ${Math.abs(Math.round(diffH / 24)) >= 1 ? Math.round(Math.abs(diffH) / 24) + 'd' : Math.round(Math.abs(diffH)) + 'h'}`;
    if (diffH < 10) return `Less than 10h left`;
    return `Fix before ${new Date(inc.deadlineAt).toLocaleDateString(undefined, { day: '2-digit', month: 'short' })}`;
  }

  slaClass(inc: Incident): string {
    if (!inc.deadlineAt) return 'ok';
    const diffH = (+new Date(inc.deadlineAt) - Date.now()) / 3600000;
    return diffH < 0 ? 'overdue' : diffH < 10 ? 'warn' : 'ok';
  }

  load(): void {
    this.loading.set(true);
    this.service.getStats().subscribe({
      next: s => this.stats.set(s),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
    this.service.getReviewQueue().subscribe({
      next: queue => {
        this.waiting.set(queue);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
    this.service.getAllIncidents().subscribe({
      next: all => {
        this.reviewed.set(
          all.filter(i => i.reviewedAt)
            .sort((a, b) => +new Date(b.reviewedAt!) - +new Date(a.reviewedAt!))
            .slice(0, 6));
        const active = ['ACCEPTED', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED'];
        this.deadlines.set(all
          .filter(i => i.deadlineAt && active.includes(i.status))
          .sort((a, b) => +new Date(a.deadlineAt!) - +new Date(b.deadlineAt!))
          .slice(0, 6));
      },
      error: () => { /* optional panels */ }
    });
  }
}
