import { AfterViewInit, Component, ElementRef, OnDestroy, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import * as L from 'leaflet';
import { CitizenPreferences } from './preferences';

type Point = { lat: number; lon: number };
type Match = { lat: string; lon: string; display_name: string };
type Path = { distance: number; duration: number; geometry: { coordinates: number[][] } };
type Result = { routes: Path[]; incidents: Point[]; excluded: number };

@Component({
  selector: 'app-route-map',
  imports: [FormsModule],
  templateUrl: './route-map.html',
  styleUrls: ['../../shared/mobility-shared.css'],
  styles: [`
    .map { height:clamp(320px,48vh,580px); border-radius:16px; isolation:isolate }
    .tools { display:flex; gap:.6rem; flex-wrap:wrap; margin:.8rem 0; align-items:center }
    input { flex:1; min-width:8rem; border:1px solid #90a8bb; border-radius:10px; padding:.8rem }
    .option { border:1px solid #c3dae5; padding:.75rem; border-radius:12px; background:white; cursor:pointer; text-align:left }
    .active { background:#e1f4ff; border-color:#0076ac; color:#064568 }
    button:disabled { opacity:.6 }
    small { display:block; line-height:1.6; color:#475569 }
  `]
})
export class RouteMap implements AfterViewInit, OnDestroy {
  @ViewChild('canvas') canvas!: ElementRef<HTMLElement>;
  private http = inject(HttpClient);
  prefs = inject(CitizenPreferences);
  private map!: L.Map;
  private pins = L.layerGroup();
  private lines = L.layerGroup();
  private revision = 0;
  private lastSearch = 0;
  fields = ['Departure', 'Destination'];
  points: (Point | undefined)[] = [];
  names = ['', ''];
  target = 0;
  query = '';
  matches = signal<Match[]>([]);
  message = signal('');
  busy = signal(false);
  result = signal<Result | null>(null);
  selected = 0;

  ngAfterViewInit() {
    this.map = L.map(this.canvas.nativeElement).setView([36.8065,10.1815], 13);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19, attribution: '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(this.map);
    this.lines.addTo(this.map);
    this.pins.addTo(this.map);
    this.map.on('click', e => {
      if (!this.busy()) this.setPoint({lat:e.latlng.lat, lon:e.latlng.lng}, e.latlng.lat.toFixed(5) + ', ' + e.latlng.lng.toFixed(5));
    });
  }

  ngOnDestroy() { this.revision++; this.map.remove(); }

  reset() {
    this.revision++;
    this.busy.set(false);
    this.message.set('');
    this.result.set(null);
    this.lines.clearLayers();
  }

  setPoint(p: Point, name: string, idx = this.target) {
    this.reset();
    this.points[idx] = p;
    this.names[idx] = name;
    this.target = idx === 0 ? 1 : 0;
    this.matches.set([]);
    this.query = '';
    this.pins.clearLayers();
    this.points.forEach((point,i) => {
      if (point) L.circleMarker([point.lat,point.lon], {radius:9, color:'white',
        fillColor:i ? '#b31c4a' : '#007657', fillOpacity:1})
        .bindTooltip(i ? 'B' : 'A', {permanent:true,direction:'top'}).addTo(this.pins);
    });
    this.map.setView([p.lat,p.lon], 15);
  }

  locate() {
    if (!navigator.geolocation) return this.message.set('Location unavailable. Select a point on the map.');
    const token = this.revision;
    this.busy.set(true);
    navigator.geolocation.getCurrentPosition(pos => {
      if (token === this.revision) this.setPoint({lat:pos.coords.latitude,lon:pos.coords.longitude}, 'My location', 0);
    }, () => {
      if (token !== this.revision) return;
      this.busy.set(false);
      this.message.set('Could not access location. Choose a departure on the map.');
    }, {timeout:10000});
  }

  async search() {
    if (!this.query.trim() || this.busy()) return;
    if (Date.now() - this.lastSearch < 1100) return this.message.set('Please wait a moment before searching again.');
    this.lastSearch = Date.now();
    this.busy.set(true);
    this.matches.set([]);
    this.message.set('');
    try {
      const results = await firstValueFrom(this.http.get<Match[]>('https://nominatim.openstreetmap.org/search',
        {params:{q:this.query.trim(),format:'jsonv2',limit:5},timeout:12000}));
      this.matches.set(results);
      if (!results.length) this.message.set('No matches. Try adding the city name.');
    } catch { this.message.set('Search unavailable. Select a point directly on the map.'); }
    finally { this.busy.set(false); }
  }

  async plan() {
    this.reset();
    const token = this.revision;
    this.busy.set(true);
    try {
      const data = await firstValueFrom(this.http.post<Result>('/api/mobility/navigation',
        {from:this.points[0],to:this.points[1],inclusive:this.prefs.inclusive},{timeout:25000}));
      if (token !== this.revision) return;
      this.result.set(data);
      this.draw(0);
      if (!data.routes.length) this.message.set('No suitable route returned. Try different endpoints.');
    } catch (err) {
      if (token !== this.revision) return;
      this.message.set(err instanceof HttpErrorResponse && err.status === 503 && this.prefs.inclusive
        ? 'Wheelchair routing requires ORS_API_KEY on the mobility server.'
        : 'Route unavailable. Check the two points and the mobility service.');
    } finally { if (token === this.revision) this.busy.set(false); }
  }

  draw(index: number) {
    this.selected = index;
    this.lines.clearLayers();
    const data = this.result()!;
    let active: L.Polyline | undefined;
    for (const [i,path] of data.routes.entries()) {
      const line = L.polyline(path.geometry.coordinates.map(([x,y]): L.LatLngTuple => [y,x]),
        {color:i===index?'#006db3':'#8199aa',weight:i===index?6:4}).addTo(this.lines);
      if (i===index) active = line;
    }
    if (active) this.map.fitBounds(active.bringToFront().getBounds(), {padding:[32,32],maxZoom:17});
    for (const p of data.incidents) L.circle([p.lat,p.lon], {radius:35,color:'#c62540'})
      .bindTooltip('Reported road incident').addTo(this.lines);
  }
}