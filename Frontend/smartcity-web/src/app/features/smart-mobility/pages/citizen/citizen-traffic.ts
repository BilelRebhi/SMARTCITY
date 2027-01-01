import { latest } from './traffic-data';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, forkJoin, timer } from 'rxjs';
import { RoadSegment } from '../../models/mobility.model';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-traffic',
  imports: [DatePipe],
  templateUrl: './citizen-traffic.html',
  styleUrls: ['./citizen-traffic.css']
})
export class CitizenTraffic implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly conditions = signal<TrafficCondition[]>([]);
  readonly loading    = signal(true);
  readonly error      = signal<string | null>(null);

  roads = signal<RoadSegment[]>([]);
  private untilDestroyed = takeUntilDestroyed<{traffic: TrafficCondition[], roads: RoadSegment[]}>();
  ngOnInit(): void {
    timer(0,30000).pipe(exhaustMap(() => forkJoin({
      traffic:this.svc.getTraffic(), roads:this.svc.getRoads()
    }).pipe(catchError(e => {
      this.loading.set(false); this.error.set(MobilityService.errorMessage(e));
      return EMPTY;
    }))), this.untilDestroyed).subscribe({
      next: d => { this.updated.set(new Date()); this.error.set(null); this.roads.set(d.roads); this.conditions.set(latest(d.traffic)); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  readonly updated = signal<Date|null>(null);
  readonly filter = signal('All roads');
  readonly query = signal('');
  readonly labels = { OPEN:'Open', CLOSED:'Closed', UNDER_MAINTENANCE:'Roadworks', RESTRICTED:'Restricted' };
  readonly ranks: Record<string,number> = {LOW:1, MODERATE:2, HIGH:3, SEVERE:4};
  readonly rows = computed(() => {
    const reports = new Map(this.conditions().map(c => [c.roadSegmentId,c]));
    return this.roads().map(road => {
      const report = reports.get(road.id);
      const rank = this.ranks[report?.congestionLevel ?? ''] ?? 0;
      const score = road.status === 'CLOSED' ? 6 : road.status !== 'OPEN' ? 5 : rank;
      return {...road, report, rank, score};
    }).sort((a,b) => b.score-a.score || a.name.localeCompare(b.name));
  });
  readonly groups = computed(() => {
    const all = this.rows();
    return [
      {label:'All roads', rows:all},
      {label:'Closures', rows:all.filter(r=>r.status==='CLOSED')},
      {label:'Works & restrictions', rows:all.filter(r=>r.score===5)},
      {label:'Heavy traffic', rows:all.filter(r=>r.rank>=3)}
    ];
  });
  readonly visible = computed(() => {
    const search = this.query().trim().toLowerCase();
    return this.groups().find(g=>g.label===this.filter())!.rows.filter(r=>r.name.toLowerCase().includes(search));
  });
  levelAdvice(l: string): string {
    return ({
      LOW:      'Traffic is flowing normally. No delays expected.',
      MODERATE: 'Some congestion. Allow extra time for your journey.',
      HIGH:     'Heavy traffic. Consider an alternative route.',
      SEVERE:   'Major disruption. Avoid this area if possible.'
    } as any)[l] ?? '';
  }
}
