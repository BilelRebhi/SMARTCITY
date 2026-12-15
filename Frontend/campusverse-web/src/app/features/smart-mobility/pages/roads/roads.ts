import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { RoadSegment, RoadSegmentRequest, RoadStatus, ROAD_STATUSES } from '../../models/mobility.model';

@Component({
  selector: 'app-roads',
  imports: [FormsModule],
  templateUrl: './roads.html',
  styleUrl: './roads.css'
})
export class Roads implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly statuses = ROAD_STATUSES;
  readonly roads = signal<RoadSegment[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterStatus: RoadStatus | '' = '';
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

  openCreate(): void {
    this.editingId = null;
    this.form = { name: '', status: 'OPEN' };
    this.showForm = true;
  }

  openEdit(road: RoadSegment): void {
    this.editingId = road.id;
    this.form = { name: road.name, status: road.status };
    this.showForm = true;
  }

  save(): void {
    const obs = this.editingId
      ? this.svc.updateRoad(this.editingId, this.form)
      : this.svc.createRoad(this.form);

    obs.subscribe({
      next: () => {
        this.showForm = false;
        this.success.set(this.editingId ? 'Road segment updated.' : 'Road segment created.');
        setTimeout(() => this.success.set(null), 3000);
        this.load();
      },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this road segment?')) return;
    this.svc.deleteRoad(id).subscribe({
      next: () => { this.success.set('Deleted.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  statusClass(status: RoadStatus): string {
    return { OPEN: 'badge-green', CLOSED: 'badge-red', UNDER_MAINTENANCE: 'badge-orange', RESTRICTED: 'badge-yellow' }[status] ?? '';
  }
}
