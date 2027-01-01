import { RouteMap } from './route-map';
import { Component, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, forkJoin, timer } from 'rxjs';
import { MobilityService } from '../../services/mobility.service';
import { AccessibilityFeedback, MobilityRoute, RoadSegment } from '../../models/mobility.model';
import { CitizenPreferences } from './preferences';

import { disruptions, recommendations, normalize } from './traffic-data';

@Component({
  imports: [FormsModule, RouterLink, RouteMap],
  templateUrl: './journey.html',
  styleUrls: ['../../shared/mobility-shared.css'],
  styles: [`
    .u-card { margin-bottom:1rem }
    form { display:flex; flex-wrap:wrap; gap:1rem; align-items:end }
    label { font-weight:600 }
    input[type=text] { display:block; padding:.8rem; border:1px solid #94aaba; border-radius:.7rem; margin-top:.4rem; max-width:100% }
    input[type=checkbox] { width:1.2rem; height:1.2rem; vertical-align:middle }
    strong { color:#03658a }
    p { line-height:1.55 }
  `]
})
export class CitizenJourney {
  @ViewChild(RouteMap) planner?: RouteMap;
  prefs = inject(CitizenPreferences);
  private api = inject(MobilityService);
  page = inject(ActivatedRoute).snapshot.routeConfig?.path;
  reviews = signal<AccessibilityFeedback[]>([]);
  routes = signal<MobilityRoute[]>([]);
  alerts = signal<RoadSegment[]>([]);
  busy = signal(true);
  error = signal('');
  origin = '';
  destination = '';
  search?: [string,string];

  constructor() {
    if (this.page === 'inclusive') return;
    if (this.page === 'feedbacks') {
      const ids = new Set(this.prefs.ids);
      this.api.getFeedbacks().pipe(takeUntilDestroyed()).subscribe({
        next: data => {
          this.reviews.set(data.filter(f => ids.has(f.id)).sort((a,b)=>b.id-a.id));
          this.busy.set(false);
        },
        error: e => this.error.set(MobilityService.errorMessage(e))
      });
      return;
    }
    timer(0,30000).pipe(
      exhaustMap(() => forkJoin({
        roads:this.api.getRoads(), traffic:this.api.getTraffic(), routes:this.api.getRoutes()
      }).pipe(catchError(e => {
        this.error.set(MobilityService.errorMessage(e));
        return EMPTY;
      }))),
      takeUntilDestroyed()
    ).subscribe(({roads,traffic,routes}) => {
      this.alerts.set(disruptions(roads,traffic));
      this.routes.set(routes);
      this.busy.set(false);
      this.error.set('');
    });
  }

  plan() { this.search = [this.origin.trim(),this.destination.trim()]; }

  options(from:string,to:string) {
    return recommendations(this.routes(), this.alerts(), this.prefs.inclusive, from, to);
  }

  departures() {
    return [...new Set(this.routes().map(r => r.origin))].sort();
  }

  destinations() {
    return [...new Set(this.routes().filter(r => !this.origin.trim() ||
      normalize(r.origin) === normalize(this.origin)).map(r => r.destination))].sort();
  }

  affected(id:number) {
    return this.routes().filter(r => r.roadSegments.some(s => s.id === id));
  }
}
