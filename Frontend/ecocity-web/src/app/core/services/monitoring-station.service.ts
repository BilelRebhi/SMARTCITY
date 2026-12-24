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
  private apiUrl = `${environment.apiUrl}/monitoring-stations`;

  constructor(private http: HttpClient) {}

  getStations(): Observable<MonitoringStation[]> {
    return this.http.get<MonitoringStation[]>(this.apiUrl);
  }

  createStation(station: MonitoringStation): Observable<MonitoringStation> {
    return this.http.post<MonitoringStation>(this.apiUrl, station);
  }

  getStationMeasurements(id: number): Observable<Measurement[]> {
    return this.http.get<Measurement[]>(`${environment.apiUrl}/readings?stationId=${id}`);
  }
}
