import { Component, inject, input, computed, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../../../auth';
import { ReviewEditor, ReviewChange } from '../review-editor/review-editor';
import { ReviewService, reviewError } from '../../services/review.service';
import { LoadState } from '../load-state/load-state';
import { ReviewList } from '../review-list/review-list';
import { RatingSummary } from '../rating-summary/rating-summary';
import { RatingDistribution } from '../rating-distribution/rating-distribution';
@Component({
  selector: 'sp-facility-reviews',
  standalone: true,
  imports: [ReviewEditor, LoadState, RatingSummary, RatingDistribution, ReviewList],
  templateUrl: './facility-reviews.html',
  styleUrl: './facility-reviews.css',
})
export class FacilityReviews {
  facilityId = input.required<number>();
  private api = inject(ReviewService);
  private auth = inject(AuthService);
  citizen = computed(() => this.auth.roles().includes('CITIZEN'));
  feedback = signal<ReviewChange | null>(null);
  eligibility = rxResource({
    params: () => this.citizen() ? this.facilityId() : undefined,
    stream: ({ params }) => this.api.eligibility(params),
  });
  errorMessage() {
    return reviewError(this.eligibility.error() as HttpErrorResponse);
  }
  own = computed(() => {
    if (!this.eligibility.hasValue() || !this.reviews.hasValue()) return undefined;
    const id = this.eligibility.value().reviewId;
    return this.reviews.value().rows.find(row => row.id === id);
  });
  refresh(result: ReviewChange | null = null) {
    this.feedback.set(result);
    this.reviews.reload();
    this.eligibility.reload();
  }
  reviews = rxResource({
    params: () => this.facilityId(),
    stream: ({ params }) => this.api.byFacility(params),
  });
}
