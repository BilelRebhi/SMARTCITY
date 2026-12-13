import { Component, OnInit, inject, signal } from '@angular/core';

import { Technician, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AdminApiService } from '../../../services/admin-api.service';

/** Admin page (sidebar > Technicians): team cards with availability toggle and workload. */
@Component({
  selector: 'app-admin-technicians',
  imports: [],
  templateUrl: './admin-technicians.html',
  styleUrls: ['./admin-technicians.css', '../../../shared/urban-shared.css']
})
export class AdminTechnicians implements OnInit {
  private readonly service = inject(AdminApiService);

  readonly technicians = signal<Technician[]>([]);
  readonly workOrders = signal<WorkOrder[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getTechnicians().subscribe({
      next: list => { this.technicians.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.getAllWorkOrders().subscribe({ next: list => this.workOrders.set(list), error: () => { /* optional */ } });
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  openCount(technicianId: number): number {
    return this.workOrders().filter(w => w.technicianId === technicianId && w.status !== 'COMPLETED' && w.status !== 'CANCELLED').length;
  }

  toggleAvailability(tech: Technician): void {
    this.error.set(null);
    this.service.setTechnicianAvailability(tech.id, !tech.available).subscribe({
      next: () => this.load(),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }
}
