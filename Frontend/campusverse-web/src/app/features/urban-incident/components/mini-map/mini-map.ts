import { Component, EventEmitter, Input, Output } from '@angular/core';

import { Incident } from '../../models/urban-incident.model';
import { UiIcon } from '../ui-icon/ui-icon';

const STATUS_COLORS: Record<string, string> = {
  REPORTED: '#ff7a45', UNDER_REVIEW: '#e8a100', ACCEPTED: '#00a8e8', REJECTED: '#ff5d73',
  ASSIGNED: '#7c5cff', IN_PROGRESS: '#0a7dcc', RESOLVED: '#1fbf8f', VERIFIED: '#0d9d6c',
  CLOSED: '#7d94a8', CANCELLED: '#7d94a8'
};

/** Bounds of the stylised Tunis map used to position pins. */
export const MAP_BOUNDS = { minLat: 36.74, maxLat: 36.88, minLng: 10.10, maxLng: 10.26 };

/**
 * Stylised live city map.
 * - Display mode: pulsing pins per incident (click -> incidentSelected).
 * - Clickable mode (citizen report): clicking the map drops a red pin and emits pinPicked.
 */
@Component({
  selector: 'ui-mini-map',
  imports: [UiIcon],
  templateUrl: './mini-map.html',
  styleUrl: './mini-map.css'
})
export class MiniMap {
  @Input() incidents: Incident[] = [];
  @Input() clickable = false;
  @Input() draftLat: number | null = null;
  @Input() draftLng: number | null = null;
  @Output() pinPicked = new EventEmitter<{ lat: number; lng: number }>();
  @Output() incidentSelected = new EventEmitter<number>();

  colorOf(status: string): string {
    return STATUS_COLORS[status] ?? '#00a8e8';
  }

  pinStyle(lat: number, lng: number): { left: string; top: string } {
    const x = ((lng - MAP_BOUNDS.minLng) / (MAP_BOUNDS.maxLng - MAP_BOUNDS.minLng)) * 100;
    const y = 100 - ((lat - MAP_BOUNDS.minLat) / (MAP_BOUNDS.maxLat - MAP_BOUNDS.minLat)) * 100;
    return {
      left: Math.max(3, Math.min(97, x)) + '%',
      top: Math.max(6, Math.min(96, y)) + '%'
    };
  }

  onMapClick(event: MouseEvent): void {
    if (!this.clickable) return;
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width;
    const y = (event.clientY - rect.top) / rect.height;
    const lng = MAP_BOUNDS.minLng + x * (MAP_BOUNDS.maxLng - MAP_BOUNDS.minLng);
    const lat = MAP_BOUNDS.maxLat - y * (MAP_BOUNDS.maxLat - MAP_BOUNDS.minLat);
    this.pinPicked.emit({ lat: Number(lat.toFixed(4)), lng: Number(lng.toFixed(4)) });
  }

  open(incident: Incident, event: MouseEvent): void {
    event.stopPropagation();
    this.incidentSelected.emit(incident.id);
  }
}
