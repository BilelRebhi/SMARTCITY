import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { MobilityRoute, MobilityRouteRequest, RoadSegment, AccessiblePlace } from '../../models/mobility.model';

@Component({
  selector: 'app-routes',
  imports: [FormsModule],
  templateUrl: './routes.html',
  styleUrl: './routes.css'
})
export class MobilityRoutes implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly routes = signal<MobilityRoute[]>([]);
  readonly roads = signal<RoadSegment[]>([]);
  readonly places = signal<AccessiblePlace[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterOrigin = '';
  filterDestination = '';
  showForm = false;
  editingId: number | null = null;

  form: MobilityRouteRequest = { origin: '', destination: '', distanceKm: 0, roadSegmentIds: [], destinationPlaceId: null };

  ngOnInit(): void {
    this.svc.getRoads().subscribe({ next: r => this.roads.set(r) });
    this.svc.getPlaces().subscribe({ next: p => this.places.set(p) });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.svc.getRoutes(this.filterOrigin || undefined, this.filterDestination || undefined).subscribe({
      next: data => { this.routes.set(data); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  openCreate(): void {
    this.editingId = null;
    this.form = { origin: '', destination: '', distanceKm: 0, roadSegmentIds: [], destinationPlaceId: null };
    this.showForm = true;
  }

  openEdit(r: MobilityRoute): void {
    this.editingId = r.id;
    this.form = {
      origin: r.origin, destination: r.destination,
      distanceKm: r.distanceKm,
      roadSegmentIds: r.roadSegments.map(s => s.id),
      destinationPlaceId: r.destinationPlaceId
    };
    this.showForm = true;
  }

  toggleSegment(id: number): void {
    const ids = this.form.roadSegmentIds;
    const idx = ids.indexOf(id);
    idx === -1 ? ids.push(id) : ids.splice(idx, 1);
  }

  isSelected(id: number): boolean { return this.form.roadSegmentIds.includes(id); }

  save(): void {
    const obs = this.editingId
      ? this.svc.updateRoute(this.editingId, this.form)
      : this.svc.createRoute(this.form);
    obs.subscribe({
      next: () => { this.showForm = false; this.success.set('Route saved.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this route?')) return;
    this.svc.deleteRoute(id).subscribe({
      next: () => { this.success.set('Deleted.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }
}
