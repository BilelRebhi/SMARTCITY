import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Technician, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AdminApiService } from '../../../services/admin-api.service';

/** Admin page (sidebar > Work Orders): board with assign + schedule actions and live progress. */
@Component({
  selector: 'app-admin-work-orders',
  imports: [DatePipe, FormsModule],
  templateUrl: './admin-work-orders.html',
  styleUrls: ['./admin-work-orders.css', '../../../shared/urban-shared.css']
})
export class AdminWorkOrders implements OnInit {
  private readonly service = inject(AdminApiService);

  readonly workOrders = signal<WorkOrder[]>([]);
  readonly technicians = signal<Technician[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  readonly assignChoice: Record<number, number> = {};
  readonly scheduleDate: Record<number, string> = {};
  readonly delayReason: Record<number, string> = {};
  readonly delayDate: Record<number, string> = {};
  readonly delayReasons = ['Waiting for parts', 'Technician unavailable', 'Weather', 'Access blocked', 'Needs another team'];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getAllWorkOrders().subscribe({
      next: list => { this.workOrders.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.getTechnicians().subscribe({ next: t => this.technicians.set(t), error: () => { /* optional */ } });
  }

  techName(id: number | null): string {
    if (id === null) return 'Not assigned';
    return this.technicians().find(t => t.id === id)?.name ?? ('Technician #' + id);
  }

  assign(wo: WorkOrder): void {
    const techId = this.assignChoice[wo.id] ?? this.technicians()[0]?.id;
    if (!techId) { this.error.set('No technician available to assign.'); return; }
    this.error.set(null); this.success.set(null);
    this.service.assignTechnician(wo.id, techId).subscribe({
      next: () => { this.success.set(`ÔÇ£${wo.title}ÔÇØ assigned to ${this.techName(techId)}.`); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  /** Honest delay: reason + new date -> the citizen is notified automatically. */
  delay(wo: WorkOrder): void {
    const reason = this.delayReason[wo.id];
    const date = this.delayDate[wo.id];
    if (!reason || !date) { this.error.set('Pick a delay reason and a new date ÔÇö the citizen will receive both.'); return; }
    this.error.set(null); this.success.set(null);
    this.service.delayWorkOrder(wo.id, reason, date).subscribe({
      next: () => { this.success.set(`Citizen notified: delayed (${reason}) ÔÇö new planned date ${date}.`); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  schedule(wo: WorkOrder): void {
    const date = this.scheduleDate[wo.id];
    if (!date) { this.error.set('Pick a planned date first.'); return; }
    this.error.set(null); this.success.set(null);
    this.service.scheduleWorkOrder(wo.id, date).subscribe({
      next: () => { this.success.set(`Repair of ÔÇ£${wo.title}ÔÇØ scheduled for ${date}.`); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }
}