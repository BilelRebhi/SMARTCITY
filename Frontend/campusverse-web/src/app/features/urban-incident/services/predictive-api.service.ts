import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { PredictionAlert, PredictionResponse } from '../models/urban-incident.model';

/** Predictive Maintenance API (explainable v1 scoring from incident history). */
@Injectable({ providedIn: 'root' })
export class PredictiveApiService {
  private readonly http = inject(HttpClient);

  refresh(): Observable<{ predictions: number }> {
    return this.http.post<{ predictions: number }>('/api/predictive-maintenance/refresh', {});
  }

  listPredictions(): Observable<PredictionResponse[]> {
    return this.http.get<PredictionResponse[]>('/api/predictive-maintenance/predictions');
  }

  listAlerts(status?: string): Observable<PredictionAlert[]> {
    const qs = status ? `?status=${status}` : '';
    return this.http.get<PredictionAlert[]>(`/api/predictive-maintenance/alerts${qs}`);
  }

  decide(alertId: number, decision: string, notes?: string): Observable<PredictionAlert> {
    return this.http.patch<PredictionAlert>(`/api/predictive-maintenance/alerts/${alertId}/decide`, { decision, notes });
  }

  preventiveWorkOrder(alertId: number, technicianId?: number | null): Observable<any> {
    return this.http.post<any>(`/api/predictive-maintenance/alerts/${alertId}/preventive-work-order`, { technicianId });
  }
}
