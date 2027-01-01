import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { map, Observable, throwError } from 'rxjs';
import { AuthService } from '../../../auth';
import {
  ActivityRegistrationResponse,
  RegistrationRow,
  RegistrationAction,
} from '../models/registration.model';

@Injectable({ providedIn: 'root' })
export class RegistrationService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/smartPlaces/registrations';
  private readonly auth = inject(AuthService);

  mine(): Observable<ActivityRegistrationResponse[]> {
    const subject = this.auth.subject;
    if (!subject || subject === '.' || subject === '..') {
      return throwError(() => new HttpErrorResponse({ status: 401 }));
    }
    return this.http.get<ActivityRegistrationResponse[]>(this.base + '/citizen/' + encodeURIComponent(subject))
      .pipe(map(rows => rows.filter(r => r.citizenId === subject && this.auth.subject === subject)));
  }

  register(activityId: number) {
    return this.http.post<ActivityRegistrationResponse>(this.base, { activityId });
  }

  remaining(activityId: number) {
    return this.http.get<number>(this.base + '/activity/' + activityId + '/remaining');
  }

  byActivity(id: number) {
    return this.http
      .get<ActivityRegistrationResponse[]>(this.base + '/activity/' + id)
      .pipe(map((rows) => rows.map(({ citizenId, ...row }): RegistrationRow => row)));
  }
  cancel(id: number) {
    return this.http.patch<ActivityRegistrationResponse>(this.base + '/' + id + '/cancel', null);
  }
  markAttendance(id: number, attended: boolean) {
    return this.http.patch<ActivityRegistrationResponse>(
      this.base + '/' + id + '/attendance',
      null,
      { params: { attended } },
    );
  }
}

export function citizenRegistrationError(e: HttpErrorResponse) {
  switch (e.status) {
    case 0: return 'Connection lost. Check My activity registrations before trying again.';
    case 400: return 'Invalid activity request. Refresh the activity and try again.';
    case 401: return 'Please sign in again to access your registrations.';
    case 403: return 'You do not have permission to manage this registration.';
    case 404: return 'This activity or registration is no longer available.';
    case 409: return 'Registration conflict. Availability or your registration has changed. Check the latest details.';
    default: return 'Could not confirm the change. Check your registrations before trying again.';
  }
}

export function registrationError(error: HttpErrorResponse, action: RegistrationAction) {
  switch (error.status) {
    case 0:
      return 'Connection lost. Refresh to check whether the change was saved.';
    case 401:
    case 403:
      return 'Staff access is required. Check your sign-in.';
    case 404:
      return 'This registration or activity is no longer available.';
    case 409:
      return (
        'Registration conflict. ' +
        {
          cancel:
            'Only pending or confirmed registrations can be cancelled before the activity starts.',
          attended:
            'Only confirmed participants can be marked attended during an ongoing or completed activity.',
          absent:
            'Only confirmed participants can be marked absent after the activity is completed.',
        }[action]
      );
    default:
      return 'Could not update the registration. Please try again.';
  }
}
