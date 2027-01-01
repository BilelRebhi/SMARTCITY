import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MonitoringStation } from '../../shared/models/monitoring-station.model';
import { Measurement } from '../../shared/models/measurement.model';
import { StationStatus } from '../../shared/models/enums.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class MonitoringStationService {
  private apiUrl = `${ECOCITY_API}/monitoring-stations`;

  constructor(private http: HttpClient) {}

  getStations(): Observable<MonitoringStation[]> {
    return this.http.get<MonitoringStation[]>(this.apiUrl);
  }

  createStation(station: MonitoringStation): Observable<MonitoringStation> {
    return this.http.post<MonitoringStation>(this.apiUrl, station);
  }

  updateStation(id: number, station: MonitoringStation): Observable<MonitoringStation> {
    return this.http.put<MonitoringStation>(`${this.apiUrl}/${id}`, station);
  }

  updateStatus(id: number, status: StationStatus): Observable<MonitoringStation> {
    return this.http.patch<MonitoringStation>(`${this.apiUrl}/${id}/status`, { status });
  }

  getStationMeasurements(id: number): Observable<Measurement[]> {
    return this.http.get<Measurement[]>(`${ECOCITY_API}/readings?stationId=${id}`);
  }
}
