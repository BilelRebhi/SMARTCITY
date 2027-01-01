import { Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  FacilityAction,
  clearFilters,
  PublicFacilityResponse,
  label,
} from '../../models/facility.model';
import { FacilityList } from '../../services/facility-list';
import { SearchFilters } from '../../components/search-filters/search-filters';
import { FacilityImage } from '../../components/facility-image/facility-image';
import { LoadState } from '../../components/load-state/load-state';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { FacilityDialog } from '../../components/facility-dialog/facility-dialog';
@Component({
  selector: 'sp-facility-management',
  standalone: true,
  imports: [RouterLink, SearchFilters, FacilityImage, LoadState, StatusBadge, FacilityDialog],
  templateUrl: './facility-management.html',
  styleUrl: './facility-management.css',
})
export class FacilityManagement {
  readonly list = new FacilityList();
  readonly places = this.list.places;
  readonly action = signal<FacilityAction | null>(null);
  readonly notice = signal('');
  readonly label = label;
  open(action: FacilityAction) {
    this.notice.set('');
    this.action.set(action);
  }
  saved(place: PublicFacilityResponse) {
    const kind = this.action()?.kind;
    this.action.set(null);
    if (kind === 'create') {
      this.list.filters.set(clearFilters);
      this.places.value.update((rows) => [place, ...rows]);
    } else {
      this.places.value.update((rows) => rows.map((row) => (row.id === place.id ? place : row)));
    }
    const message =
      kind === 'create'
        ? 'created'
        : kind === 'edit'
          ? 'updated'
          : kind === 'deactivate'
            ? 'deactivated'
            : 'status changed to ' + label(place.status);
    this.notice.set(place.name + ' — ' + message + '.');
  }
}
