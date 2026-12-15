import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { AccessiblePlace, AccessiblePlaceRequest, AccessibilityFeedback, AccessibilityFeedbackRequest } from '../../models/mobility.model';

@Component({
  selector: 'app-places',
  imports: [FormsModule],
  templateUrl: './places.html',
  styleUrls: ['./places.css', '../../shared/mobility-shared.css']
})
export class Places implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly TYPES = ['WHEELCHAIR', 'VISUAL', 'HEARING', 'COGNITIVE', 'GENERAL'];
  readonly places = signal<AccessiblePlace[]>([]);
  readonly feedbacks = signal<AccessibilityFeedback[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterType = '';
  showPlaceForm = false;
  showFeedbackForm = false;
  editingId: number | null = null;
  selectedPlaceId: number | null = null;

  placeForm: AccessiblePlaceRequest = { name: '', accessibilityType: 'GENERAL' };
  feedbackForm: AccessibilityFeedbackRequest = { comment: '', rating: 5, accessiblePlaceId: 0 };

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.svc.getPlaces(this.filterType || undefined).subscribe({
      next: d => { this.places.set(d); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  countType(t: string): number { return this.places().filter(p => p.accessibilityType === t).length; }

  openCreate(): void { this.editingId = null; this.placeForm = { name: '', accessibilityType: 'GENERAL' }; this.showPlaceForm = true; }
  openEdit(p: AccessiblePlace): void { this.editingId = p.id; this.placeForm = { name: p.name, accessibilityType: p.accessibilityType }; this.showPlaceForm = true; }

  savePlace(): void {
    const obs = this.editingId ? this.svc.updatePlace(this.editingId, this.placeForm) : this.svc.createPlace(this.placeForm);
    obs.subscribe({ next: () => { this.showPlaceForm = false; this.flash('Saved.'); this.load(); }, error: err => this.error.set(MobilityService.errorMessage(err)) });
  }

  deletePlace(id: number): void {
    if (!confirm('Delete this place?')) return;
    this.svc.deletePlace(id).subscribe({ next: () => { this.flash('Deleted.'); this.load(); }, error: err => this.error.set(MobilityService.errorMessage(err)) });
  }

  viewFeedbacks(place: AccessiblePlace): void {
    this.selectedPlaceId = place.id;
    this.feedbackForm.accessiblePlaceId = place.id;
    this.showFeedbackForm = false;
    this.svc.getFeedbacks(place.id).subscribe({ next: f => this.feedbacks.set(f) });
  }

  saveFeedback(): void {
    this.svc.createFeedback(this.feedbackForm).subscribe({
      next: () => {
        this.showFeedbackForm = false;
        this.flash('Feedback submitted.');
        this.svc.getFeedbacks(this.feedbackForm.accessiblePlaceId).subscribe({ next: f => this.feedbacks.set(f) });
      },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  deleteFeedback(id: number): void {
    this.svc.deleteFeedback(id).subscribe({
      next: () => this.svc.getFeedbacks(this.selectedPlaceId!).subscribe({ next: f => this.feedbacks.set(f) }),
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  stars(r: number): string { return '★'.repeat(r) + '☆'.repeat(5 - r); }
  private flash(msg: string): void { this.success.set(msg); setTimeout(() => this.success.set(null), 3000); }
}
