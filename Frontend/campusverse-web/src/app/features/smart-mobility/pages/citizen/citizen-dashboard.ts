import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SlicePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition, AccessiblePlace } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-dashboard',
  imports: [RouterLink, SlicePipe],
  templateUrl: './citizen-dashboard.html',
  styleUrls: ['./citizen-dashboard.css', '../../shared/mobility-shared.css']
})
export class CitizenDashboard implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly traffic = signal<TrafficCondition[]>([]);
  readonly places  = signal<AccessiblePlace[]>([]);
  readonly loading = signal(true);
  readonly error   = signal<string | null>(null);

  ngOnInit(): void {
    this.svc.getTraffic().subscribe({
      next: d => { this.traffic.set(d); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
    this.svc.getPlaces().subscribe({ next: d => this.places.set(d) });
  }

  severeCount(): number {
    return this.traffic().filter(t => t.congestionLevel === 'SEVERE' || t.congestionLevel === 'HIGH').length;
  }

  levelColor(l: string): string {
    return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888';
  }
}
