import { Component, Input } from '@angular/core';

export interface ChartSlice {
  label: string;
  value: number;
  color: string;
}

/** Tiny interactive donut/bar chart (pure SVG, hover tooltips via title). */
@Component({
  selector: 'ui-mini-chart',
  template: `
    @if (total > 0) {
      <div class="chart-wrap">
        <svg viewBox="0 0 120 120" class="donut" role="img" [attr.aria-label]="ariaLabel">
          @for (arc of arcs; track arc.label) {
            <circle [attr.cx]="60" [attr.cy]="60" [attr.r]="44" fill="none"
                    [attr.stroke]="arc.color" [attr.stroke-width]="hovered === arc.label ? 22 : 16"
                    [attr.stroke-dasharray]="arc.dash" [attr.stroke-dashoffset]="arc.offset"
                    transform="rotate(-90 60 60)" class="arc"
                    (mouseenter)="hovered = arc.label" (mouseleave)="hovered = ''">
              <title>{{ arc.label }}: {{ arc.value }} ({{ arc.pct }}%)</title>
            </circle>
          }
        </svg>
        <div class="chart-center">
          @if (hovered) {
            <b>{{ hovered }}</b><span>{{ hoveredValue }} · {{ hoveredPct }}%</span>
          } @else {
            <b>{{ total }}</b><span>incidents</span>
          }
        </div>
        <ul class="chart-legend">
          @for (s of slices; track s.label) {
            <li (mouseenter)="hovered = s.label" (mouseleave)="hovered = ''">
              <i [style.background]="s.color"></i>{{ s.label }} <b>{{ s.value }}</b>
            </li>
          }
        </ul>
      </div>
    } @else {
      <p class="muted">No data yet.</p>
    }
  `,
  styles: [`
    :host { display: block; }
    .chart-wrap { position: relative; display: flex; align-items: center; gap: 1.1rem; flex-wrap: wrap; }
    .donut { width: 150px; height: 150px; flex: none; }
    .arc { transition: stroke-width .2s ease, opacity .2s ease; cursor: pointer; }
    .chart-center { position: absolute; left: 75px; top: 50%; transform: translate(-50%,-50%); text-align: center; pointer-events: none; width: 90px; }
    .chart-center b { display: block; font-size: 1.25rem; color: #073763; line-height: 1.1; }
    .chart-center span { font-size: .72rem; font-weight: 800; color: #5f7f9c; text-transform: uppercase; letter-spacing: .4px; }
    .chart-legend { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: .35rem; }
    .chart-legend li { display: flex; align-items: center; gap: .5rem; font-size: .85rem; font-weight: 700; color: #41678a; cursor: default; }
    .chart-legend i { width: 11px; height: 11px; border-radius: 4px; display: inline-block; }
    .chart-legend b { color: #073763; }
  `]
})
export class MiniChart {
  @Input() slices: ChartSlice[] = [];
  @Input() ariaLabel = 'Incidents by status';
  hovered = '';

  get total(): number {
    return this.slices.reduce((s, x) => s + (x.value || 0), 0);
  }

  get arcs() {
    const C = 2 * Math.PI * 44;
    let acc = 0;
    return this.slices.filter(s => s.value > 0).map(s => {
      const frac = s.value / this.total;
      const dash = `${Math.max(0, frac * C - 2)} ${C}`;
      const offset = -acc * C;
      acc += frac;
      return { ...s, dash, offset, pct: Math.round(frac * 100) };
    });
  }

  get hoveredValue(): number {
    return this.slices.find(s => s.label === this.hovered)?.value ?? 0;
  }

  get hoveredPct(): number {
    return this.total ? Math.round((this.hoveredValue / this.total) * 100) : 0;
  }
}
