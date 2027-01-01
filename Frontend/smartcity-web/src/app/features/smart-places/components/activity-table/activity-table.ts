import { Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ActivityChange, CommunityActivityResponse } from '../../models/activity.model';
import { PublicFacilityResponse } from '../../models/facility.model';
import { ActivityActions } from '../activity-actions/activity-actions';
import { ActivityCapacity } from '../activity-capacity/activity-capacity';
import { StatusBadge } from '../status-badge/status-badge';
import { activityClock } from '../../services/activity-clock';
@Component({
  selector: 'sp-activity-table',
  standalone: true,
  imports: [DatePipe, RouterLink, ActivityActions, ActivityCapacity, StatusBadge],
  templateUrl: './activity-table.html',
  styleUrl: './activity-table.css',
})
export class ActivityTable {
  activities = input.required<CommunityActivityResponse[]>();
  facilities = input.required<Map<number, PublicFacilityResponse>>();
  editing = output<CommunityActivityResponse>();
  formOpen = input(false);
  selected = output<ActivityChange>();
  now = activityClock();
}
