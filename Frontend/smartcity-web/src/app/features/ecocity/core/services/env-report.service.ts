import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { EnvReport, EnvReportRequest } from '../../shared/models/env-report.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class EnvReportService {
  private apiUrl = `${ECOCITY_API}/environmental-reports`;

  constructor(private http: HttpClient) {}

  getReports(): Observable<EnvReport[]> {
    return this.http.get<EnvReport[]>(this.apiUrl);
  }

  /** MS4 calculates the average and maximum of the valid readings of the period and stores the report. */
  generateReport(request: EnvReportRequest): Observable<EnvReport> {
    return this.http.post<EnvReport>(this.apiUrl, request);
  }
}
