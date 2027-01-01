import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { tap } from 'rxjs';
import { AuthService } from '../../../../auth';
import { allStatistics, charts, FacilityOption, StatisticsFilters } from '../../models/statistics.model';
import { StatisticsService } from '../../services/statistics.service';
import { LoadState } from '../../components/load-state/load-state';
import { StatisticsKpi } from '../../components/statistics-kpi/statistics-kpi';
import { StatisticsChart } from '../../components/statistics-chart/statistics-chart';

@Component({
  selector: 'sp-statistics',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe, DecimalPipe, LoadState, StatisticsKpi, StatisticsChart],
  templateUrl: './statistics.html',
  styleUrl: './statistics.css',
})
export class Statistics {
  private api = inject(StatisticsService);
  auth = inject(AuthService);
  draft: StatisticsFilters = { ...allStatistics };
  applied = signal<StatisticsFilters>({ ...allStatistics });
  options = signal<FacilityOption[]>([]);
  invalid = signal(false);
  data = rxResource({
    params: () => this.auth.staff() ? this.applied() : undefined,
    stream: ({ params }) => this.api.overview(params).pipe(tap(d => this.options.set(d.facilityOptions))),
  });
  series = computed(() => this.data.hasValue() ? charts(this.data.value()) : null);
  errorMessage() {
    switch ((this.data.error() as HttpErrorResponse)?.status) {
      case 400: return 'Check the dates and selected facility.';
      case 401: case 403: return 'Check your sign-in and staff permissions.';
      case 404: return 'The selected facility is unavailable. Reset filters to see all facilities.';
      default: return 'Could not load statistics. Check your connection and try again.';
    }
  }
  apply() {
    const { from, to } = this.draft;
    this.invalid.set(!!from && !!to && from > to);
    if (!this.invalid()) this.applied.set({ ...this.draft });
  }
  reset() {
    this.draft = { ...allStatistics };
    this.apply();
  }
}
