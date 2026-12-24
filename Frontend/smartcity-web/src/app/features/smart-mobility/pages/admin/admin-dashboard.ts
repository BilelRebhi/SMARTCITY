import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MobilityService } from '../../services/mobility.service';
import { AccessiblePlace, MobilityRoute } from '../../models/mobility.model';

@Component({
  selector: 'app-admin-dashboard',
  imports: [RouterLink],
  templateUrl: './admin-dashboard.html',
  styleUrls: ['./admin-dashboard.css', '../../shared/mobility-shared.css']
})
export class AdminDashboard implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly places  = signal<AccessiblePlace[]>([]);
  readonly routes  = signal<MobilityRoute[]>([]);
  readonly loading = signal(true);
  readonly error   = signal<string | null>(null);

  ngOnInit(): void {
    this.svc.getPlaces().subscribe({ next: d => { this.places.set(d); this.loading.set(false); }, error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); } });
    this.svc.getRoutes().subscribe({ next: d => this.routes.set(d) });
  }
}
