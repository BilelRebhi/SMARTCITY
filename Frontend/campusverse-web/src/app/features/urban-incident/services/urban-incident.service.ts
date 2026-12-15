import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';

import {
  ApiError, AppNotification, ConfirmationRequest, DashboardStats, DEMO_CITIZEN_ID, Incident,
  IncidentRequest, Intervention, ProgressRequest, ResolutionConfirmation, ReviewRequest,
  Technician, TimelineEvent, WorkOrder, WorkOrderRequest
} from '../models/urban-incident.model';

/**
 * Calls the Urban Incident microservice (MS2) on port 8082.
 * In development the paths below are proxied by proxy.conf.json
 * (/api/incidents, /api/work-orders, ÔÇª -> http://localhost:8082).
 */
@Injectable({ providedIn: 'root' })
export class UrbanIncidentService {
  private readonly http = inject(HttpClient);

  /** Currently impersonated technician (shared by the technician pages of the sidebar). */
  readonly selectedTechnicianId = signal<number>(1);
  readonly citizenId = DEMO_CITIZEN_ID;

  // ------------------------------------------------------------------ incidents

  getIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents');
  }

  getIncident(id: number): Observable<Incident> {
    return this.http.get<Incident>(`/api/incidents/${id}`);
  }

  getIncidentsByCitizen(citizenId: number): Observable<Incident[]> {
    return this.http.get<Incident[]>(`/api/incidents/citizen/${citizenId}`);
  }

  getAgentQueue(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents/queue/agent');
  }

  getAdminQueue(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents/queue/admin');
  }

  createIncident(request: IncidentRequest): Observable<Incident> {
    return this.http.post<Incident>('/api/incidents', request);
  }

  uploadIncidentPhotos(incidentId: number, files: File[]): Observable<Incident> {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    return this.http.post<Incident>(`/api/incidents/${incidentId}/photos`, form);
  }

  reviewIncident(id: number, request: ReviewRequest): Observable<Incident> {
    return this.http.patch<Incident>(`/api/incidents/${id}/review`, request);
  }

  getTimeline(incidentId: number): Observable<TimelineEvent[]> {
    return this.http.get<TimelineEvent[]>(`/api/incidents/${incidentId}/timeline`);
  }

  getStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>('/api/incidents/stats');
  }

  // ------------------------------------------------------------------ work orders

  getWorkOrders(): Observable<WorkOrder[]> {
    return this.http.get<WorkOrder[]>('/api/work-orders');
  }

  getWorkOrder(id: number): Observable<WorkOrder> {
    return this.http.get<WorkOrder>(`/api/work-orders/${id}`);
  }

  getWorkOrdersByTechnician(technicianId: number): Observable<WorkOrder[]> {
    return this.http.get<WorkOrder[]>(`/api/work-orders/technician/${technicianId}`);
  }

  createWorkOrder(request: WorkOrderRequest): Observable<WorkOrder> {
    return this.http.post<WorkOrder>('/api/work-orders', request);
  }

  assignTechnician(workOrderId: number, technicianId: number): Observable<WorkOrder> {
    return this.http.patch<WorkOrder>(`/api/work-orders/${workOrderId}/assign?technicianId=${technicianId}`, {});
  }

  scheduleWorkOrder(workOrderId: number, plannedDate: string, startTime?: string, estimatedDuration?: number): Observable<WorkOrder> {
    return this.http.patch<WorkOrder>(`/api/work-orders/${workOrderId}/schedule`, { plannedDate, startTime, estimatedDuration });
  }

  // ------------------------------------------------------------------ interventions

  startIntervention(workOrderId: number): Observable<Intervention> {
    return this.http.post<Intervention>(`/api/interventions/start?workOrderId=${workOrderId}`, {});
  }

  getInterventionByWorkOrder(workOrderId: number): Observable<Intervention> {
    return this.http.get<Intervention>(`/api/interventions/work-order/${workOrderId}`);
  }

  updateProgress(interventionId: number, request: ProgressRequest): Observable<Intervention> {
    return this.http.patch<Intervention>(`/api/interventions/${interventionId}/progress`, request);
  }

  completeIntervention(interventionId: number, request: ProgressRequest): Observable<Intervention> {
    return this.http.patch<Intervention>(`/api/interventions/${interventionId}/complete`, request);
  }

  uploadInterventionPhotos(interventionId: number, files: File[]): Observable<Intervention> {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    return this.http.post<Intervention>(`/api/interventions/${interventionId}/photos`, form);
  }

  // ------------------------------------------------------------------ confirmations

  createConfirmation(request: ConfirmationRequest): Observable<ResolutionConfirmation> {
    return this.http.post<ResolutionConfirmation>('/api/confirmations', request);
  }

  getConfirmationByIncident(incidentId: number): Observable<ResolutionConfirmation> {
    return this.http.get<ResolutionConfirmation>(`/api/confirmations/incident/${incidentId}`);
  }

  // ------------------------------------------------------------------ technicians

  getTechnicians(): Observable<Technician[]> {
    return this.http.get<Technician[]>('/api/technicians');
  }

  setTechnicianAvailability(id: number, available: boolean): Observable<Technician> {
    return this.http.patch<Technician>(`/api/technicians/${id}/availability?available=${available}`, {});
  }

  // ------------------------------------------------------------------ notifications

  getNotificationsForRecipient(recipientId: number): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`/api/notifications/recipient/${recipientId}`);
  }

  getAllNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>('/api/notifications');
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }

  // ------------------------------------------------------------------ helpers

  static errorMessage(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      const body = err.error as ApiError | string | null;
      if (err.status === 0 || err.status === 504) {
        return 'Cannot reach the Urban Incident service. Is it running on port 8082? (mvn spring-boot:run in Backend/urban-incident)';
      }
      if (body && typeof body === 'object' && body.message) {
        return `${body.message} (HTTP ${err.status})`;
      }
      return `Error ${err.status}: ${err.statusText}`;
    }
    return 'Unexpected error';
  }
}