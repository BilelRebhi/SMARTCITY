import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Incident, Technician } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Admin page (sidebar > Organize Intervention): accepted incidents -> work order + technician + schedule. */
@Component({
  selector: 'app-admin-organize',
  imports: [DatePipe, FormsModule, UiIcon],
  templateUrl: './admin-organize.html',
  styleUrls: ['./admin-organize.css', '../../../shared/urban-shared.css']
})
export class AdminOrganize implements OnInit {
  private readonly service = inject(UrbanIncidentService);

  readonly incidents = signal<Incident[]>([]);
  readonly technicians = signal<Technician[]>([]);
  readonly selected = signal<Incident | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly submitting = signal(false);

  title = '';
  description = '';
  plannedDate = '';
  startTime = '08:00';
  estimatedDuration = 120;
  technicianId: number | null = null;

  ngOnInit(): void {
    this.plannedDate = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getIncidents().subscribe({
      next: all => {
        this.incidents.set(all.filter(i => i.status === 'ACCEPTED'));
        this.loading.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.getTechnicians().subscribe({
      next: techs => this.technicians.set(techs),
      error: () => { /* technicians panel stays empty */ }
    });
  }

  select(inc: Incident): void {
    this.selected.set(inc);
    this.title = 'Repair: ' + inc.title;
    this.description = '';
    this.technicianId = null;
    this.success.set(null);
    this.error.set(null);
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  submit(): void {
    const inc = this.selected();
    if (!inc || !this.title.trim()) {
      this.error.set('Select an incident and give a title to the work order.');
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.service.createWorkOrder({
      incidentId: inc.id,
      title: this.title.trim(),
      description: this.description.trim(),
      plannedDate: this.plannedDate || null,
      startTime: this.startTime || null,
      estimatedDuration: this.estimatedDuration || null,
      technicianId: this.technicianId
    }).subscribe({
      next: wo => {
        this.success.set(this.technicianId
          ? `Work order “${wo.title}” created and assigned (status ASSIGNED). The technician can start the intervention.`
          : `Work order “${wo.title}” created — assign a technician from the Work Orders board.`);
        this.submitting.set(false);
        this.selected.set(null);
        this.load();
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.submitting.set(false); }
    });
  }
}
