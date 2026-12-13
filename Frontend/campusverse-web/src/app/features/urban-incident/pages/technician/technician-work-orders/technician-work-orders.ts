import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';

import { Technician, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Technician page (sidebar > My Work Orders): assignments of the selected technician. */
@Component({
  selector: 'app-technician-work-orders',
  imports: [DatePipe, UiIcon],
  templateUrl: './technician-work-orders.html',
  styleUrls: ['./technician-work-orders.css', '../../../shared/urban-shared.css']
})
export class TechnicianWorkOrders implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  private readonly router = inject(Router);

  readonly technicians = signal<Technician[]>([]);
  readonly mine = signal<WorkOrder[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.service.getTechnicians().subscribe({
      next: list => this.technicians.set(list),
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.loadMine();
  }

  get selectedTechnicianId(): number {
    return this.service.selectedTechnicianId();
  }

  pick(id: number): void {
    this.service.selectedTechnicianId.set(id);
    this.loadMine();
  }

  loadMine(): void {
    this.loading.set(true);
    this.service.getWorkOrdersByTechnician(this.service.selectedTechnicianId()).subscribe({
      next: list => { this.mine.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  openIntervention(workOrderId: number): void {
    this.router.navigate(['/urban-incident/technician/intervention', workOrderId]);
  }
}
