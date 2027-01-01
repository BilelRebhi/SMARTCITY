import { buildHistoryView, CHART, nearestPointIndex, parseLocalDateTime, toLocalDateTime } from './history-chart';
import { Indicator, ThresholdDirection } from './shared/models/enums.model';
import { Measurement } from './shared/models/measurement.model';

function reading(minute: number, value: number): Measurement {
  const recordedAt = toLocalDateTime(new Date(2027, 0, 1, 10, minute));
  return { id: minute, stationId: 2, indicator: Indicator.NOISE_DB, value, unit: 'dB', recordedAt };
}

describe('EcoCity history chart', () => {
  it('reads the 7-digit fractions that MS4 sends', () => {
    expect(parseLocalDateTime('2027-01-01T18:08:16.3457168')).toBe(new Date(2027, 0, 1, 18, 8, 16, 345).getTime());
    expect(Number.isNaN(parseLocalDateTime(undefined))).toBe(true);
  });

  it('computes the statistics and counts breaches for a BELOW limit', () => {
    const view = buildHistoryView([reading(2, 42.5), reading(0, 72.5), reading(1, 55)], 'title', 'dB', 50,
      ThresholdDirection.BELOW);

    expect([view.count, view.min, view.average, view.max, view.breaches]).toEqual([3, 42.5, 56.7, 72.5, 1]);
    expect(view.newest.map(r => r.value)).toEqual([42.5, 55, 72.5]);
    expect(view.points.map(p => p.x)).toEqual([...view.points.map(p => p.x)].sort((a, b) => a - b));
    expect(view.points[0].x).toBe(CHART.left);
    expect(view.points[2].x).toBe(CHART.width - CHART.right);
    expect(view.limitY).not.toBeNull();
    expect(view.yTicks[0].label).toBe('0');
  });

  it('keeps every peak when a long period has more readings than pixels', () => {
    const readings = Array.from({ length: 3000 }, (_, i) => reading(i, i === 1234 ? 999 : 40 + (i % 3)));
    const view = buildHistoryView(readings, 'title', 'dB', null, ThresholdDirection.ABOVE);

    expect(view.points.length).toBeLessThan(readings.length);
    expect(Math.max(...view.points.map(p => p.value))).toBe(999);
    expect(view.breaches).toBe(0);
  });

  it('finds the reading closest to the pointer', () => {
    const points = [10, 20, 40].map(x => ({ x, y: 0, value: x, time: '' }));

    expect(nearestPointIndex(points, 0)).toBe(0);
    expect(nearestPointIndex(points, 16)).toBe(1);
    expect(nearestPointIndex(points, 29)).toBe(1);
    expect(nearestPointIndex(points, 31)).toBe(2);
    expect(nearestPointIndex([], 5)).toBeNull();
  });
});
