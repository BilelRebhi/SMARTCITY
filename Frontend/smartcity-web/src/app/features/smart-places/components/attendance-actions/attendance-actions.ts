import { Component, input, output, computed } from '@angular/core';
import { CommunityActivityResponse } from '../../models/activity.model';
import {
  RegistrationRow,
  RegistrationSelection,
  registrationLabels,
  registrationActions,
} from '../../models/registration.model';
@Component({
  selector: 'sp-attendance-actions',
  standalone: true,
  imports: [],
  templateUrl: './attendance-actions.html',
  styleUrl: './attendance-actions.css',
})
export class AttendanceActions {
  row = input.required<RegistrationRow>();
  activity = input.required<CommunityActivityResponse>();
  now = input.required<number>();
  selected = output<RegistrationSelection>();
  labels = registrationLabels;
  actions = computed(() => registrationActions(this.row(), this.activity(), this.now()));
}
