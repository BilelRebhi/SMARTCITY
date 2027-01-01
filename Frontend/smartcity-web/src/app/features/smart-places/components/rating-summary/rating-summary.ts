import { Component, input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RatingResponse } from '../../models/review.model';
import { StarRating } from '../star-rating/star-rating';
@Component({
  selector: 'sp-rating-summary',
  standalone: true,
  imports: [StarRating, DecimalPipe],
  templateUrl: './rating-summary.html',
  styleUrl: './rating-summary.css',
})
export class RatingSummary {
  summary = input.required<RatingResponse>();
}
