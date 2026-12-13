import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { DashboardStats, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AdminApiService } from '../../../services/admin-api.service';

/** Admin home: accepted incidents to organize, open work orders and team availability. */
@Component({
  selector: 'app-admin-dashboard',
  imports: [RouterLink, DatePipe],
  templateUrl: './admin-dashboard.html',
  styleUrls: ['./admin-dashboard.css', '../../../shared/urban-shared.css']
})
export class AdminDashboard implements OnInit {
  private readonly service = inject(AdminApiService);

  readonly stats = signal<DashboardStats | null>(null);
  readonly toOrganize = signal(0);
  readonly workOrders = signal<WorkOrder[]>([]);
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
    this.service.getAcceptedQueue().subscribe({
      next: list => this.toOrganize.set(list.filter(i => i.status === 'ACCEPTED').length),
      error: () => { /* optional */ }
    });
    this.service.getAllWorkOrders().subscribe({
      next: list => { this.workOrders.set(list.slice(0, 6)); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }
}
