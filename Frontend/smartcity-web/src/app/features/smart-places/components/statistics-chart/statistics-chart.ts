import { Component, computed, input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { Bar } from '../../models/statistics.model';

@Component({
  selector: 'sp-statistics-chart',
  standalone: true,
  imports: [DecimalPipe],
  template: `
    <figure class="card">
      <figcaption>{{ title() }}</figcaption>
      <small>{{ description() }}</small>
      <div class="bars">
        @for (bar of bars(); track $index) {
          <div class="item">
            <div class="legend">
              <span>{{ bar.name }}</span>
              <strong>{{ bar.value | number:'1.0-2' }}</strong>
              @if (bar.note) { <small>{{ bar.note }}</small> }
            </div>
            <div class="track" aria-hidden="true"><div [style.width.%]="100 * bar.value / scale()"></div></div>
          </div>
        } @empty { <p>No matching records.</p> }
      </div>
    </figure>
  `,
  styles: [`
    :host { min-width: 0; }
    figure { height: 100%; margin: 0; }
    figcaption { font-size: 1.1rem; font-weight: 700; }
    .bars { max-height: 22rem; overflow-y: auto; margin-top: 1rem; }
    .item { margin: .7rem 0; }
    .legend { display: flex; gap: .6rem; align-items: baseline; }
    span { flex: 1; overflow-wrap: anywhere; }
    span::first-letter { text-transform: uppercase; }
    strong { font-variant-numeric: tabular-nums; }
    .track, .track div { height: .55rem; border-radius: 1rem; }
    .track { background: var(--bg); margin-top: .3rem; }
    .track div { background: var(--primary); }
    :host([accent]) .track div { background: #b76c00; }
    small, p { color: var(--muted); }
  `],
})
export class StatisticsChart {
  title = input.required<string>();
  description = input('');
  bars = input.required<Bar[]>();
  maximum = input<number>();
  scale = computed(() => this.maximum() ?? this.bars().reduce((n, b) => Math.max(n, b.value), 1));
}
