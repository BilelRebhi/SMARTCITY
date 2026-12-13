import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { DashboardStats } from '../../models/urban-incident.model';
import { UrbanIncidentService } from '../../services/urban-incident.service';
import { UiIcon } from '../../components/ui-icon/ui-icon';

/** Landing page of the feature: pick your actor workspace (each opens its own sidebar dashboard). */
@Component({
  selector: 'app-urban-home',
  imports: [RouterLink, UiIcon],
  templateUrl: './urban-home.html',
  styleUrls: ['./urban-home.css', '../../shared/urban-shared.css']
})
export class UrbanHome implements OnInit {
  private readonly service = inject(UrbanIncidentService);
  readonly stats = signal<DashboardStats | null>(null);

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
    this.service.getStats().subscribe({ next: s => this.stats.set(s), error: () => this.stats.set(null) });
  }
}
