import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  ActivityTarget,
  CommunityActivityRequest,
  CommunityActivityResponse,
} from '../models/activity.model';
@Injectable({ providedIn: 'root' })
export class ActivityService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/smartPlaces/activities';
  upcoming() {
    return this.http.get<CommunityActivityResponse[]>(this.base + '/upcoming');
  }
  list() {
    return this.http.get<CommunityActivityResponse[]>(this.base);
  }
  get(id: number) {
    return this.http.get<CommunityActivityResponse>(this.base + '/' + id);
  }
  create(body: CommunityActivityRequest) {
    return this.http.post<CommunityActivityResponse>(this.base, body);
  }
  update(id: number, body: CommunityActivityRequest) {
    return this.http.put<CommunityActivityResponse>(this.base + '/' + id, body);
  }
  changeStatus(id: number, status: ActivityTarget) {
    return this.http.patch<CommunityActivityResponse>(this.base + '/' + id + '/status', null, {
      params: { status },
    });
  }
}

export function activityError(e: HttpErrorResponse, target?: ActivityTarget) {
  switch (e.status) {
    case 0:
      return 'Connection lost. Refresh to check whether the change was saved.';
    case 400:
      return 'Check the activity dates, capacity and required fields.';
    case 401:
    case 403:
      return 'Check your sign-in and staff permissions.';
    case 404:
      return 'The activity or hosting facility could not be found. Refresh the list.';
    case 409: {
      if (target)
        return (
          'Activity conflict. ' +
          {
            PUBLISHED:
              'Only future drafts at an active facility with enough capacity can be published.',
            ONGOING: 'A published activity can only start during its scheduled time.',
            COMPLETED: 'A published or ongoing activity can only be completed after it ends.',
            CANCELLED: 'This activity can no longer be cancelled.',
          }[target]
        );
      switch (e.error?.message ?? e.error?.detail ?? e.error) {
        case 'Only draft or published activities can be edited.':
        case 'Capacity cannot be lower than the active registration count.':
        case 'Active registrations prevent changing the facility or schedule.':
        case 'The hosting facility changed. Refresh and try again.':
          return String(e.error?.message ?? e.error?.detail ?? e.error);
        case 'Activity overlaps an existing booking slot':
          return 'An availability slot conflicts with this time. Choose a different interval.';
        case 'Another activity is scheduled at this time':
          return 'Another activity is scheduled at this time. Choose a different interval.';
        case 'Facility is not active':
          return 'The hosting facility is no longer active. Select another facility.';
        case 'Activity exceeds facility capacity':
          return 'The activity exceeds the current facility capacity.';
        default:
          return 'Schedule conflict. Check facility availability, capacity and overlapping slots or activities.';
      }
    }
    default:
      return 'Could not save the activity. Please try again.';
  }
}
