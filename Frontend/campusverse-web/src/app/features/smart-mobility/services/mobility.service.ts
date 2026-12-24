import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  AccessibilityFeedback, AccessibilityFeedbackRequest,
  AccessiblePlace, AccessiblePlaceRequest,
  MobilityRoute, MobilityRouteRequest,
  RoadSegment, RoadSegmentRequest, RoadStatus,
  TrafficCondition, TrafficConditionRequest
} from '../models/mobility.model';

/** Calls MS3 Smart Mobility service. /api/* proxied to http://localhost:8083 (proxy.conf.json). */
@Injectable({ providedIn: 'root' })
export class MobilityService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/mobility';

  // ── Road Segments ───────────────────────────────────────────────
  getRoads(status?: RoadStatus): Observable<RoadSegment[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    return this.http.get<RoadSegment[]>(`${this.base}/roads`, { params });
  }

  getRoadById(id: number): Observable<RoadSegment> {
    return this.http.get<RoadSegment>(`${this.base}/roads/${id}`);
  }

  createRoad(req: RoadSegmentRequest): Observable<RoadSegment> {
    return this.http.post<RoadSegment>(`${this.base}/roads`, req);
  }

  updateRoad(id: number, req: RoadSegmentRequest): Observable<RoadSegment> {
    return this.http.put<RoadSegment>(`${this.base}/roads/${id}`, req);
  }

  deleteRoad(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/roads/${id}`);
  }

  // ── Traffic Conditions ──────────────────────────────────────────
  getTraffic(roadSegmentId?: number): Observable<TrafficCondition[]> {
    let params = new HttpParams();
    if (roadSegmentId) params = params.set('roadSegmentId', roadSegmentId);
    return this.http.get<TrafficCondition[]>(`${this.base}/traffic`, { params });
  }

  createTraffic(req: TrafficConditionRequest): Observable<TrafficCondition> {
    return this.http.post<TrafficCondition>(`${this.base}/traffic`, req);
  }

  updateTraffic(id: number, req: TrafficConditionRequest): Observable<TrafficCondition> {
    return this.http.put<TrafficCondition>(`${this.base}/traffic/${id}`, req);
  }

  deleteTraffic(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/traffic/${id}`);
  }

  // ── Accessible Places ───────────────────────────────────────────
  getPlaces(type?: string): Observable<AccessiblePlace[]> {
    let params = new HttpParams();
    if (type) params = params.set('type', type);
    return this.http.get<AccessiblePlace[]>(`${this.base}/places`, { params });
  }

  createPlace(req: AccessiblePlaceRequest): Observable<AccessiblePlace> {
    return this.http.post<AccessiblePlace>(`${this.base}/places`, req);
  }

  updatePlace(id: number, req: AccessiblePlaceRequest): Observable<AccessiblePlace> {
    return this.http.put<AccessiblePlace>(`${this.base}/places/${id}`, req);
  }

  deletePlace(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/places/${id}`);
  }

  // ── Accessibility Feedbacks ─────────────────────────────────────
  getFeedbacks(placeId?: number): Observable<AccessibilityFeedback[]> {
    let params = new HttpParams();
    if (placeId) params = params.set('placeId', placeId);
    return this.http.get<AccessibilityFeedback[]>(`${this.base}/feedbacks`, { params });
  }

  createFeedback(req: AccessibilityFeedbackRequest): Observable<AccessibilityFeedback> {
    return this.http.post<AccessibilityFeedback>(`${this.base}/feedbacks`, req);
  }

  deleteFeedback(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/feedbacks/${id}`);
  }

  // ── Mobility Routes ─────────────────────────────────────────────
  getRoutes(origin?: string, destination?: string): Observable<MobilityRoute[]> {
    let params = new HttpParams();
    if (origin) params = params.set('origin', origin);
    if (destination) params = params.set('destination', destination);
    return this.http.get<MobilityRoute[]>(`${this.base}/routes`, { params });
  }

  createRoute(req: MobilityRouteRequest): Observable<MobilityRoute> {
    return this.http.post<MobilityRoute>(`${this.base}/routes`, req);
  }

  updateRoute(id: number, req: MobilityRouteRequest): Observable<MobilityRoute> {
    return this.http.put<MobilityRoute>(`${this.base}/routes/${id}`, req);
  }

  deleteRoute(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/routes/${id}`);
  }

  // ── Error helper ────────────────────────────────────────────────
  static errorMessage(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) return 'Cannot reach Smart Mobility service. Is it running on port 8083?';
      if (err.error?.error) return err.error.error;
      if (err.error?.errors) return Object.entries(err.error.errors).map(([f, m]) => `${f}: ${m}`).join(', ');
      return `Error ${err.status}: ${err.statusText}`;
    }
    return 'Unexpected error';
  }
}
