import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Threshold } from '../../shared/models/threshold.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class ThresholdService {
  private apiUrl = `${ECOCITY_API}/thresholds`;

  constructor(private http: HttpClient) {}

  getActiveThresholds(): Observable<Threshold[]> {
    return this.http.get<Threshold[]>(`${this.apiUrl}?active=true`);
  }

  getThresholds(): Observable<Threshold[]> {
    return this.http.get<Threshold[]>(this.apiUrl);
  }

  createThreshold(threshold: Threshold): Observable<Threshold> {
    return this.http.post<Threshold>(this.apiUrl, threshold);
  }

  updateThreshold(id: number, threshold: Threshold): Observable<Threshold> {
    return this.http.put<Threshold>(`${this.apiUrl}/${id}`, threshold);
  }
}
