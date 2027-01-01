import { AuthService } from '../../../auth';
import { map, Observable, throwError } from 'rxjs';
import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  FacilityReservationRequest,
  FacilityReservationResponse,
  ReservationAction,
  ReasonRequest,
} from '../models/reservation.model';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/smartPlaces/reservations';
  private readonly auth = inject(AuthService);

  create({ slotId, numberOfParticipants }: FacilityReservationRequest) {
    return this.http.post<FacilityReservationResponse>(this.base, { slotId, numberOfParticipants });
  }

  mine(): Observable<FacilityReservationResponse[]> {
    const subject = this.auth.subject;
    if (!subject || subject === '.' || subject === '..') {
      return throwError(() => new HttpErrorResponse({ status: 401 }));
    }
    return this.http.get<FacilityReservationResponse[]>(this.base + '/citizen/' + encodeURIComponent(subject))
      .pipe(map(rows => rows.filter(row => row.citizenId === subject && this.auth.subject === subject)));
  }

  list() {
    return this.http.get<FacilityReservationResponse[]>(this.base);
  }
  approve(id: number) {
    return this.change(id, 'approve', null);
  }
  reject(id: number, body: ReasonRequest) {
    return this.change(id, 'reject', body);
  }
  cancel(id: number, body: ReasonRequest) {
    return this.change(id, 'cancel', body);
  }
  complete(id: number) {
    return this.change(id, 'complete', null);
  }
  private change(id: number, action: ReservationAction, body: ReasonRequest | null) {
    return this.http.patch<FacilityReservationResponse>(this.base + '/' + id + '/' + action, body);
  }
}
export function citizenReservationError(e: HttpErrorResponse, action: 'create' | 'cancel' | 'list') {
  if (e.status === 401) return 'Your session has expired. Please sign in again.';
  if (e.status === 403) return 'You do not have permission to access this reservation.';
  if (action === 'list') return 'Could not load your reservations. Please try again.';
  if (action === 'cancel') return reservationError(e, action);
  switch (e.status) {
    case 0: return 'Connection lost. Check My reservations before submitting again.';
    case 400: return 'Check the selected time and enter a valid whole number of participants.';
    case 404: return 'This time slot no longer exists. Choose another time.';
    case 409: return 'Reservation conflict. The time may be full, unavailable or already reserved by you. Check My reservations or choose another time.';
    default: return 'Could not confirm your request. Check My reservations before trying again.';
  }
}

export function reservationError(e: HttpErrorResponse, action: ReservationAction) {
  switch (e.status) {
    case 0:
      return 'Connection lost. Refresh to check whether the change was saved.';
    case 400:
      return action === 'reject' || action === 'cancel'
        ? 'Enter a nonblank reason of at most 1,000 characters.'
        : 'The request was invalid. Check the reservation and try again.';
    case 401:
    case 403:
      return 'Staff access is required. Check your sign-in.';
    case 404:
      return 'This reservation no longer exists.';
    case 409:
      return (
        'Reservation conflict. ' +
        {
          approve:
            'Approval requires a pending reservation at an active facility before the slot starts.',
          reject: 'Only pending reservations can be rejected.',
          cancel: 'Only pending or approved reservations can be cancelled before the slot starts.',
          complete: 'Only an approved reservation whose slot has ended can be completed.',
        }[action]
      );
    default:
      return 'The reservation could not be updated. Please try again.';
  }
}
