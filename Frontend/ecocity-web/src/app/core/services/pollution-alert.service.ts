import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PollutionAlert } from '../../shared/models/pollution-alert.model';
import { AlertStatus } from '../../shared/models/enums.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class PollutionAlertService {
  private apiUrl = `${environment.apiUrl}/alerts`;

  constructor(private http: HttpClient) {}

  /** Acknowledge or resolve an alert. */
  updateAlertStatus(id: number, status: AlertStatus): Observable<PollutionAlert> {
    // Implementation will be added
    return this.http.put<PollutionAlert>(`${this.apiUrl}/${id}/status`, { status });
  }
}
