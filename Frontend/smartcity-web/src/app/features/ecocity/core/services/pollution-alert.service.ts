import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PollutionAlert } from '../../shared/models/pollution-alert.model';
import { AlertStatus } from '../../shared/models/enums.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class PollutionAlertService {
  private apiUrl = `${ECOCITY_API}/pollution-alerts`;

  constructor(private http: HttpClient) {}

  /** Alerts still to handle: OPEN and ACKNOWLEDGED (not RESOLVED). */
  getActiveAlerts(): Observable<PollutionAlert[]> {
    return this.http.get<PollutionAlert[]>(this.apiUrl, {
      params: { status: `${AlertStatus.OPEN},${AlertStatus.ACKNOWLEDGED}` }
    });
  }

  /** Acknowledge or resolve an alert. */
  updateAlertStatus(id: number, status: AlertStatus): Observable<PollutionAlert> {
    return this.http.patch<PollutionAlert>(`${this.apiUrl}/${id}/status`, { status });
  }
}
