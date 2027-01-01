import { Component, input, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  PublicReview,
  starLevels,
  StarRating,
  ReviewOrder,
  sortedReviews,
} from '../../models/review.model';
import { ReviewCard } from '../review-card/review-card';
import { LoadState } from '../load-state/load-state';
@Component({
  selector: 'sp-review-list',
  standalone: true,
  imports: [FormsModule, ReviewCard, LoadState],
  templateUrl: './review-list.html',
  styleUrl: './review-list.css',
})
export class ReviewList {
  reviews = input.required<PublicReview[]>();
  stars = signal<StarRating | null>(null);
  order = signal<ReviewOrder>('newest');
  levels = starLevels;
  visible = computed(() => sortedReviews(this.reviews(), this.stars(), this.order()));
}
