import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PhotoPicker } from '../../photos';
import { HttpClient } from '@angular/common/http';
import { reportsUrl, Issue } from '../../issues';
import { ViewChild, ElementRef } from '@angular/core';
import * as L from 'leaflet';
import { MobilityService } from '../../services/mobility.service';
import { RoadSegment } from '../../models/mobility.model';

export interface MobilityReport {
  issueType: string;
  description: string;
  location: string;
  roadSegmentId: number | null;
}

@Component({
  selector: 'app-citizen-report',
  imports: [FormsModule, PhotoPicker],
  templateUrl: './citizen-report.html',
  styleUrls: ['./citizen-report.css', '../../shared/mobility-shared.css']
})
export class CitizenReport implements OnInit {
  private readonly svc = inject(MobilityService);
  private readonly http = inject(HttpClient);
  point = signal<{lat:number;lon:number}|undefined>(undefined);
  private map?: L.Map;
  @ViewChild('mapHost') set host(el: ElementRef<HTMLElement>|undefined) {
    this.map?.remove();
    this.map=undefined;
    if(!el) return;
    const map=this.map=L.map(el.nativeElement).setView([36.8065,10.1815],13);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{
      attribution:'© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(map);
    let marker:L.CircleMarker|undefined;
    map.on('click',e=>{
      this.point.set({lat:e.latlng.lat,lon:e.latlng.lng});
      marker?.remove();
      marker=L.circleMarker(e.latlng,{radius:9,color:'#fff',fillColor:'#006a60',fillOpacity:1}).addTo(map);
    });
  }
  ngOnDestroy(){this.map?.remove();}

  readonly roads   = signal<RoadSegment[]>([]);
  readonly loading = signal(false);
  readonly success = signal<string | null>(null);
  readonly error   = signal<string | null>(null);

  readonly ISSUE_TYPES = [
    { key: 'TRAFFIC_JAM',    label: 'Traffic Jam',         icon: '🚗' },
    { key: 'BUS_DELAY',      label: 'Bus Delay',           icon: '🚌' },
    { key: 'ROAD_BLOCKED',   label: 'Road Blocked',        icon: '🚧' },
    { key: 'ACCIDENT',       label: 'Accident',            icon: '🚨' },
    { key: 'ACCESSIBILITY',  label: 'Accessibility Issue', icon: '♿' },
    { key: 'OTHER',          label: 'Other',               icon: '📌' },
  ];

  form: MobilityReport = {
    issueType: '',
    description: '',
    location: '',
    roadSegmentId: null
  };

  @ViewChild(PhotoPicker) picker?:PhotoPicker;
  submitted = false;

  ngOnInit(): void {
    this.svc.getRoads().subscribe({ next: r => this.roads.set(r) });
  }

  selectType(key: string): void {
    this.form.issueType = key;
  }

  submit(): void {
    if (!this.form.issueType || !this.form.description.trim()) {
      this.error.set('Please select an issue type and add a description.');
      return;
    }
    this.loading.set(true);
    this.error.set(null);

    if(!this.point() && !this.form.roadSegmentId && !this.form.location.trim()){
      this.error.set('Choose a road, describe the location or mark it on the map.');
      this.loading.set(false); return;
    }
    this.http.post<Issue>(reportsUrl,{...this.form,...this.point(),photo:this.picker?.value()}).subscribe({
      next:i=>{
        this.loading.set(false);
        this.submitted=true;
        this.success.set('Report #'+i.id+' is awaiting municipal review. Track it on your dashboard.');
      },
      error:e=>{this.loading.set(false);this.error.set(MobilityService.errorMessage(e));}
    });
  }

  newReport(): void {
    this.form = { issueType: '', description: '', location: '', roadSegmentId: null };
    this.point.set(undefined);
    this.submitted = false;
    this.success.set(null);
  }
}
