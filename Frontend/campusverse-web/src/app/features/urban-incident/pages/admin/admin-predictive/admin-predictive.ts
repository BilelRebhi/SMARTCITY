import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { PredictionAlert, PredictionResponse } from '../../../models/urban-incident.model';
import { PredictiveApiService } from '../../../services/predictive-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Admin page — Predictive Maintenance Center. */
@Component({
  selector: 'app-admin-predictive',
  imports: [DatePipe, MiniMap],
  templateUrl: './admin-predictive.html',
  styleUrls: ['./admin-predictive.css', '../../../shared/urban-shared.css']
})
export class AdminPredictive implements OnInit {
  private readonly service = inject(PredictiveApiService);

  readonly predictions = signal<PredictionResponse[]>([]);
  readonly alerts = signal<PredictionAlert[]>([]);
  readonly loading = signal(true);
  readonly refreshing = signal(false);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly selected = signal<PredictionResponse | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.listPredictions().subscribe({
      next: list => { this.predictions.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.listAlerts().subscribe({ next: a => this.alerts.set(a), error: () => { /* optional */ } });
  }

  refresh(): void {
    this.refreshing.set(true);
    this.error.set(null);
    this.message.set(null);
    this.service.refresh().subscribe({
      next: r => { this.refreshing.set(false); this.message.set(`Risk recomputed for ${r.predictions} asset(s) from incident history.`); this.load(); },
      error: err => { this.refreshing.set(false); this.error.set(UrbanIncidentService.errorMessage(err)); }
    });
  }

  mapIncidents(): any[] {
    return this.predictions().map(p => ({
      id: p.assetId,
      title: p.assetCode + ' — ' + p.assetName,
      latitude: p.latitude,
      longitude: p.longitude,
      status: p.riskLevel === 'CRITICAL' ? 'REJECTED' : p.riskLevel === 'AT_RISK' ? 'ACCEPTED' : p.riskLevel === 'MONITORING' ? 'ASSIGNED' : 'RESOLVED',
      createdAt: '',
      photoUrls: [],
      address: p.district || ''
    }));
  }

  levelClass(level: string): string {
    return level === 'CRITICAL' ? 'critical' : level === 'AT_RISK' ? 'atrisk' : level === 'MONITORING' ? 'monitoring' : 'healthy';
  }

  counts() {
    const by = (l: string) => this.predictions().filter(p => p.riskLevel === l).length;
    return { healthy: by('LOW'), monitoring: by('MONITORING'), atrisk: by('AT_RISK'), critical: by('CRITICAL'), total: this.predictions().length };
  }

  chartSlices() {
    const c = this.counts();
    return [
      { label: 'Healthy', value: c.healthy, color: '#22c55e' },
      { label: 'Monitoring', value: c.monitoring, color: '#f59e0b' },
      { label: 'At risk', value: c.atrisk, color: '#fb923c' },
      { label: 'Critical', value: c.critical, color: '#e11d48' }
    ];
  }

  decide(alert: PredictionAlert, decision: string): void {
    this.service.decide(alert.id, decision).subscribe({
      next: () => { this.message.set(`Alert #${alert.id} → ${decision.replaceAll('_', ' ')}.`); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  preventive(alert: PredictionAlert): void {
    this.error.set(null);
    this.service.preventiveWorkOrder(alert.id).subscribe({
      next: r => { this.message.set(`Preventive work order created (incident #${r.incidentId}${r.workOrderId ? ', WO #' + r.workOrderId : ''}).`); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  /** SVG stroke-dasharray for a circular gauge (circumference = 2π × 15.5 ≈ 97.4). */
  gaugeDA(pct: number): string {
    const full = 97.4;
    const filled = (pct / 100) * full;
    return `${filled.toFixed(1)} ${(full - filled).toFixed(1)}`;
  }

  alertLevel(pct: number): string {
    return pct >= 80 ? 'critical' : pct >= 60 ? 'atrisk' : 'monitoring';
  }

  distPct(count: number): number {
    const total = this.predictions().length;
    return total ? Math.round((count / total) * 100) : 0;
  }
}
