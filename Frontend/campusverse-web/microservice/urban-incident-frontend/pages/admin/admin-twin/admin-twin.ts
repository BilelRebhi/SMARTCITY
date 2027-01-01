import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { CityAsset, SimulationCompare, SimulationScenario } from '../../../models/urban-incident.model';
import { TwinApiService } from '../../../services/twin-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { City3d, CityPulseItem } from '../../../components/city-3d/city-3d';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Admin page (sidebar > Digital Twin): live 3D twin + Simulation Studio. */
@Component({
  selector: 'app-admin-twin',
  imports: [DatePipe, FormsModule, City3d, MiniMap],
  templateUrl: './admin-twin.html',
  styleUrls: ['./admin-twin.css', '../../../shared/urban-shared.css']
})
export class AdminTwin implements OnInit {
  private readonly twin = inject(TwinApiService);

  readonly assets = signal<CityAsset[]>([]);
  readonly scenarios = signal<SimulationScenario[]>([]);
  readonly selectedAsset = signal<CityAsset | null>(null);
  readonly compare = signal<SimulationCompare | null>(null);
  readonly pulse = signal<CityPulseItem[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);

  name = 'Road closure — Ariana';
  actionType = 'ROAD_CLOSURE';
  assetCode = 'RD-025';
  durationDays = 3;
  incidentIdText = '';

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    this.twin.listAssets().subscribe({
      next: list => {
        this.assets.set(list);
        this.loading.set(false);
        const sel = list.find(a => a.code === this.assetCode) || list[0];
        if (sel) this.selectedAsset.set(sel);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.twin.listScenarios().subscribe({ next: s => this.scenarios.set(s), error: () => { /* optional */ } });
    this.twin.cityPulse().subscribe({ next: p => this.pulse.set(p), error: () => { /* optional */ } });
  }

  pickAsset(asset: CityAsset): void {
    this.selectedAsset.set(asset);
    this.assetCode = asset.code;
  }

  createAndRun(): void {
    this.error.set(null);
    this.message.set(null);
    const payload: any = {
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
            this.message.set('Simulation completed — compare Before/After below, then approve or discard.');
            this.loadAll();
            this.openCompare(scenario.id);
          },
          error: err => this.error.set(UrbanIncidentService.errorMessage(err))
        });
      },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  openCompare(id: number): void {
    this.twin.compare(id).subscribe({
      next: c => this.compare.set(c),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  approve(id: number): void {
    this.twin.approve(id).subscribe({
      next: () => { this.message.set('Scenario approved (decision recorded — real closure still goes through work orders).'); this.loadAll(); this.openCompare(id); },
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
    return state === 'CLOSED' ? '#ff5d73' : state === 'UNDER_REPAIR' ? '#0a7dcc' : state === 'DEGRADED' ? '#e8a100' : '#22c55e';
  }
}
