import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { RoadSegment, RoadSegmentRequest, RoadStatus, ROAD_STATUSES } from '../../models/mobility.model';

@Component({
  selector: 'app-roads',
  imports: [FormsModule],
  templateUrl: './roads.html',
  styleUrls: ['./roads.css', '../../shared/mobility-shared.css']
})
export class Roads implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly statuses = ROAD_STATUSES;
  readonly roads = signal<RoadSegment[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterStatus: RoadStatus | '' = '';
  // cast needed because the template iterates strings
  setFilter(s: string): void { this.filterStatus = s as RoadStatus | ''; this.load(); }
  showForm = false;
  editingId: number | null = null;
  form: RoadSegmentRequest = { name: '', status: 'OPEN' };

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.svc.getRoads(this.filterStatus || undefined).subscribe({
      next: data => { this.roads.set(data); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  count(status: RoadStatus): number { return this.roads().filter(r => r.status === status).length; }

  openCreate(): void { this.editingId = null; this.form = { name: '', status: 'OPEN' }; this.showForm = true; }

  openEdit(road: RoadSegment): void { this.editingId = road.id; this.form = { name: road.name, status: road.status }; this.showForm = true; }

  save(): void {
    const obs = this.editingId ? this.svc.updateRoad(this.editingId, this.form) : this.svc.createRoad(this.form);
    obs.subscribe({
      next: () => { this.showForm = false; this.flash(this.editingId ? 'Updated.' : 'Created.'); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this road segment?')) return;
    this.svc.deleteRoad(id).subscribe({
      next: () => { this.flash('Deleted.'); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  private flash(msg: string): void { this.success.set(msg); setTimeout(() => this.success.set(null), 3000); }
}
