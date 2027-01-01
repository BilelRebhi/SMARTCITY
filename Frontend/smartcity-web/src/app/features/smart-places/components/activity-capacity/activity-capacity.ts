import { Component, input } from '@angular/core';
import { CommunityActivityResponse } from '../../models/activity.model';
@Component({
  selector: 'sp-activity-capacity',
  standalone: true,
  imports: [],
  templateUrl: './activity-capacity.html',
  styleUrl: './activity-capacity.css',
})
export class ActivityCapacity {
  activity = input.required<CommunityActivityResponse>();
  showRemaining = input(true);
}
