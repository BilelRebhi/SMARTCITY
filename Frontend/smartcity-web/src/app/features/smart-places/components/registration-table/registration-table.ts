import { Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RegistrationRow, RegistrationSelection } from '../../models/registration.model';
import { CommunityActivityResponse } from '../../models/activity.model';
import { StatusBadge } from '../status-badge/status-badge';
import { AttendanceActions } from '../attendance-actions/attendance-actions';
import { activityClock } from '../../services/activity-clock';
@Component({
  selector: 'sp-registration-table',
  standalone: true,
  imports: [DatePipe, StatusBadge, AttendanceActions],
  templateUrl: './registration-table.html',
  styleUrl: './registration-table.css',
})
export class RegistrationTable {
  rows = input.required<RegistrationRow[]>();
  activity = input.required<CommunityActivityResponse>();
  selected = output<RegistrationSelection>();
  now = activityClock();
}
