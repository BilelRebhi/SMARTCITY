import { Component, input } from '@angular/core';
import { DecimalPipe } from '@angular/common';

@Component({
  selector: 'sp-statistics-kpi',
  standalone: true,
  imports: [DecimalPipe],
  template: `
    <div class="card">
      <span>{{ title() }}</span>
      <strong>{{ value() === null ? 'N/A' : (value() | number:'1.0-2') + suffix() }}</strong>
      <small><ng-content /></small>
    </div>
  `,
  styles: [`
    .card { display: grid; align-content: start; gap: .5rem; height: 100%; margin: 0; }
    strong { font-size: clamp(1.6rem, 3vw, 2.25rem); color: var(--primary-dark); }
    span { font-weight: 600; }
    small { color: var(--muted); }
  `],
})
export class StatisticsKpi {
  title = input.required<string>();
  value = input.required<number | null>();
  suffix = input('');
}
