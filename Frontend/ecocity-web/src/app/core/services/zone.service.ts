import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ZoneComparison } from '../../shared/models/zone.model';
import { Indicator } from '../../shared/models/enums.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ZoneService {
  private apiUrl = `${environment.apiUrl}/zones`;

  constructor(private http: HttpClient) {}

  compareZones(zoneIds: number[], indicator: Indicator): Observable<ZoneComparison[]> {
    // Implementation will be added
    return this.http.get<ZoneComparison[]>(`${this.apiUrl}/compare`, {
      params: { zoneIds: zoneIds.join(','), indicator }
    });
  }
}
