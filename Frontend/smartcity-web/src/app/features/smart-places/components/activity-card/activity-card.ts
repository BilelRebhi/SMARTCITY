import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CommunityActivityResponse, duration } from '../../models/activity.model';
import { FacilityImage } from '../facility-image/facility-image';
import { ActivityCapacity } from '../activity-capacity/activity-capacity';
@Component({
  selector: 'sp-activity-card',
  standalone: true,
  imports: [DatePipe, RouterLink, FacilityImage, ActivityCapacity],
  templateUrl: './activity-card.html',
  styleUrl: './activity-card.css',
})
export class ActivityCard {
  activity = input.required<CommunityActivityResponse>();
  duration = duration;
}
