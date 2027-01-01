import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Incident, SafetyMeasure, Technician, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AdminApiService } from '../../../services/admin-api.service';

/** Admin page (sidebar > Organize Intervention): accepted incidents -> work order + technician + schedule. */
@Component({
  selector: 'app-admin-organize',
  imports: [DatePipe, FormsModule],
  templateUrl: './admin-organize.html',
  styleUrls: ['./admin-organize.css', '../../../shared/urban-shared.css']
})
export class AdminOrganize implements OnInit {
  private readonly service = inject(AdminApiService);

  readonly incidents = signal<Incident[]>([]);
  readonly technicians = signal<Technician[]>([]);
  readonly workOrders = signal<WorkOrder[]>([]);
  readonly linkedIds = signal<number[]>([]);
  readonly selected = signal<Incident | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly submitting = signal(false);

  readonly safetyMeasures = signal<SafetyMeasure[]>([]);
  safetyType = 'WARNING_SIGNS';
  safetyDesc = '';
  safetyResponsible = '';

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
    this.service.getAllIncidents().subscribe({
      next: all => {
        this.incidents.set(all.filter(i => i.status === 'ACCEPTED' || i.status === 'REOPENED'));
        this.loading.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.getTechnicians().subscribe({
      next: techs => this.technicians.set(techs),
      error: () => { /* technicians panel stays empty */ }
    });
    this.service.getAllWorkOrders().subscribe({
      next: list => this.workOrders.set(list),
      error: () => { /* optional */ }
    });
  }

  select(inc: Incident): void {
    this.selected.set(inc);
    this.title = 'Repair: ' + inc.title;
    this.description = '';
    this.technicianId = null;
    this.linkedIds.set([]);
    this.success.set(null);
    this.error.set(null);
    this.safetyMeasures.set([]);
    this.service.listSafetyMeasures(inc.id).subscribe({
      next: list => this.safetyMeasures.set(list),
      error: () => this.safetyMeasures.set([])
    });
  }

  addSafetyMeasure(): void {
    const inc = this.selected();
    if (!inc) return;
    this.error.set(null);
    this.service.createSafetyMeasure(inc.id, {
      measureType: this.safetyType,
      description: this.safetyDesc.trim(),
      responsible: this.safetyResponsible.trim()
    }).subscribe({
      next: () => { this.safetyDesc = ''; this.select(inc); this.success.set('Temporary safety measure requested — the citizen was notified.'); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  setSafetyStatus(measure: SafetyMeasure, status: string): void {
    const inc = this.selected();
    if (!inc) return;
    this.service.updateSafetyMeasureStatus(inc.id, measure.id, status).subscribe({
      next: () => this.select(inc),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  openCount(technicianId: number): number {
    return this.workOrders().filter(w => w.technicianId === technicianId && w.status !== 'COMPLETED' && w.status !== 'CANCELLED').length;
  }

  /** Best technician first: specialty match with the incident category, then duty (Free first), then fewest open orders. */
  sortedTechnicians(): Technician[] {
    const cat = this.selected()?.category ?? '';
    const specialtyHint: Record<string, string> = {
      STREET_LIGHT: 'light', ROAD_DAMAGE: 'road', WATER_LEAK: 'water', WASTE_MANAGEMENT: 'waste',
      PARK_MAINTENANCE: 'park', PUBLIC_SAFETY: 'safety', TRAFFIC: 'road', VANDALISM: 'safety'
    };
    const hint = specialtyHint[cat] ?? '';
    const dutyRank = (t: Technician) => t.dutyStatus === 'FREE' ? 0 : t.dutyStatus === 'BUSY' ? 1 : t.dutyStatus === 'ON_SITE' ? 2 : 3;
    return [...this.technicians()].sort((a, b) => {
      const matchA = hint && (a.specialty || '').toLowerCase().includes(hint) ? 0 : 1;
      const matchB = hint && (b.specialty || '').toLowerCase().includes(hint) ? 0 : 1;
      return matchA - matchB || dutyRank(a) - dutyRank(b) || this.openCount(a.id) - this.openCount(b.id);
    });
  }

  bestTechnicianId(): number | null {
    const first = this.sortedTechnicians().find(t => t.dutyStatus !== 'OFF_DUTY');
    return first ? first.id : null;
  }

  todayBookings(technicianId: number): string[] {
    const today = new Date().toISOString().slice(0, 10);
    return this.workOrders()
      .filter(w => w.technicianId === technicianId && w.plannedDate === today && w.status !== 'CANCELLED')
      .sort((a, b) => String(a.startTime || '').localeCompare(String(b.startTime || '')))
      .map(w => `${w.startTime || '?'} ${w.title}`);
  }

  private distanceMeters(a: Incident, b: Incident): number {
    const R = 6371000;
    const dLat = (b.latitude - a.latitude) * Math.PI / 180;
    const dLng = (b.longitude - a.longitude) * Math.PI / 180;
    const h = Math.sin(dLat / 2) ** 2 + Math.cos(a.latitude * Math.PI / 180) * Math.cos(b.latitude * Math.PI / 180) * Math.sin(dLng / 2) ** 2;
    return 2 * R * Math.asin(Math.sqrt(h));
  }

  /** Nearby accepted incidents (same category, <= 200 m) that can share this visit. */
  groupCandidates(): { incident: Incident; distance: number }[] {
    const sel = this.selected();
    if (!sel) return [];
    return this.incidents()
      .filter(i => i.id !== sel.id && i.category === sel.category)
      .map(i => ({ incident: i, distance: Math.round(this.distanceMeters(sel, i)) }))
      .filter(c => c.distance <= 200)
      .sort((a, b) => a.distance - b.distance);
  }

  toggleLinked(id: number): void {
    this.linkedIds.update(list => list.includes(id) ? list.filter(x => x !== id) : [...list, id]);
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
      technicianId: this.technicianId,
      additionalIncidentIds: this.linkedIds()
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
