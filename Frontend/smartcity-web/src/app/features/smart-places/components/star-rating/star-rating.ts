import { Component, input, output } from '@angular/core';
import { DecimalPipe } from '@angular/common';
@Component({
  selector: 'sp-star-rating',
  standalone: true,
  imports: [DecimalPipe],
  templateUrl: './star-rating.html',
  styleUrl: './star-rating.css',
})
export class StarRating {
  rating = input.required<number>();
  interactive = input(false);
  disabled = input(false);
  chosen = output<number>();
  stars = [0, 1, 2, 3, 4];
  fill(index: number) {
    return Math.min(100, Math.max(0, (this.rating() - index) * 100));
  }
}
