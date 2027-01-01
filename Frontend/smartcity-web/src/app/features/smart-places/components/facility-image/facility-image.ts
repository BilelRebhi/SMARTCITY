import { Component, input, signal } from '@angular/core';
@Component({
  selector: 'sp-facility-image',
  standalone: true,
  imports: [],
  templateUrl: './facility-image.html',
  styleUrl: './facility-image.css',
})
export class FacilityImage {
  url = input.required<string | null>();
  failed = signal<string | null>(null);
}
