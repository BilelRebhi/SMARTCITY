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

  updateThreshold(id: number, threshold: Threshold): Observable<Threshold> {
    return this.http.put<Threshold>(`${this.apiUrl}/${id}`, threshold);
  }
}
