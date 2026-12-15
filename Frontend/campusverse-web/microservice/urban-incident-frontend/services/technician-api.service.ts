import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import {
  WorkOrder, Intervention, ProgressRequest, Technician, AppNotification, DutyStatus, Incident
} from '../models/urban-incident.model';

/**
 * API layer dedicated to the Technician role.
 * The technician sees their own work orders, starts interventions and records progress.
 */
@Injectable({ providedIn: 'root' })
export class TechnicianApiService {
  private readonly http = inject(HttpClient);

  /** Currently selected technician (simulates Keycloak identity until auth is wired). */
  readonly activeTechnicianId = signal<number>(1);

  // ÔöÇÔöÇ Technicians list (for identity selection) ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  getTechnicians(): Observable<Technician[]> {
    return this.http.get<Technician[]>('/api/technicians');
  }

  setDutyStatus(id: number, status: DutyStatus): Observable<Technician> {
    return this.http.patch<Technician>(`/api/technicians/${id}/duty-status?status=${status}`, {});
  }

  getIncident(id: number): Observable<Incident> {
    return this.http.get<Incident>(`/api/incidents/${id}`);
  }

  setAvailability(id: number, available: boolean): Observable<Technician> {
    return this.http.patch<Technician>(`/api/technicians/${id}/availability?available=${available}`, {});
  }

  // ÔöÇÔöÇ Work orders ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  /** Work orders assigned to this technician */
  getMyWorkOrders(technicianId: number): Observable<WorkOrder[]> {
    return this.http.get<WorkOrder[]>(`/api/work-orders/technician/${technicianId}`);
  }

  getWorkOrder(id: number): Observable<WorkOrder> {
    return this.http.get<WorkOrder>(`/api/work-orders/${id}`);
  }

  // ÔöÇÔöÇ Interventions ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  startIntervention(workOrderId: number): Observable<Intervention> {
    return this.http.post<Intervention>(`/api/interventions/start?workOrderId=${workOrderId}`, {});
  }

  getInterventionByWorkOrder(workOrderId: number): Observable<Intervention> {
    return this.http.get<Intervention>(`/api/interventions/work-order/${workOrderId}`);
  }

  updateProgress(interventionId: number, payload: ProgressRequest): Observable<Intervention> {
    return this.http.patch<Intervention>(`/api/interventions/${interventionId}/progress`, payload);
  }

  completeIntervention(interventionId: number, payload: ProgressRequest): Observable<Intervention> {
    return this.http.patch<Intervention>(`/api/interventions/${interventionId}/complete`, payload);
  }

  uploadInterventionPhotos(interventionId: number, files: File[]): Observable<Intervention> {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    return this.http.post<Intervention>(`/api/interventions/${interventionId}/photos`, form);
  }

  // ÔöÇÔöÇ Notifications ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  getNotifications(technicianId: number): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`/api/notifications/recipient/${technicianId}`);
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }
}