import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {
  FacilityStatus,
  PublicFacilityRequest,
  PublicFacilityResponse,
} from '../models/facility.model';
import { AuthService } from '../../../auth';
@Injectable({ providedIn: 'root' })
export class FacilityService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly base = '/api/smartPlaces/facilities';
  list() {
    return this.http.get<PublicFacilityResponse[]>(
      this.base + (this.auth.staff() ? '' : '/status/ACTIVE'),
    );
  }
  get(id: number) {
    return this.http.get<PublicFacilityResponse>(this.base + '/' + id);
  }
  create(body: PublicFacilityRequest) {
    return this.http.post<PublicFacilityResponse>(this.base, body);
  }
  update(id: number, body: PublicFacilityRequest) {
    return this.http.put<PublicFacilityResponse>(this.base + '/' + id, body);
  }
  updateStatus(id: number, status: FacilityStatus) {
    return this.http.patch<PublicFacilityResponse>(this.base + '/' + id + '/status', null, {
      params: { status },
    });
  }
  deactivate(id: number) {
    return this.http.delete<void>(this.base + '/' + id);
  }
  visible(place: PublicFacilityResponse) {
    return this.auth.staff() || place.status === 'ACTIVE';
  }
}
