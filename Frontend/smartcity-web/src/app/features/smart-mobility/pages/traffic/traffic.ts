import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition, TrafficConditionRequest, RoadSegment } from '../../models/mobility.model';

@Component({
  selector: 'app-traffic',
  imports: [FormsModule, DatePipe],
  templateUrl: './traffic.html',
  styleUrls: ['./traffic.css', '../../shared/mobility-shared.css']
})
export class Traffic implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly LEVELS = ['LOW', 'MODERATE', 'HIGH', 'SEVERE'];
  readonly conditions = signal<TrafficCondition[]>([]);
  readonly roads = signal<RoadSegment[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterRoadId: number | null = null;
  showForm = false;
  editingId: number | null = null;
  form: TrafficConditionRequest = { congestionLevel: 'LOW', roadSegmentId: 0 };

  ngOnInit(): void {
    this.svc.getRoads().subscribe({ next: r => { this.roads.set(r); if (r.length) this.form.roadSegmentId = r[0].id; } });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.svc.getTraffic(this.filterRoadId ?? undefined).subscribe({
      next: d => { this.conditions.set(d); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  countLevel(l: string): number { return this.conditions().filter(c => c.congestionLevel === l).length; }

  levelColor(l: string): string {
    return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888';
  }
  levelIcon(l: string): string {
    return ({ LOW:'🟢', MODERATE:'🟡', HIGH:'🟠', SEVERE:'🔴' } as any)[l] ?? '⚫';
  }

  openCreate(): void {
    this.editingId = null;
    this.form = { congestionLevel: 'LOW', roadSegmentId: this.roads()[0]?.id ?? 0 };
    this.showForm = true;
  }

  openEdit(c: TrafficCondition): void {
    this.editingId = c.id;
    this.form = { congestionLevel: c.congestionLevel, roadSegmentId: c.roadSegmentId };
    this.showForm = true;
  }

  save(): void {
    const obs = this.editingId ? this.svc.updateTraffic(this.editingId, this.form) : this.svc.createTraffic(this.form);
    obs.subscribe({
      next: () => { this.showForm = false; this.flash('Saved.'); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete?')) return;
    this.svc.deleteTraffic(id).subscribe({ next: () => { this.flash('Deleted.'); this.load(); }, error: err => this.error.set(MobilityService.errorMessage(err)) });
  }

  private flash(msg: string): void { this.success.set(msg); setTimeout(() => this.success.set(null), 3000); }
}
