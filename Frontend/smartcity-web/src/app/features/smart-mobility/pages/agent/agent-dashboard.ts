import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MobilityService } from '../../services/mobility.service';
import { RoadSegment, TrafficCondition } from '../../models/mobility.model';

@Component({
  selector: 'app-agent-dashboard',
  imports: [RouterLink],
  templateUrl: './agent-dashboard.html',
  styleUrls: ['./agent-dashboard.css', '../../shared/mobility-shared.css']
})
export class AgentDashboard implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly roads   = signal<RoadSegment[]>([]);
  readonly traffic = signal<TrafficCondition[]>([]);
  readonly loading = signal(true);
  readonly error   = signal<string | null>(null);

  ngOnInit(): void {
    this.svc.getRoads().subscribe({ next: d => { this.roads.set(d); this.loading.set(false); }, error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); } });
    this.svc.getTraffic().subscribe({ next: d => this.traffic.set(d) });
  }

  statusColor(s: string): string {
    return ({ OPEN:'#10b981', CLOSED:'#e02950', UNDER_MAINTENANCE:'#f26500', RESTRICTED:'#c48a00' } as any)[s] ?? '#888';
  }

  count(arr: any[], key: string, val: string): number { return arr.filter(x => x[key] === val).length; }

  levelColor(l: string): string {
    return ({ LOW:'#10b981', MODERATE:'#c48a00', HIGH:'#f26500', SEVERE:'#e02950' } as any)[l] ?? '#888';
  }
}
