import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MonitoringStation } from '../../shared/models/monitoring-station.model';
import { Measurement } from '../../shared/models/measurement.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class MonitoringStationService {
  private apiUrl = `${environment.apiUrl}/stations`;

  constructor(private http: HttpClient) {}

  getStations(): Observable<MonitoringStation[]> {
    // Implementation will be added
    return this.http.get<MonitoringStation[]>(this.apiUrl);
  }

  createStation(station: MonitoringStation): Observable<MonitoringStation> {
    // Implementation will be added
    return this.http.post<MonitoringStation>(this.apiUrl, station);
  }

  getStationMeasurements(id: number): Observable<Measurement[]> {
    // Implementation will be added
    return this.http.get<Measurement[]>(`${this.apiUrl}/${id}/measurements`);
  }
}
