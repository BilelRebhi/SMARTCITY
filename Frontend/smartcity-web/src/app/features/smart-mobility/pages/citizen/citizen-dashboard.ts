import { Issues, Issue, reportsUrl, active } from '../../issues';
import { HttpClient } from '@angular/common/http';
import { latest, disruptions } from './traffic-data';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer, forkJoin, exhaustMap, catchError, EMPTY } from 'rxjs';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SlicePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition, AccessiblePlace } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-dashboard',
  imports: [Issues, RouterLink, SlicePipe],
  templateUrl: './citizen-dashboard.html',
  styleUrls: ['./citizen-dashboard.css', '../../shared/mobility-shared.css']
})
export class CitizenDashboard {
  private readonly svc = inject(MobilityService);

  readonly traffic = signal<TrafficCondition[]>([]);
  readonly places  = signal<AccessiblePlace[]>([]);
  readonly loading = signal(true);
  readonly error   = signal<string | null>(null);

  readonly alertCount = signal(0);

  readonly reports = signal<Issue[]>([]);
  private http = inject(HttpClient);
  constructor() {
    timer(0, 30000).pipe(
      exhaustMap(() => forkJoin({
        reports:this.http.get<Issue[]>(reportsUrl, {params:{role:'CITIZEN'}}),
        traffic: this.svc.getTraffic(), roads: this.svc.getRoads(), places: this.svc.getPlaces()
      }).pipe(catchError(err => {
        this.error.set(MobilityService.errorMessage(err));
        this.loading.set(false);
        return EMPTY;
      }))),
      takeUntilDestroyed()
    ).subscribe(({reports,traffic, roads, places}) => {
      this.error.set(null);
      this.traffic.set(latest(traffic));
      this.reports.set(reports);
      const ids = new Set(disruptions(roads,traffic).map(r=>r.id));
      for(const i of reports) if(active(i) && i.roadId && i.kind!=='BUS_DELAY') ids.add(i.roadId);
      this.alertCount.set(ids.size);
      this.places.set(places);
      this.loading.set(false);
    });
  }

  levelColor(l: string): string {
    return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888';
  }
}
