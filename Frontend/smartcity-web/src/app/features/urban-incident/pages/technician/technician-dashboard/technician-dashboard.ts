import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { DutyStatus, Technician, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { TechnicianApiService } from '../../../services/technician-api.service';

/** Technician home: pick who you are, see your workload and jump to an intervention. */
@Component({
  selector: 'app-technician-dashboard',
  imports: [RouterLink],
  templateUrl: './technician-dashboard.html',
  styleUrls: ['./technician-dashboard.css', '../../../shared/urban-shared.css']
})
export class TechnicianDashboard implements OnInit {
  private readonly service = inject(TechnicianApiService);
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
    return this.service.activeTechnicianId();
  }

  pick(id: number): void {
    this.service.activeTechnicianId.set(id);
    this.loadMine();
  }

  loadMine(): void {
    this.service.getMyWorkOrders(this.service.activeTechnicianId()).subscribe({
      next: list => { this.mine.set(list); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  openIntervention(workOrderId: number): void {
    this.router.navigate(['/urban-incident/technician/intervention', workOrderId]);
  }

  /** Today's route: my visits planned for today, in start-time order. */
  todayRoute(): WorkOrder[] {
    const today = new Date().toISOString().slice(0, 10);
    return this.mine()
      .filter(w => w.plannedDate === today)
      .sort((a, b) => String(a.startTime || '').localeCompare(String(b.startTime || '')));
  }

  selectedTechnician(): Technician | undefined {
    return this.technicians().find(t => t.id === this.selectedTechnicianId);
  }

  readonly dutyOptions: DutyStatus[] = ['FREE', 'BUSY', 'ON_SITE', 'OFF_DUTY'];

  setDuty(status: DutyStatus): void {
    this.service.setDutyStatus(this.selectedTechnicianId, status).subscribe({
      next: updated => this.technicians.update(list => list.map(t => t.id === updated.id ? updated : t)),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }
}
