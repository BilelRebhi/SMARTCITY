import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Incident, WorkOrder, WorkOrderRequest, Technician, DashboardStats, AppNotification, DutyStatus
} from '../models/urban-incident.model';

/**
 * API layer dedicated to the Municipality Responsible (admin) role.
 * The admin creates work orders, assigns technicians and schedules repairs.
 */
@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly http = inject(HttpClient);

  /** Accepted incidents waiting to be organised into a work order */
  getAcceptedQueue(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents/queue/admin');
  }

  getAllIncidents(): Observable<Incident[]> {
    return this.http.get<Incident[]>('/api/incidents');
  }

  getIncident(id: number): Observable<Incident> {
    return this.http.get<Incident>(`/api/incidents/${id}`);
  }

  // ÔöÇÔöÇ Work orders ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  getAllWorkOrders(): Observable<WorkOrder[]> {
    return this.http.get<WorkOrder[]>('/api/work-orders');
  }

  getWorkOrder(id: number): Observable<WorkOrder> {
    return this.http.get<WorkOrder>(`/api/work-orders/${id}`);
  }

  createWorkOrder(payload: WorkOrderRequest): Observable<WorkOrder> {
    return this.http.post<WorkOrder>('/api/work-orders', payload);
  }

  assignTechnician(workOrderId: number, technicianId: number): Observable<WorkOrder> {
    return this.http.patch<WorkOrder>(
      `/api/work-orders/${workOrderId}/assign?technicianId=${technicianId}`, {}
    );
  }

  scheduleWorkOrder(
    workOrderId: number,
    plannedDate: string,
    startTime?: string,
    estimatedDuration?: number
  ): Observable<WorkOrder> {
    return this.http.patch<WorkOrder>(`/api/work-orders/${workOrderId}/schedule`, {
      plannedDate, startTime, estimatedDuration
    });
  }

  /** Honest delay: reason + new date -> citizen notified automatically */
  delayWorkOrder(workOrderId: number, reason: string, newPlannedDate: string): Observable<WorkOrder> {
    return this.http.patch<WorkOrder>(`/api/work-orders/${workOrderId}/delay`, { reason, newPlannedDate });
  }

  // ÔöÇÔöÇ Technicians ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  getTechnicians(): Observable<Technician[]> {
    return this.http.get<Technician[]>('/api/technicians');
  }

  setDutyStatus(id: number, status: DutyStatus): Observable<Technician> {
    return this.http.patch<Technician>(`/api/technicians/${id}/duty-status?status=${status}`, {});
  }

  setTechnicianAvailability(id: number, available: boolean): Observable<Technician> {
    return this.http.patch<Technician>(`/api/technicians/${id}/availability?available=${available}`, {});
  }

  // ÔöÇÔöÇ Stats & notifications ÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇÔöÇ

  getStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>('/api/incidents/stats');
  }

  getNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>('/api/notifications');
  }

  markNotificationRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {});
  }
}