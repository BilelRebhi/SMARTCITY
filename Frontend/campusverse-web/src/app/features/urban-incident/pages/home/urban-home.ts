import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { DashboardStats } from '../../models/urban-incident.model';
import { AuthService } from '../../services/auth.service';
import { UrbanIncidentService } from '../../services/urban-incident.service';
import { City3d, CityPulseItem } from '../../components/city-3d/city-3d';

/** Entry page: signed-out users go to the Keycloak-style login, signed-in users to their role dashboard. */
@Component({
  selector: 'app-urban-home',
  imports: [RouterLink, City3d],
  templateUrl: './urban-home.html',
  styleUrls: ['./urban-home.css', '../../shared/urban-shared.css']
})
export class UrbanHome implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly stats = signal<DashboardStats | null>(null);
  readonly pulse = signal<CityPulseItem[]>([]);

  readonly roles = [
    {
      label: 'Citizen', tag: 'Report incident', icon: 'pin', path: '/urban-incident/citizen/dashboard',
      accent: 'linear-gradient(140deg,#00a8e8,#0fb5ba)',
      points: ['Add description & photos', 'Pin location', 'Track status']
    },
    {
      label: 'Municipality Agent', tag: 'Review & validate', icon: 'check', path: '/urban-incident/agent/dashboard',
      accent: 'linear-gradient(140deg,#0fb5ba,#1fbf8f)',
      points: ['Check report', 'Accept / reject', 'Set category & priority']
    },
    {
      label: 'Municipality Responsible (Admin)', tag: 'Organize intervention', icon: 'calendar', path: '/urban-incident/admin/dashboard',
      accent: 'linear-gradient(140deg,#2f83b8,#7c5cff)',
      points: ['Create work order', 'Assign technician', 'Schedule repair']
    },
    {
      label: 'Technician', tag: 'Execute & update', icon: 'wrench', path: '/urban-incident/technician/dashboard',
      accent: 'linear-gradient(140deg,#ff8a3d,#ffb020)',
      points: ['Perform repair', 'Update progress', 'Record result']
    }
  ];

  ngOnInit(): void {
    this.router.navigateByUrl(this.auth.isAuthenticated ? this.auth.homePath : '/urban-incident/citizen/dashboard');
    this.service.getStats().subscribe({ next: s => this.stats.set(s), error: () => this.stats.set(null) });
  }
}
