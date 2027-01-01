import { Component, computed, input, output } from '@angular/core';
import {
  CommunityActivityResponse,
  allowedTargets,
  activityLabels,
  ActivityChange,
} from '../../models/activity.model';
import { PublicFacilityResponse } from '../../models/facility.model';
@Component({
  selector: 'sp-activity-actions',
  standalone: true,
  imports: [],
  templateUrl: './activity-actions.html',
  styleUrl: './activity-actions.css',
})
export class ActivityActions {
  activity = input.required<CommunityActivityResponse>();
  facility = input<PublicFacilityResponse>();
  now = input.required<number>();
  selected = output<ActivityChange>();
  labels = activityLabels;
  targets = computed(() => allowedTargets(this.activity(), this.facility(), this.now()));
}
