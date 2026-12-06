import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Threshold } from '../../shared/models/threshold.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ThresholdService {
  private apiUrl = `${environment.apiUrl}/thresholds`;

  constructor(private http: HttpClient) {}

  updateThreshold(id: number, threshold: Threshold): Observable<Threshold> {
    // Implementation will be added
    return this.http.put<Threshold>(`${this.apiUrl}/${id}`, threshold);
  }
}
