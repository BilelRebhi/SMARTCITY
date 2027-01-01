import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Zone, ZoneComparison, ZoneConditions } from '../../shared/models/zone.model';
import { Indicator } from '../../shared/models/enums.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class ZoneService {
  private apiUrl = `${ECOCITY_API}/zones`;

  constructor(private http: HttpClient) {}

  getZones(): Observable<Zone[]> {
    return this.http.get<Zone[]>(this.apiUrl);
  }

  createZone(zone: Pick<Zone, 'name'> & Partial<Pick<Zone, 'district' | 'boundary'>>): Observable<Zone> {
    return this.http.post<Zone>(this.apiUrl, zone);
  }

  /** MS4 asks MS1 (Citizen) for the citizen's neighborhood, then returns that zone's conditions. */
  getMyZoneConditions(citizenProfileId: number): Observable<ZoneConditions> {
    return this.http.get<ZoneConditions>(`${this.apiUrl}/my-zone/conditions`, {
      headers: { 'X-Citizen-Id': String(citizenProfileId) }
    });
  }

  compareZones(zoneIds: number[], indicator: Indicator, from?: string, to?: string): Observable<ZoneComparison> {
    let params = new HttpParams().set('zoneIds', zoneIds.join(',')).set('indicator', indicator);
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<ZoneComparison>(`${this.apiUrl}/compare`, { params });
  }
}
