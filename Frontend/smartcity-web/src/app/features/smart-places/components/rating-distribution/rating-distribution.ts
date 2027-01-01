import { Component, input, computed } from '@angular/core';
import { PublicReview, starLevels } from '../../models/review.model';
@Component({
  selector: 'sp-rating-distribution',
  standalone: true,
  imports: [],
  templateUrl: './rating-distribution.html',
  styleUrl: './rating-distribution.css',
})
export class RatingDistribution {
  reviews = input.required<PublicReview[]>();
  distribution = computed(() => {
    const counts = [0, 0, 0, 0, 0, 0];
    for (const review of this.reviews()) counts[review.rating]++;
    return starLevels.map((stars) => ({ stars, count: counts[stars] }));
  });
}
