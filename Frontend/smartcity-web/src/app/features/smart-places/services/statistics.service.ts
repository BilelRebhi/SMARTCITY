import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { StatisticsFilters, StatisticsOverview } from '../models/statistics.model';

@Injectable({ providedIn: 'root' })
export class StatisticsService {
  private http = inject(HttpClient);
  overview(filters: StatisticsFilters) {
    let params = new HttpParams();
    if (filters.from) params = params.set('from', filters.from);
    if (filters.to) params = params.set('to', filters.to);
    if (filters.facilityId !== null) params = params.set('facilityId', filters.facilityId);
    return this.http.get<StatisticsOverview>('/api/smartPlaces/statistics/overview', { params });
  }
}
