import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { CityPulseItem } from '../../../components/city-3d/city-3d';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { CitizenApiService } from '../../../services/citizen-api.service';
import { MiniMap } from '../../../components/mini-map/mini-map';
import { City3d } from '../../../components/city-3d/city-3d';

/** Citizen home: my counters, live map of my reports and quick actions. */
@Component({
  selector: 'app-citizen-dashboard',
  imports: [RouterLink, DatePipe, MiniMap, City3d],
  templateUrl: './citizen-dashboard.html',
  styleUrls: ['./citizen-dashboard.css', '../../../shared/urban-shared.css']
})
export class CitizenDashboard implements OnInit {
  private readonly service = inject(CitizenApiService);
  private readonly router = inject(Router);

  readonly incidents = signal<Incident[]>([]);
  readonly cityIncidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getMyIncidents().subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.getCityIncidents().subscribe({
      next: list => this.cityIncidents.set(list),
      error: () => { /* map falls back to my incidents */ }
    });
  }

  count(status: string): number {
    return this.incidents().filter(i => i.status === status).length;
  }

  /** City pulse counter: incidents fixed (closed/verified/resolved) in the last 7 days. */
  fixedThisWeek(): number {
    const weekAgo = Date.now() - 7 * 86400000;
    const source = this.cityIncidents().length ? this.cityIncidents() : this.incidents();
    return source.filter(i => ['CLOSED', 'VERIFIED', 'RESOLVED'].includes(i.status)
      && +new Date(i.updatedAt) >= weekAgo).length;
  }

  openTrack(id: number): void {
    this.router.navigate(['/urban-incident/citizen/track', id]);
  }

  /** Real incidents placed on the 3D diorama by GPS offset. */
  cityPulse3d(): CityPulseItem[] {
    const source = this.cityIncidents().length ? this.cityIncidents() : this.incidents();
    return source.map(i => ({
      id: i.id, code: 'INC-' + i.id, name: i.title, title: i.title,
      kind: 'INCIDENT', type: i.category, status: i.status,
      latitude: i.latitude, longitude: i.longitude
    }));
  }
}
