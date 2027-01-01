import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Measurement } from '../../shared/models/measurement.model';
import { Indicator } from '../../shared/models/enums.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class MeasurementService {
  private apiUrl = `${ECOCITY_API}/readings`;

  constructor(private http: HttpClient) {}

  /** One reading per station and indicator: what the dashboard polls every 5 seconds. */
  getLatestReadings(): Observable<Measurement[]> {
    return this.http.get<Measurement[]>(`${this.apiUrl}/latest`);
  }

  /** Readings of one station and indicator since a local date-time (yyyy-MM-ddTHH:mm:ss), newest first. */
  getHistory(stationId: number, indicator: Indicator, from: string): Observable<Measurement[]> {
    const params = new HttpParams()
      .set('stationId', stationId)
      .set('indicator', indicator)
      .set('from', from);
    return this.http.get<Measurement[]>(this.apiUrl, { params });
  }

  recordMeasurement(measurement: Measurement): Observable<Measurement> {
    return this.http.post<Measurement>(this.apiUrl, measurement);
  }

  deleteReading(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
