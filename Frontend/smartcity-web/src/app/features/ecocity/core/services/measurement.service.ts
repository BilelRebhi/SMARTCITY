import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Measurement } from '../../shared/models/measurement.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class MeasurementService {
  private apiUrl = `${ECOCITY_API}/readings`;

  constructor(private http: HttpClient) {}

  recordMeasurement(measurement: Measurement): Observable<Measurement> {
    return this.http.post<Measurement>(this.apiUrl, measurement);
  }
}
