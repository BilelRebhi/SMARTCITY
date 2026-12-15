import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Measurement } from '../../shared/models/measurement.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class MeasurementService {
  private apiUrl = `${environment.apiUrl}/readings`;

  constructor(private http: HttpClient) {}

  recordMeasurement(measurement: Measurement): Observable<Measurement> {
    return this.http.post<Measurement>(this.apiUrl, measurement);
  }
}
