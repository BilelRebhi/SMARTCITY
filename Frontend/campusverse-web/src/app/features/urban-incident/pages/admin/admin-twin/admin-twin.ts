import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { CityAsset, SimulationCompare, SimulationScenario } from '../../../models/urban-incident.model';
import { TwinApiService, SimulationCreateRequest } from '../../../services/twin-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { City3d, CityPulseItem } from '../../../components/city-3d/city-3d';

export interface LegendEntry { label: string; color: string; }

/** Admin page — Urban Digital Twin Simulation Studio. */
@Component({
  selector: 'app-admin-twin',
  imports: [DatePipe, FormsModule, City3d],
  templateUrl: './admin-twin.html',
  styleUrls: ['./admin-twin.css', '../../../shared/urban-shared.css']
})
export class AdminTwin implements OnInit {
  private readonly twin = inject(TwinApiService);

  readonly assets        = signal<CityAsset[]>([]);
  readonly scenarios     = signal<SimulationScenario[]>([]);
  readonly selectedAsset = signal<CityAsset | null>(null);
  readonly compare       = signal<SimulationCompare | null>(null);
  readonly pulse         = signal<CityPulseItem[]>([]);
  readonly loading       = signal(true);
  readonly running       = signal(false);
  readonly error         = signal<string | null>(null);
  readonly message       = signal<string | null>(null);

  name = 'Road closure — Ariana';
  actionType = 'ROAD_CLOSURE';
  assetCode = 'RD-025';
  durationDays = 3;
  incidentIdText = '';

  /** Before/After toggle state */
  baView: 'before' | 'after' = 'before';

  readonly legend: LegendEntry[] = [
    { label: 'Closed road',         color: '#ef4444' },
    { label: 'Affected zone',        color: '#f97316' },
    { label: 'Alternative route',    color: '#22c55e' },
    { label: 'Active incident',      color: '#7c5cff' },
    { label: 'Planned intervention', color: '#0a7dcc' },
    { label: 'Operational asset',    color: '#10b981' },
  ];

  ngOnInit(): void { this.loadAll(); }

  loadAll(): void {
    this.loading.set(true);
    this.twin.listAssets().subscribe({
      next: list => {
        this.assets.set(list);
        this.loading.set(false);
        const sel = list.find(a => a.code === this.assetCode) ?? list[0];
        if (sel) this.selectedAsset.set(sel);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.twin.listScenarios().subscribe({ next: s => this.scenarios.set(s), error: () => {} });
    this.twin.cityPulse().subscribe({ next: p => this.pulse.set(p), error: () => {} });
  }

  pickAsset(asset: CityAsset): void {
    this.selectedAsset.set(asset);
    this.assetCode = asset.code;
  }

  createAndRun(): void {
    this.error.set(null);
    this.message.set(null);
    this.running.set(true);

    const payload: SimulationCreateRequest = {
      name: this.name.trim() || 'Simulation',
      actionType: this.actionType,
      assetCode: this.assetCode,
      durationDays: Number(this.durationDays) || 1
    };
    const incId = Number(this.incidentIdText);
    if (incId > 0) payload.incidentId = incId;

    this.twin.createScenario(payload).subscribe({
      next: scenario => {
        this.twin.runSimulation(scenario.id).subscribe({
          next: () => {
            this.running.set(false);
            this.message.set('✅ Simulation completed — compare Before/After, then approve or discard.');
            this.loadAll();
            this.openCompare(scenario.id);
            this.baView = 'after';
          },
          error: err => { this.running.set(false); this.error.set(UrbanIncidentService.errorMessage(err)); }
        });
      },
      error: err => { this.running.set(false); this.error.set(UrbanIncidentService.errorMessage(err)); }
    });
  }

  openCompare(id: number): void {
    this.twin.compare(id).subscribe({
      next: c => { this.compare.set(c); this.baView = 'before'; },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  approve(id: number): void {
    this.twin.approve(id).subscribe({
      next: () => {
        this.message.set('Plan approved — recorded for review. Real closure goes through work orders.');
        this.loadAll();
        this.openCompare(id);
      },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  discard(id: number): void {
    this.twin.discard(id).subscribe({
      next: () => { this.message.set('Simulation discarded.'); this.loadAll(); this.compare.set(null); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  stateColor(state: string): string {
    switch (state) {
      case 'CLOSED':       return '#ef4444';
      case 'UNDER_REPAIR': return '#0a7dcc';
      case 'DEGRADED':     return '#f59e0b';
      default:             return '#22c55e';
    }
  }
}
