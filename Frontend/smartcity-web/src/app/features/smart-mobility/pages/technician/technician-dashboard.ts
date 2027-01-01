import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition, TrafficConditionRequest, RoadSegment } from '../../models/mobility.model';

@Component({
  selector: 'app-technician-dashboard',
  imports: [FormsModule],
  templateUrl: './technician-dashboard.html',
  styleUrls: ['./technician-dashboard.css', '../../shared/mobility-shared.css']
})
export class TechnicianDashboard implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly traffic = signal<TrafficCondition[]>([]);
  readonly roads   = signal<RoadSegment[]>([]);
  readonly loading = signal(true);
  readonly error   = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  readonly LEVELS = ['LOW', 'MODERATE', 'HIGH', 'SEVERE'];
  showForm = false;
  editingId: number | null = null;
  form: TrafficConditionRequest = { congestionLevel: 'LOW', roadSegmentId: 0 };

  ngOnInit(): void {
    this.svc.getTraffic().subscribe({ next: d => { this.traffic.set(d); this.loading.set(false); }, error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); } });
    this.svc.getRoads().subscribe({ next: d => { this.roads.set(d); if (d.length) this.form.roadSegmentId = d[0].id; } });
  }

  openCreate(): void { this.editingId = null; this.form = { congestionLevel: 'LOW', roadSegmentId: this.roads()[0]?.id ?? 0 }; this.showForm = true; }
  openEdit(c: TrafficCondition): void { this.editingId = c.id; this.form = { congestionLevel: c.congestionLevel, roadSegmentId: c.roadSegmentId }; this.showForm = true; }

  save(): void {
    const obs = this.editingId ? this.svc.updateTraffic(this.editingId, this.form) : this.svc.createTraffic(this.form);
    obs.subscribe({
      next: () => { this.showForm = false; this.flash('Condition updated.'); this.svc.getTraffic().subscribe({ next: d => this.traffic.set(d) }); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete?')) return;
    this.svc.deleteTraffic(id).subscribe({ next: () => { this.flash('Deleted.'); this.svc.getTraffic().subscribe({ next: d => this.traffic.set(d) }); }, error: err => this.error.set(MobilityService.errorMessage(err)) });
  }

  count(level: string): number { return this.traffic().filter(t => t.congestionLevel === level).length; }
  levelColor(l: string): string { return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888'; }
  private flash(msg: string): void { this.success.set(msg); setTimeout(() => this.success.set(null), 3000); }
}
