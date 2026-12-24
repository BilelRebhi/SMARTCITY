import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { EnvReport } from '../../shared/models/env-report.model';
import { ECOCITY_API } from '../../ecocity-api';

@Injectable({
  providedIn: 'root'
})
export class EnvReportService {
  private apiUrl = `${ECOCITY_API}/environmental-reports`;

  constructor(private http: HttpClient) {}

  generateReport(report: EnvReport): Observable<EnvReport> {
    return this.http.post<EnvReport>(this.apiUrl, report);
  }
}
