import type { TrafficCondition, MobilityRoute, RoadSegment } from '../../models/mobility.model';

export function latest(data: TrafficCondition[]) {
  const byRoad = new Map<number, TrafficCondition>();
  for (const t of data) {
    const old = byRoad.get(t.roadSegmentId);
    if (!old || Date.parse(t.updatedAt) >= Date.parse(old.updatedAt)) byRoad.set(t.roadSegmentId,t);
  }
  return [...byRoad.values()];
}


export function disruptions(roads: RoadSegment[], traffic: TrafficCondition[]) {
  const jams = new Set(latest(traffic)
    .filter(t => ['HIGH', 'SEVERE'].includes(t.congestionLevel))
    .map(t => t.roadSegmentId));
  return roads.filter(r => r.status !== 'OPEN' || jams.has(r.id));
}

export const normalize = (name: string) => name.trim().toLowerCase();

export function recommendations(routes: MobilityRoute[], alerts: RoadSegment[], inclusive: boolean, from: string, to: string) {
  const avoid = new Set(alerts.map(r => r.id));
  return routes.filter(r =>
    normalize(r.origin) === normalize(from) && normalize(r.destination) === normalize(to) &&
    (!inclusive || r.destinationAccessibilityType?.trim().toUpperCase() === 'WHEELCHAIR') &&
    r.roadSegments.length && r.roadSegments.every(s => s.status === 'OPEN' && !avoid.has(s.id))
  ).sort((a,b) => a.distanceKm - b.distanceKm);
}
