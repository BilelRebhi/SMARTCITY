import { latest } from './traffic-data';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, forkJoin, timer } from 'rxjs';
import { RoadSegment } from '../../models/mobility.model';
import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MobilityService } from '../../services/mobility.service';
import { TrafficCondition } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-traffic',
  imports: [DatePipe],
  templateUrl: './citizen-traffic.html',
  styleUrls: ['../../shared/mobility-shared.css']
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
      next: d => { this.error.set(null); this.roads.set(d.roads); this.conditions.set(latest(d.traffic)); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  levelColor(l: string): string {
    return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888';
  }

  levelAdvice(l: string): string {
    return ({
      LOW:      'Traffic is flowing normally. No delays expected.',
      MODERATE: 'Some congestion. Allow extra time for your journey.',
      HIGH:     'Heavy traffic. Consider an alternative route.',
      SEVERE:   'Major disruption. Avoid this area if possible.'
    } as any)[l] ?? '';
  }

  count(level: string): number { return this.conditions().filter(c => c.congestionLevel === level).length; }
}
