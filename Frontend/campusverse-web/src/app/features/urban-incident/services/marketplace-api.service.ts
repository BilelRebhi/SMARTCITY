import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { CompanyProposal, MaintenanceCompany, ServiceRequest } from '../models/urban-incident.model';

/** Maintenance Marketplace API (publish → proposals → compare → award into the existing flow). */
@Injectable({ providedIn: 'root' })
export class MarketplaceApiService {
  private readonly http = inject(HttpClient);

  listCompanies(): Observable<MaintenanceCompany[]> {
    return this.http.get<MaintenanceCompany[]>('/api/companies');
  }

  publish(payload: {
    title: string; incidentId?: number | null; specialty: string; priority?: string;
    location?: string; expectedIntervention?: string; maxBudget?: number; submissionDeadline?: string;
  }): Observable<ServiceRequest> {
    return this.http.post<ServiceRequest>('/api/service-requests', payload);
  }

  listRequests(status?: string): Observable<ServiceRequest[]> {
    const qs = status ? `?status=${status}` : '';
    return this.http.get<ServiceRequest[]>(`/api/service-requests${qs}`);
  }

  submitProposal(requestId: number, payload: {
    companyCode: string; estimatedPrice?: number; estimatedDays?: number; teamSize?: number;
    method?: string; certified?: boolean; documents?: string;
  }): Observable<CompanyProposal> {
    return this.http.post<CompanyProposal>(`/api/service-requests/${requestId}/proposals`, payload);
  }

  listProposals(requestId: number): Observable<CompanyProposal[]> {
    return this.http.get<CompanyProposal[]>(`/api/service-requests/${requestId}/proposals`);
  }

  compare(requestId: number): Observable<CompanyProposal[]> {
    return this.http.post<CompanyProposal[]>(`/api/service-requests/${requestId}/compare`, {});
  }

  award(requestId: number, proposalId: number): Observable<any> {
    return this.http.post<any>(`/api/service-requests/${requestId}/award`, { proposalId });
  }

  myProposals(companyCode: string): Observable<CompanyProposal[]> {
    return this.http.get<CompanyProposal[]>(`/api/companies/${companyCode}/proposals`);
  }
}
