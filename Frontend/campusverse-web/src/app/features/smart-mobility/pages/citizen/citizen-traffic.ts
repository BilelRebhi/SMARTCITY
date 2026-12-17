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

  ngOnInit(): void {
    this.svc.getTraffic().subscribe({
      next: d => { this.conditions.set(d); this.loading.set(false); },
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
