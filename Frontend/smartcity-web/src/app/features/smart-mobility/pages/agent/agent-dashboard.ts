import { Issues } from '../../issues';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, exhaustMap, forkJoin, timer } from 'rxjs';
import { MobilityService } from '../../services/mobility.service';
import { RoadSegment, TrafficCondition } from '../../models/mobility.model';
import { latest } from '../citizen/traffic-data';

@Component({
  selector: 'app-agent-dashboard',
  imports: [RouterLink, Issues],
  templateUrl: './agent-dashboard.html',
  styleUrls: ['../../shared/mobility-shared.css', './agent-dashboard.css']
})
export class AgentDashboard {
  private readonly svc = inject(MobilityService);
  readonly roads = signal<RoadSegment[]>([]);
  readonly traffic = signal<TrafficCondition[]>([]);
  readonly updated = signal('');
  readonly error = signal('');
  readonly labels = {OPEN:'Open', CLOSED:'Closed', UNDER_MAINTENANCE:'Roadworks', RESTRICTED:'Restricted'};
  readonly rows = computed(() => {
    const reports = new Map(latest(this.traffic()).map(t => [t.roadSegmentId,t]));
    return this.roads().map(road => {
      const level = reports.get(road.id)?.congestionLevel;
      const urgent = road.status === 'CLOSED' || level === 'SEVERE';
      const affected = urgent || road.status !== 'OPEN' || level === 'HIGH';
      return { ...road, level, priority: urgent ? 2 : affected ? 1 : 0 };
    }).sort((a,b) => b.priority - a.priority || a.name.localeCompare(b.name));
  });

  readonly filter = signal('Alerts');
  readonly groups = computed(() => {
    const all = this.rows();
    return [
      {name:'Alerts', rows:all.filter(r => r.priority > 0)},
      {name:'All roads', rows:all},
      {name:'Closed', rows:all.filter(r => r.status === 'CLOSED')},
      {name:'Roadworks', rows:all.filter(r => r.status === 'UNDER_MAINTENANCE')},
      {name:'Heavy traffic', rows:all.filter(r => r.level === 'HIGH' || r.level === 'SEVERE')}
    ];
  });
  readonly visible = computed(() => this.groups().find(g => g.name === this.filter())!.rows);
  constructor() {
    timer(0,30000).pipe(
      exhaustMap(() => forkJoin({roads:this.svc.getRoads(), traffic:this.svc.getTraffic()}).pipe(
        catchError(err => { this.error.set(MobilityService.errorMessage(err)); return EMPTY; })
      )),
      takeUntilDestroyed()
    ).subscribe(({roads,traffic}) => {
      this.roads.set(roads);
      this.traffic.set(traffic);
      this.updated.set(new Date().toLocaleTimeString());
      this.error.set('');
    });
  }
}
