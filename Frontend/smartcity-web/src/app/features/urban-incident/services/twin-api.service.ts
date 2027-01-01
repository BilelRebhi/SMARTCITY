import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { CityAsset, SimulationCompare, SimulationResult, SimulationScenario } from '../models/urban-incident.model';
import { CityPulseItem } from '../components/city-3d/city-3d';

export interface SimulationCreateRequest {
  name: string;
  actionType: string;
  assetCode?: string;
  incidentId?: number | null;
  durationDays: number;
}

/** Digital Twin API (admin/ agent schemas keep their own service; this is the studio layer). */
@Injectable({ providedIn: 'root' })
export class TwinApiService {
  private readonly http = inject(HttpClient);

  listAssets(): Observable<CityAsset[]> {
    return this.http.get<CityAsset[]>('/api/city-assets');
  }

  listScenarios(): Observable<SimulationScenario[]> {
    return this.http.get<SimulationScenario[]>('/api/simulations');
  }

  createScenario(payload: SimulationCreateRequest): Observable<SimulationScenario> {
    return this.http.post<SimulationScenario>('/api/simulations', payload);
  }

  runSimulation(id: number): Observable<SimulationResult> {
    return this.http.post<SimulationResult>(`/api/simulations/${id}/run`, {});
  }

  compare(id: number): Observable<SimulationCompare> {
    return this.http.get<SimulationCompare>(`/api/simulations/${id}/compare`);
  }

  approve(id: number): Observable<SimulationScenario> {
    return this.http.patch<SimulationScenario>(`/api/simulations/${id}/approve`, {});
  }

  discard(id: number): Observable<SimulationScenario> {
    return this.http.patch<SimulationScenario>(`/api/simulations/${id}/discard`, {});
  }

  cityPulse(): Observable<CityPulseItem[]> {
    return this.http.get<CityPulseItem[]>('/api/city-pulse');
  }
}
