import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { AccessiblePlace, AccessibilityFeedback, AccessibilityFeedbackRequest } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-places',
  imports: [FormsModule],
  templateUrl: './citizen-places.html',
  styleUrls: ['./citizen-places.css', '../../shared/mobility-shared.css']
})
export class CitizenPlaces implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly places      = signal<AccessiblePlace[]>([]);
  readonly feedbacks   = signal<AccessibilityFeedback[]>([]);
  readonly loading     = signal(true);
  readonly error       = signal<string | null>(null);
  readonly success     = signal<string | null>(null);

  filterType = '';
  selectedPlaceId: number | null = null;
  selectedPlaceName = '';
  showFeedbackForm = false;

  readonly TYPES = ['WHEELCHAIR', 'VISUAL', 'HEARING', 'COGNITIVE', 'GENERAL'];
  feedbackForm: AccessibilityFeedbackRequest = { comment: '', rating: 5, accessiblePlaceId: 0 };

  ngOnInit(): void {
    this.svc.getPlaces().subscribe({
      next: d => { this.places.set(d); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  filtered(): AccessiblePlace[] {
    return this.filterType ? this.places().filter(p => p.accessibilityType === this.filterType) : this.places();
  }

  selectPlace(place: AccessiblePlace): void {
    this.selectedPlaceId = place.id;
    this.selectedPlaceName = place.name;
    this.feedbackForm.accessiblePlaceId = place.id;
    this.showFeedbackForm = false;
    this.svc.getFeedbacks(place.id).subscribe({ next: f => this.feedbacks.set(f) });
  }

  submitFeedback(): void {
    this.svc.createFeedback(this.feedbackForm).subscribe({
      next: () => {
        this.showFeedbackForm = false;
        this.success.set('Thank you for your feedback!');
        setTimeout(() => this.success.set(null), 3000);
        this.svc.getFeedbacks(this.feedbackForm.accessiblePlaceId).subscribe({ next: f => this.feedbacks.set(f) });
      },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  avgRating(): string {
    const f = this.feedbacks();
    if (!f.length) return '—';
    return (f.reduce((s, x) => s + x.rating, 0) / f.length).toFixed(1);
  }

  stars(r: number): string { return '★'.repeat(r) + '☆'.repeat(5 - r); }
  typeIcon(t: string): string {
    return ({ WHEELCHAIR:'♿', VISUAL:'👁️', HEARING:'👂', COGNITIVE:'🧠', GENERAL:'📍' } as any)[t] ?? '📍';
  }
}
