import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { Incident } from '../../models/urban-incident.model';
import { CitizenApiService } from '../../services/citizen-api.service';
import { MiniMap } from '../../components/mini-map/mini-map';

/** Public City Pulse map: every incident, coloured by status ÔÇö no reporter names, ever. */
@Component({
  selector: 'app-city-map',
  imports: [RouterLink, DatePipe, MiniMap],
  templateUrl: './city-map.html',
  styleUrls: ['./city-map.css', '../../shared/urban-shared.css']
})
export class CityMap implements OnInit {
  private readonly service = inject(CitizenApiService);
  private readonly router = inject(Router);

  readonly incidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.service.getCityIncidents().subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: () => { this.error.set('The city map could not be loaded right now.'); this.loading.set(false); }
    });
  }

  fixedThisWeek(): number {
    const weekAgo = Date.now() - 7 * 86400000;
    return this.incidents().filter(i => ['CLOSED', 'VERIFIED', 'RESOLVED'].includes(i.status)
      && +new Date(i.updatedAt) >= weekAgo).length;
  }

  openIncident(id: number): void {
    this.router.navigate(['/urban-incident/citizen/track', id]);
  }
}