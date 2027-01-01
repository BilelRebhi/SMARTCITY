import { inject, signal, computed } from '@angular/core';
import { FacilityService } from './facility.service';
import { ListState } from './list-state';
import { clearFilters } from '../models/facility.model';
export class FacilityList {
  private readonly api = inject(FacilityService);
  readonly filters = signal(clearFilters);
  readonly places = new ListState(() => this.api.list());
  readonly filtered = computed(() => {
    const { name, type, status } = this.filters();
    const query = name.trim().toLowerCase();
    return this.places
      .value()
      .filter(
        (p) =>
          this.api.visible(p) &&
          (!type || p.type === type) &&
          (!status || p.status === status) &&
          p.name.toLowerCase().includes(query),
      );
  });
}
