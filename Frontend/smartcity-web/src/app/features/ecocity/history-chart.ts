import { Measurement } from './shared/models/measurement.model';
import { ThresholdDirection } from './shared/models/enums.model';

/** SVG coordinate system of the history chart (the SVG scales to its container width). */
export const CHART = { width: 640, height: 220, left: 48, right: 16, top: 16, bottom: 28 } as const;

export interface ChartPoint {
  x: number;
  y: number;
  value: number;
  time: string;
}

export interface HistoryView {
  title: string;
  unit: string;
  count: number;
  min: number | null;
  max: number | null;
  average: number | null;
  breaches: number;
  limit: number | null;
  direction: ThresholdDirection;
  limitY: number | null;
  points: ChartPoint[];
  path: string;
  yTicks: { y: number; label: string }[];
  startLabel: string;
  endLabel: string;
  /** The 10 newest readings, for the table view under the chart. */
  newest: Measurement[];
}

/** MS4 sends LocalDateTime with up to 7 fraction digits; browsers only parse 3. */
export function parseLocalDateTime(value: string | undefined): number {
  return value ? new Date(value.replace(/(\.\d{3})\d+/, '$1')).getTime() : NaN;
}

/** Local date-time without zone, as MS4 expects: yyyy-MM-ddTHH:mm:ss. */
export function toLocalDateTime(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
    + `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

export function buildHistoryView(readings: Measurement[], title: string, unit: string,
                                 limit: number | null, direction: ThresholdDirection): HistoryView {
  const valid = readings
    .map(reading => ({ reading, t: parseLocalDateTime(reading.recordedAt) }))
    .filter(entry => Number.isFinite(entry.t))
    .sort((a, b) => a.t - b.t);
  const values = valid.map(entry => entry.reading.value);
  const count = values.length;
  const round = (n: number) => Math.round(n * 10) / 10;
  const breaches = limit === null ? 0 : values.filter(v =>
    direction === ThresholdDirection.BELOW ? v < limit : v > limit).length;

  const plotWidth = CHART.width - CHART.left - CHART.right;
  const plotHeight = CHART.height - CHART.top - CHART.bottom;
  const yMax = niceCeil(Math.max(...values, limit ?? 0, 1) * 1.1);
  const step = niceStep(yMax / 4);
  const y = (v: number) => CHART.top + plotHeight * (1 - v / yMax);
  const t0 = valid[0]?.t ?? 0;
  const t1 = valid[count - 1]?.t ?? 1;
  const x = (t: number) => CHART.left + (t1 === t0 ? plotWidth / 2 : plotWidth * (t - t0) / (t1 - t0));

  const points = downsample(valid.map(entry => ({
    x: x(entry.t),
    y: y(entry.reading.value),
    value: round(entry.reading.value),
    time: formatTime(entry.t)
  })), plotWidth);

  const yTicks: { y: number; label: string }[] = [];
  for (let v = 0; v <= yMax + step / 1000; v += step) {
    yTicks.push({ y: y(v), label: String(round(v)) });
  }

  return {
    title,
    unit,
    count,
    min: count ? round(Math.min(...values)) : null,
    max: count ? round(Math.max(...values)) : null,
    average: count ? round(values.reduce((sum, v) => sum + v, 0) / count) : null,
    breaches,
    limit,
    direction,
    limitY: limit === null ? null : y(limit),
    points,
    path: points.map((p, i) => `${i ? 'L' : 'M'}${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(''),
    yTicks,
    startLabel: count ? formatTime(t0) : '',
    endLabel: count ? formatTime(t1) : '',
    newest: valid.slice(-10).reverse().map(entry => entry.reading)
  };
}

/** Index of the point closest to an x position (points are sorted by x). */
export function nearestPointIndex(points: ChartPoint[], x: number): number | null {
  if (!points.length) return null;
  let low = 0;
  let high = points.length - 1;
  while (low < high) {
    const mid = (low + high) >> 1;
    if (points[mid].x < x) low = mid + 1; else high = mid;
  }
  return low > 0 && x - points[low - 1].x < points[low].x - x ? low - 1 : low;
}

/** Keeps the lowest and the highest value of each pixel column, so peaks survive on long periods. */
function downsample(points: ChartPoint[], columns: number): ChartPoint[] {
  if (points.length <= columns * 2) return points;
  const kept: ChartPoint[] = [];
  let bucket: ChartPoint[] = [];
  let column = Math.floor(points[0].x);
  const flush = () => {
    if (!bucket.length) return;
    const low = bucket.reduce((a, b) => (b.value < a.value ? b : a));
    const high = bucket.reduce((a, b) => (b.value > a.value ? b : a));
    kept.push(...(low === high ? [low] : low.x <= high.x ? [low, high] : [high, low]));
    bucket = [];
  };
  for (const point of points) {
    if (Math.floor(point.x) !== column) {
      flush();
      column = Math.floor(point.x);
    }
    bucket.push(point);
  }
  flush();
  return kept;
}

function niceStep(rough: number): number {
  const power = 10 ** Math.floor(Math.log10(rough));
  const fraction = rough / power;
  const nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 2.5 ? 2.5 : fraction <= 5 ? 5 : 10;
  return nice * power;
}

function niceCeil(value: number): number {
  const step = niceStep(value / 4);
  return Math.ceil(value / step) * step;
}

function formatTime(t: number): string {
  const date = new Date(t);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
