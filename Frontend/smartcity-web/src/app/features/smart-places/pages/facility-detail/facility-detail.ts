import { Component, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { activityClock } from '../../services/activity-clock';
import { AuthService } from '../../../../auth';
import { FacilityService } from '../../services/facility.service';
import { LoadState } from '../../components/load-state/load-state';
import { FacilityImage } from '../../components/facility-image/facility-image';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { AvailableTimes } from '../../components/available-times/available-times';
import { FacilityReviews } from '../../components/facility-reviews/facility-reviews';
import { RouterLink } from '@angular/router';
import { label } from '../../models/facility.model';
import { HttpErrorResponse } from '@angular/common/http';
import { throwError } from 'rxjs';
@Component({
  selector: 'sp-facility-detail',
  standalone: true,
  imports: [LoadState, RouterLink, FacilityImage, StatusBadge, AvailableTimes, FacilityReviews],
  templateUrl: './facility-detail.html',
  styleUrl: './facility-detail.css',
})
export class FacilityDetail {
  id = input.required<string>();
  now = activityClock();
  auth = inject(AuthService);
  api = inject(FacilityService);
  label = label;
  place = rxResource({
    params: () => this.id(),
    stream: ({ params }) =>
      /^[1-9]\d*$/.test(params) && Number.isSafeInteger(+params)
        ? this.api.get(+params)
        : throwError(() => new HttpErrorResponse({ status: 404 })),
  });
  missing() {
    const e = this.place.error();
    return e instanceof HttpErrorResponse && e.status === 404;
  }
}
