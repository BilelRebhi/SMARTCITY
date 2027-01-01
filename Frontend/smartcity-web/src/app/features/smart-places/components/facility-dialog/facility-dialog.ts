import { Component, ElementRef, viewChild, input, output, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, map } from 'rxjs';
import { FacilityForm } from '../facility-form/facility-form';
import { FacilityService } from '../../services/facility.service';
import { facilityError } from '../../services/facility-error';
import {
  FacilityAction,
  PublicFacilityResponse,
  FacilityStatus,
  statuses,
  label,
} from '../../models/facility.model';
@Component({
  selector: 'sp-facility-dialog',
  standalone: true,
  imports: [FacilityForm, FormsModule],
  templateUrl: './facility-dialog.html',
  styleUrl: './facility-dialog.css',
})
export class FacilityDialog {
  action = input.required<FacilityAction>();
  dismissed = output<void>();
  saved = output<PublicFacilityResponse>();
  private api = inject(FacilityService);
  private dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private form = viewChild(FacilityForm);
  statuses = statuses;
  label = label;
  status = signal<FacilityStatus>('ACTIVE');
  saving = signal(false);
  error = signal('');
  ngOnInit() {
    this.status.set(this.action().place?.status ?? 'ACTIVE');
  }
  ngAfterViewInit() {
    this.dialog().nativeElement.showModal();
  }
  cancel(event?: Event) {
    event?.preventDefault();
    if (!this.saving() && !this.form()?.saving()) this.dismissed.emit();
  }
  submit() {
    const { kind, place } = this.action();
    if (!place || this.saving() || kind === 'edit') return;
    this.error.set('');
    this.saving.set(true);
    const request =
      kind === 'deactivate'
        ? this.api
            .deactivate(place.id)
            .pipe(map((): PublicFacilityResponse => ({ ...place, status: 'INACTIVE' })))
        : this.api.updateStatus(place.id, this.status());
    request.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: (p) => this.saved.emit(p),
      error: (e) => this.error.set(facilityError(e)),
    });
  }
}
