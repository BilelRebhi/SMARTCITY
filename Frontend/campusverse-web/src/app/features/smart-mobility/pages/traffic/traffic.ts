import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition, TrafficConditionRequest, RoadSegment } from '../../models/mobility.model';

@Component({
  selector: 'app-traffic',
  imports: [FormsModule, DatePipe],
  templateUrl: './traffic.html',
  styleUrl: './traffic.css'
})
export class Traffic implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly conditions = signal<TrafficCondition[]>([]);
  readonly roads = signal<RoadSegment[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterRoadId: number | null = null;
  showForm = false;
  editingId: number | null = null;

  readonly LEVELS = ['LOW', 'MODERATE', 'HIGH', 'SEVERE'];
  form: TrafficConditionRequest = { congestionLevel: 'LOW', roadSegmentId: 0 };

  ngOnInit(): void {
    this.svc.getRoads().subscribe({ next: r => this.roads.set(r) });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.svc.getTraffic(this.filterRoadId ?? undefined).subscribe({
      next: data => { this.conditions.set(data); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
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
    const obs = this.editingId
      ? this.svc.updateTraffic(this.editingId, this.form)
      : this.svc.createTraffic(this.form);
    obs.subscribe({
      next: () => {
        this.showForm = false;
        this.success.set('Saved.');
        setTimeout(() => this.success.set(null), 3000);
        this.load();
      },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this traffic condition?')) return;
    this.svc.deleteTraffic(id).subscribe({
      next: () => { this.success.set('Deleted.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  levelClass(level: string): string {
    return { LOW: 'badge-green', MODERATE: 'badge-yellow', HIGH: 'badge-orange', SEVERE: 'badge-red' }[level] ?? 'badge-grey';
  }
}
