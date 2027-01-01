import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Incident, ReviewRequest, DashboardStats, AppNotification, TriageResponse, SimilarCase, IncidentEvidence
} from '../models/urban-incident.model';

/**
 * API layer dedicated to the Municipality Agent role.
 * The agent can list all incidents, access the review queue and validate/reject reports.
 */
@Injectable({ providedIn: 'root' })
export class AgentApiService {
  private readonly http = inject(HttpClient);

  /** All incidents (for dashboard overview) */
  getAllIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents');
  }

  /** Incidents waiting for agent review (REPORTED status) */
  getReviewQueue(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents/queue/agent');
  }

  getIncident(id: number): Observable<Incident> {
    return this.http.get<Incident>(`/api/incidents/${id}`);
  }

  /** Accept or reject an incident with category / priority / severity */
  reviewIncident(id: number, payload: ReviewRequest): Observable<Incident> {
    return this.http.patch<Incident>(`/api/incidents/${id}/review`, payload);
  }

  /** Global stats for the dashboard counters */
  getStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>('/api/incidents/stats');
  }

  /** Photo triage: suggested category/severity — the agent keeps the final say */
  triageIncident(id: number): Observable<TriageResponse> {
    return this.http.post<TriageResponse>(`/api/incidents/${id}/triage`, {});
  }

  /** AI Case Memory: similar already-resolved cases for the current incident */
  getSimilarCases(id: number): Observable<SimilarCase[]> {
    return this.http.get<SimilarCase[]>(`/api/incidents/${id}/similar-cases`);
  }

  /** Evidence integrity of the incident photos */
  getEvidence(id: number): Observable<IncidentEvidence[]> {
    return this.http.get<IncidentEvidence[]>(`/api/incidents/${id}/evidence`);
  }

  /** Notifications for the agent (all, since agents monitor the full flow) */
  getNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>('/api/notifications');
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }
}
