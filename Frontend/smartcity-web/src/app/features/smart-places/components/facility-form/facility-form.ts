import { Component, inject, signal, input, output } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { finalize } from 'rxjs';
import { AuthService } from '../../../../auth';
import { FacilityService } from '../../services/facility.service';
import { facilityError } from '../../services/facility-error';
import {
  types,
  label,
  PublicFacilityRequest,
  PublicFacilityResponse,
} from '../../models/facility.model';
@Component({
  selector: 'sp-facility-form',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './facility-form.html',
  styleUrl: './facility-form.css',
})
export class FacilityForm {
  private readonly api = inject(FacilityService);
  private readonly auth = inject(AuthService);
  facility = input<PublicFacilityResponse | null>(null);
  saved = output<PublicFacilityResponse>();
  cancelled = output<void>();
  saving = signal(false);
  error = signal('');
  types = types;
  label = label;
  draft: PublicFacilityRequest = { name: '', type: 'LIBRARY', address: '', capacity: 1 };
  ngOnInit() {
    const p = this.facility();
    if (p) {
      const {
        name,
        type,
        address,
        capacity,
        openingHours,
        imageUrl,
        description,
        latitude,
        longitude,
        managerId,
      } = p;
      this.draft = {
        name,
        type,
        address,
        capacity,
        openingHours,
        imageUrl,
        description,
        latitude,
        longitude,
        managerId,
      };
    }
  }
  save(form: NgForm) {
    if (this.saving() || !this.auth.staff()) return;
    this.error.set('');
    form.control.markAllAsTouched();
    if (!form.valid || !Number.isInteger(this.draft.capacity)) return;
    const p = this.facility();
    const body = {
      ...this.draft,
      name: this.draft.name.trim(),
      address: this.draft.address.trim(),
      managerId: p ? p.managerId : this.auth.subject,
    };
    this.saving.set(true);
    const request = p ? this.api.update(p.id, body) : this.api.create(body);
    request.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: (result) => this.saved.emit(result),
      error: (e) => this.error.set(facilityError(e)),
    });
  }
}
