import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  RegistrationFilter,
  registrationStatuses,
  emptyRegistrationFilter,
} from '../../models/registration.model';
import { label } from '../../models/facility.model';
@Component({
  selector: 'sp-registration-filters',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './registration-filters.html',
  styleUrl: './registration-filters.css',
})
export class RegistrationFilters {
  personal = input(false);
  filters = model<RegistrationFilter>(emptyRegistrationFilter);
  statuses = registrationStatuses;
  label = label;
  reset = emptyRegistrationFilter;
  change(patch: Partial<RegistrationFilter>) {
    this.filters.update((f) => ({ ...f, ...patch }));
  }
}
