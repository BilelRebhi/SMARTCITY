import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { EnvReport } from '../../shared/models/env-report.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class EnvReportService {
  private apiUrl = `${environment.apiUrl}/reports`;

  constructor(private http: HttpClient) {}

  generateReport(report: EnvReport): Observable<EnvReport> {
    // Implementation will be added
    return this.http.post<EnvReport>(this.apiUrl, report);
  }
}
