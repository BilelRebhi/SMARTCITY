import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { DashboardStats, Incident, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AdminApiService } from '../../../services/admin-api.service';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Admin home: accepted incidents to organize, open work orders and team availability. */
@Component({
  selector: 'app-admin-dashboard',
  imports: [RouterLink, DatePipe, MiniMap],
  templateUrl: './admin-dashboard.html',
  styleUrls: ['./admin-dashboard.css', '../../../shared/urban-shared.css']
})
export class AdminDashboard implements OnInit {
  private readonly service = inject(AdminApiService);

  readonly stats = signal<DashboardStats | null>(null);
  readonly toOrganize = signal(0);
  readonly workOrders = signal<WorkOrder[]>([]);
  readonly allIncidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  /** Active incidents sorted by deadline ÔÇö overdue first, then <10h warnings. */
  delays(): Incident[] {
    const active = ['ACCEPTED', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED'];
    return this.allIncidents()
      .filter(i => i.deadlineAt && active.includes(i.status))
      .sort((a, b) => +new Date(a.deadlineAt!) - +new Date(b.deadlineAt!))
      .slice(0, 6);
  }

  recurring(): Incident[] {
    return this.allIncidents().filter(i => i.recurringFailure);
  }

  slaLabel(inc: Incident): string {
    if (!inc.deadlineAt) return '';
    const diffH = (+new Date(inc.deadlineAt) - Date.now()) / 3600000;
    if (diffH < 0) return 'Overdue';
    if (diffH < 10) return 'Less than 10h left';
    return 'Fix before ' + new Date(inc.deadlineAt).toLocaleDateString(undefined, { day: '2-digit', month: 'short' });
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
    this.service.getAcceptedQueue().subscribe({
      next: list => this.toOrganize.set(list.filter(i => i.status === 'ACCEPTED').length),
      error: () => { /* optional */ }
    });
    this.service.getAllWorkOrders().subscribe({
      next: list => { this.workOrders.set(list.slice(0, 6)); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
    this.service.getAllIncidents().subscribe({
      next: list => this.allIncidents.set(list),
      error: () => { /* optional panels */ }
    });
  }
}