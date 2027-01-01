import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FacilityReservationResponse } from '../../models/reservation.model';
import { RouterLink } from '@angular/router';
@Component({
  selector: 'sp-reservation-details',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './reservation-details.html',
  styleUrl: './reservation-details.css',
})
export class ReservationDetails {
  personal = input(false);
  reservation = input.required<FacilityReservationResponse>();
}
