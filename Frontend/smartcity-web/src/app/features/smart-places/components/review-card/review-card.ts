import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { PublicReview } from '../../models/review.model';
import { StarRating } from '../star-rating/star-rating';
@Component({
  selector: 'sp-review-card',
  standalone: true,
  imports: [DatePipe, StarRating],
  templateUrl: './review-card.html',
  styleUrl: './review-card.css',
})
export class ReviewCard {
  review = input.required<PublicReview>();
}
