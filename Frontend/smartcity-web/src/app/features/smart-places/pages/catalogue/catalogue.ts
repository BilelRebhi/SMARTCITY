import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FacilityList } from '../../services/facility-list';
import { ReviewService } from '../../services/review.service';
import { LoadState } from '../../components/load-state/load-state';
import { AuthService } from '../../../../auth';
import { clearFilters } from '../../models/facility.model';
import { FacilityCard } from '../../components/facility-card/facility-card';
import { FacilityForm } from '../../components/facility-form/facility-form';
import { SearchFilters } from '../../components/search-filters/search-filters';
import { UpcomingActivities } from '../../components/upcoming-activities/upcoming-activities';
@Component({
  selector: 'sp-catalogue',
  standalone: true,
  imports: [LoadState, FacilityCard, FacilityForm, SearchFilters, UpcomingActivities, RouterLink],
  templateUrl: './catalogue.html',
  styleUrl: './catalogue.css',
})
export class Catalogue {
  auth = inject(AuthService);
  private readonly reviews = inject(ReviewService);
  refresh() {
    this.reviews.clearRatings();
    this.places.reload();
  }
  readonly list = new FacilityList();
  readonly filters = this.list.filters;
  readonly places = this.list.places;
  readonly filtered = this.list.filtered;
  adding = signal(false);
  saved = signal(false);
  created() {
    this.adding.set(false);
    this.saved.set(true);
    this.filters.set(clearFilters);
    this.places.reload();
  }
}
