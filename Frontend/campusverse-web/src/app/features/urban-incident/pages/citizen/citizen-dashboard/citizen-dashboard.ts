import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Citizen home: my counters, live map of my reports and quick actions. */
@Component({
  selector: 'app-citizen-dashboard',
  imports: [RouterLink, DatePipe, UiIcon, MiniMap],
  templateUrl: './citizen-dashboard.html',
  styleUrls: ['./citizen-dashboard.css', '../../../shared/urban-shared.css']
})
export class CitizenDashboard implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  private readonly router = inject(Router);

  readonly incidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getIncidentsByCitizen(this.service.citizenId).subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  count(status: string): number {
    return this.incidents().filter(i => i.status === status).length;
  }

  openTrack(id: number): void {
    this.router.navigate(['/urban-incident/citizen/track', id]);
  }
}
