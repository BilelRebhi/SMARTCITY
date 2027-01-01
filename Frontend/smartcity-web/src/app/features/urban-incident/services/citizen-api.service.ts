import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Incident, IncidentRequest, ConfirmationRequest,
  ResolutionConfirmation, TimelineEvent, AppNotification
} from '../models/urban-incident.model';
import { DEMO_CITIZEN_ID } from '../models/urban-incident.model';

/**
 * API layer dedicated to the Citizen role.
 * All paths are prefixed /api/citizen and proxied to port 8082.
 */
@Injectable({ providedIn: 'root' })
export class CitizenApiService {
  private readonly http = inject(HttpClient);

  /** Demo citizen identity (id 1) — replaced by the Keycloak token subject in production. */
  readonly citizenId = DEMO_CITIZEN_ID;

  /** Citizen's own incidents */
  getMyIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>(`/api/incidents/citizen/${DEMO_CITIZEN_ID}`);
  }

  getIncident(id: number): Observable<Incident> {
    return this.http.get<Incident>(`/api/incidents/${id}`);
  }

  /** Submit a new incident report */
  reportIncident(payload: IncidentRequest): Observable<Incident> {
    return this.http.post<Incident>('/api/incidents', payload);
  }

  /** Upload photos after the incident is created */
  uploadPhotos(incidentId: number, files: File[]): Observable<Incident> {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    return this.http.post<Incident>(`/api/incidents/${incidentId}/photos`, form);
  }

  /** Timeline of a single incident */
  getTimeline(incidentId: number): Observable<TimelineEvent[]> {
    return this.http.get<TimelineEvent[]>(`/api/incidents/${incidentId}/timeline`);
  }

  /** Resolution confirmation (verify or contest) */
  confirmResolution(payload: ConfirmationRequest): Observable<ResolutionConfirmation> {
    return this.http.post<ResolutionConfirmation>('/api/confirmations', payload);
  }

  getConfirmation(incidentId: number): Observable<ResolutionConfirmation> {
    return this.http.get<ResolutionConfirmation>(`/api/confirmations/incident/${incidentId}`);
  }

  /** Public city-pulse map data: every incident (reporters' names are never exposed by the map UI) */
  getCityIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents');
  }

  /** Active incidents near a pinned point — duplicate warning before creating a report */
  getNearby(latitude: number, longitude: number, category?: string, radiusMeters = 100): Observable<Incident[]> {
    let url = `/api/incidents/nearby?latitude=${latitude}&longitude=${longitude}&radiusMeters=${radiusMeters}`;
    if (category) url += `&category=${category}`;
    return this.http.get<Incident[]>(url);
  }

  /** "I see it too" — support an existing report instead of duplicating it */
  supportIncident(id: number): Observable<Incident> {
    return this.http.post<Incident>(`/api/incidents/${id}/support`, {});
  }

  /** Work order(s) of an incident (to show before/after photos on verification) */
  getWorkOrdersByIncident(incidentId: number): Observable<any[]> {
    return this.http.get<any[]>(`/api/work-orders/incident/${incidentId}`);
  }

  getInterventionByWorkOrder(workOrderId: number): Observable<any> {
    return this.http.get<any>(`/api/interventions/work-order/${workOrderId}`);
  }

  /** Generic single-file upload -> { url } used for verification photos */
  uploadMedia(file: File): Observable<{ url: string }> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<{ url: string }>('/api/media/upload', form);
  }

  /** Create a 5-minute QR phone-upload session for the report wizard */
  createPhoneSession(): Observable<{ token: string; path: string; expiresAt: string; suggestedHosts?: string[]; suggestedHost?: string }> {
    return this.http.post<{ token: string; path: string; expiresAt: string; suggestedHosts?: string[]; suggestedHost?: string }>('/api/media/phone/session', {});
  }

  phoneSessionStatus(token: string): Observable<{ status: string; url: string }> {
    return this.http.get<{ status: string; url: string }>(`/api/media/phone/${token}/status`);
  }

  /** AI Guided Reporting: adaptive questions for a category */
  getGuidedQuestions(category: string): Observable<any[]> {
    return this.http.get<any[]>(`/api/report-assistant/questions?category=${category}`);
  }

  /** Safety measures organised for one of my incidents */
  getSafetyMeasures(incidentId: number): Observable<any[]> {
    return this.http.get<any[]>(`/api/incidents/${incidentId}/safety-measures`);
  }

  /** Notifications for this citizen */
  getNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`/api/notifications/recipient/${DEMO_CITIZEN_ID}`);
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }
}
