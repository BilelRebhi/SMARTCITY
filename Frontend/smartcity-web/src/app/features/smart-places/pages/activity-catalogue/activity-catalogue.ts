import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../auth';
import { UpcomingActivities } from '../../components/upcoming-activities/upcoming-activities';
@Component({
  selector: 'sp-activity-catalogue',
  standalone: true,
  imports: [RouterLink, UpcomingActivities],
  templateUrl: './activity-catalogue.html',
  styleUrl: './activity-catalogue.css',
})
export class ActivityCatalogue {
  auth = inject(AuthService);
}
