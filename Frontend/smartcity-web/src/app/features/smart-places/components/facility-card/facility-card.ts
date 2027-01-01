import { Component, input, signal } from '@angular/core';
import { PublicFacilityResponse, label } from '../../models/facility.model';
import { FacilityImage } from '../facility-image/facility-image';
import { StatusBadge } from '../status-badge/status-badge';
import { AvailableTimes } from '../available-times/available-times';
import { RouterLink } from '@angular/router';
import { FacilityRating } from '../facility-rating/facility-rating';
@Component({
  selector: 'sp-facility-card',
  standalone: true,
  imports: [RouterLink, FacilityImage, StatusBadge, AvailableTimes, FacilityRating],
  templateUrl: './facility-card.html',
  styleUrl: './facility-card.css',
})
export class FacilityCard {
  facility = input.required<PublicFacilityResponse>();
  expanded = signal(false);
  label = label;
}
