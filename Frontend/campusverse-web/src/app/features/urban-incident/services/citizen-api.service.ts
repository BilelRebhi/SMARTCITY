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

  /** Notifications for this citizen */
  getNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`/api/notifications/recipient/${DEMO_CITIZEN_ID}`);
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }
}
