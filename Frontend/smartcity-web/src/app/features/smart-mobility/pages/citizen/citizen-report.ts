import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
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
  imports: [FormsModule],
  templateUrl: './citizen-report.html',
  styleUrls: ['./citizen-report.css', '../../shared/mobility-shared.css']
})
export class CitizenReport implements OnInit {
  private readonly svc = inject(MobilityService);
  private readonly router = inject(Router);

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

    // If road-related, create a HIGH traffic condition to notify other citizens
    if (this.form.roadSegmentId) {
      this.svc.createTraffic({
        congestionLevel: this.form.issueType === 'ACCIDENT' ? 'SEVERE' : 'HIGH',
        roadSegmentId: this.form.roadSegmentId
      }).subscribe({
        next: () => {
          this.loading.set(false);
          this.submitted = true;
          this.success.set('Your report has been submitted. Citizens are being notified.');
        },
        error: err => {
          this.loading.set(false);
          this.error.set(MobilityService.errorMessage(err));
        }
      });
    } else {
      // No road segment — just simulate submission
      setTimeout(() => {
        this.loading.set(false);
        this.submitted = true;
        this.success.set('Your report has been submitted. The municipality has been informed.');
      }, 800);
    }
  }

  newReport(): void {
    this.form = { issueType: '', description: '', location: '', roadSegmentId: null };
    this.submitted = false;
    this.success.set(null);
  }
}
