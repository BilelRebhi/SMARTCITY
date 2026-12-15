import { AfterViewInit, Component, ElementRef, EventEmitter, Input, OnChanges, OnDestroy, Output, SimpleChanges, ViewChild } from '@angular/core';
import * as L from 'leaflet';

import { Incident } from '../../models/urban-incident.model';

const STATUS_COLORS: Record<string, string> = {
  REPORTED: '#ff7a45', UNDER_REVIEW: '#e8a100', ACCEPTED: '#00a8e8', REJECTED: '#ff5d73',
  ASSIGNED: '#7c5cff', IN_PROGRESS: '#0a7dcc', RESOLVED: '#1fbf8f', VERIFIED: '#0d9d6c',
  REOPENED: '#ff5d73', CLOSED: '#7d94a8', CANCELLED: '#7d94a8'
};

/**
 * Real map: Leaflet + OpenStreetMap tiles.
 * - Display mode: coloured pins per incident (click -> incidentSelected, popup shows
 *   title/status/address only ÔÇö reporters' names are never shown on public maps).
 * - Clickable mode (citizen report): click to drop the red pin, "Use my location"
 *   button geolocates the user; both auto-fill the address via reverse geocoding
 *   (addressResolved) so citizens never send hard-coded/default coordinates.
 */
@Component({
  selector: 'ui-mini-map',
  templateUrl: './mini-map.html',
  styleUrl: './mini-map.css'
})
export class MiniMap implements AfterViewInit, OnChanges, OnDestroy {
  @Input() incidents: Incident[] = [];
  @Input() clickable = false;
  @Input() draftLat: number | null = null;
  @Input() draftLng: number | null = null;
  @Output() pinPicked = new EventEmitter<{ lat: number; lng: number }>();
  @Output() incidentSelected = new EventEmitter<number>();
  @Output() addressResolved = new EventEmitter<string>();

  @ViewChild('mapEl') private mapEl!: ElementRef<HTMLDivElement>;

  private map: L.Map | null = null;
  private markersLayer: L.LayerGroup | null = null;
  private draftMarker: L.Marker | null = null;
  private lastGeocodeKey = '';

  ngAfterViewInit(): void {
    this.map = L.map(this.mapEl.nativeElement, { scrollWheelZoom: true }).setView([36.82, 10.18], 12);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(this.map);
    this.markersLayer = L.layerGroup().addTo(this.map);

    this.map.on('click', (e: L.LeafletMouseEvent) => {
      if (!this.clickable) return;
      this.emitPin(e.latlng.lat, e.latlng.lng);
    });

    this.refreshMarkers();
    this.refreshDraft();
    setTimeout(() => this.map?.invalidateSize(), 200);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!this.map) return;
    if (changes['incidents']) this.refreshMarkers();
    if (changes['draftLat'] || changes['draftLng']) this.refreshDraft();
    setTimeout(() => this.map?.invalidateSize(), 50);
  }

  ngOnDestroy(): void {
    this.map?.remove();
    this.map = null;
  }

  useMyLocation(event: MouseEvent): void {
    event.stopPropagation();
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition(
      pos => {
        const { latitude, longitude } = pos.coords;
        this.map?.setView([latitude, longitude], 15);
        this.emitPin(latitude, longitude);
      },
      () => { /* user refused ÔÇö pin stays where it is */ },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  }

  private emitPin(lat: number, lng: number): void {
    const rounded = { lat: Number(lat.toFixed(5)), lng: Number(lng.toFixed(5)) };
    this.pinPicked.emit(rounded);
    this.reverseGeocode(rounded.lat, rounded.lng);
  }

  private async reverseGeocode(lat: number, lng: number): Promise<void> {
    const key = lat.toFixed(4) + ',' + lng.toFixed(4);
    if (key === this.lastGeocodeKey) return;
    this.lastGeocodeKey = key;
    try {
      const res = await fetch(
        `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}`,
        { headers: { 'Accept': 'application/json' } });
      if (!res.ok) return;
      const data = await res.json();
      if (data?.display_name) this.addressResolved.emit(String(data.display_name));
    } catch { /* offline ÔÇö address stays manual */ }
  }

  private pinIcon(color: string, label: string, pulse = false): L.DivIcon {
    return L.divIcon({
      className: 'ui-leaflet-pin-wrap',
      html: `<span class="ui-pin ${pulse ? 'pulse' : ''}" style="background:${color}">${label}</span>`,
      iconSize: [30, 38],
      iconAnchor: [15, 36],
      popupAnchor: [0, -34]
    });
  }

  private refreshMarkers(): void {
    if (!this.map || !this.markersLayer) return;
    this.markersLayer.clearLayers();
    for (const inc of this.incidents) {
      if (inc.latitude == null || inc.longitude == null) continue;
      const color = STATUS_COLORS[inc.status] ?? '#00a8e8';
      const marker = L.marker([inc.latitude, inc.longitude], {
        icon: this.pinIcon(color, String(inc.id), true)
      });
      marker.bindPopup(
        `<b>${this.esc(inc.title)}</b><br>` +
        `<span style="color:${color};font-weight:800">${inc.status.replace('_', ' ')}</span>` +
        (inc.address ? `<br>${this.esc(inc.address)}` : '') +
        `<br><small>Reported ${new Date(inc.createdAt).toLocaleDateString()}</small>`
      );
      marker.on('click', () => this.incidentSelected.emit(inc.id));
      marker.addTo(this.markersLayer);
    }
  }

  private refreshDraft(): void {
    if (!this.map) return;
    if (this.draftMarker) {
      this.draftMarker.remove();
      this.draftMarker = null;
    }
    if (this.clickable && this.draftLat !== null && this.draftLng !== null) {
      this.draftMarker = L.marker([this.draftLat, this.draftLng], {
        icon: this.pinIcon('#ff5d73', 'ÔùÅ')
      }).addTo(this.map);
      this.draftMarker.bindPopup(`<b>Incident location</b><br>${this.draftLat.toFixed(4)}, ${this.draftLng.toFixed(4)}`);
    }
  }

  private esc(s: string): string {
    return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c] ?? c);
  }
}