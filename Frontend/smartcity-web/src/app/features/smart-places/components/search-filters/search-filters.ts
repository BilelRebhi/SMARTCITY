import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { types, statuses, Filters, clearFilters, label } from '../../models/facility.model';
@Component({
  selector: 'sp-search-filters',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './search-filters.html',
  styleUrl: './search-filters.css',
})
export class SearchFilters {
  staff = input.required<boolean>();
  filters = model<Filters>(clearFilters);
  types = types;
  statuses = statuses;
  label = label;
  reset = clearFilters;
  change(update: Partial<Filters>) {
    this.filters.update((f) => ({ ...f, ...update }));
  }
}
