import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { CompanyProposal, MaintenanceCompany, ServiceRequest } from '../../../models/urban-incident.model';
import { MarketplaceApiService } from '../../../services/marketplace-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';

interface PipelineStep { key: string; label: string; color: string; }
interface WorkflowStep { key: string; label: string; n: number; }
const WORKFLOW_ORDER = ['PUBLISHED', 'PROPOSAL_RECEIVED', 'UNDER_EVALUATION', 'AWARDED', 'IN_PROGRESS', 'COMPLETED'];

/** Admin page — Maintenance Marketplace. */
@Component({
  selector: 'app-admin-marketplace',
  imports: [DecimalPipe, FormsModule],
  templateUrl: './admin-marketplace.html',
  styleUrls: ['./admin-marketplace.css', '../../../shared/urban-shared.css']
})
export class AdminMarketplace implements OnInit {
  private readonly service = inject(MarketplaceApiService);

  readonly requests  = signal<ServiceRequest[]>([]);
  readonly companies = signal<MaintenanceCompany[]>([]);
  readonly proposals = signal<CompanyProposal[]>([]);
  readonly selected  = signal<ServiceRequest | null>(null);
  readonly loading   = signal(true);
  readonly publishing = signal(false);
  readonly error     = signal<string | null>(null);
  readonly message   = signal<string | null>(null);

  title = 'Electrical infrastructure repair';
  specialty = 'ELECTRICAL';
  priority = 'HIGH';
  location = 'Ariana, Tunisia';
  expected = 'Inspection and repair of damaged electrical infrastructure.';
  maxBudget = 2000;
  incidentIdText = '';

  readonly pipeline: PipelineStep[] = [
    { key: 'PUBLISHED',         label: 'Published',        color: '#6a3fe0' },
    { key: 'PROPOSAL_RECEIVED', label: 'Proposal received',color: '#0a6dcc' },
    { key: 'UNDER_EVALUATION',  label: 'Under evaluation', color: '#e8a100' },
    { key: 'AWARDED',           label: 'Awarded',          color: '#159e78' },
    { key: 'IN_PROGRESS',       label: 'In progress',      color: '#0a7dcc' },
    { key: 'COMPLETED',         label: 'Completed',        color: '#0a6a3f' },
  ];

  readonly workflowSteps: WorkflowStep[] = WORKFLOW_ORDER.map((key, i) => ({
    key,
    label: key.replaceAll('_', ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase()),
    n: i + 1
  }));

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.service.listRequests().subscribe({
      next: list => { this.requests.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.listCompanies().subscribe({ next: c => this.companies.set(c), error: () => {} });
  }

  publish(): void {
    this.error.set(null);
    this.message.set(null);
    this.publishing.set(true);
    const payload: { title: string; specialty: string; priority?: string; location?: string; expectedIntervention?: string; maxBudget?: number; incidentId?: number } = {
      title: this.title.trim(),
      specialty: this.specialty,
      priority: this.priority,
      location: this.location.trim(),
      expectedIntervention: this.expected.trim(),
      maxBudget: Number(this.maxBudget) || undefined
    };
    const inc = Number(this.incidentIdText);
    if (inc > 0) payload.incidentId = inc;
    this.service.publish(payload).subscribe({
      next: created => {
        this.publishing.set(false);
        this.message.set(`✅ Request #${created.id} published — companies can now bid.`);
        this.load();
        this.select(created);
      },
      error: err => { this.publishing.set(false); this.error.set(UrbanIncidentService.errorMessage(err)); }
    });
  }

  select(sr: ServiceRequest): void {
    this.selected.set(sr);
    this.proposals.set([]);
    this.service.listProposals(sr.id).subscribe({ next: p => this.proposals.set(p), error: () => {} });
  }

  compare(): void {
    const sr = this.selected();
    if (!sr) return;
    this.service.compare(sr.id).subscribe({
      next: ranked => { this.proposals.set(ranked); this.message.set('Proposals scored: price 35% · speed 30% · rating 20% · certification 15%.'); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  award(proposal: CompanyProposal): void {
    const sr = this.selected();
    if (!sr) return;
    this.service.award(sr.id, proposal.id).subscribe({
      next: r => {
        this.message.set(`✅ Awarded. Work order #${r.workOrderId ?? '—'} created in the existing flow.`);
        this.load();
        this.service.listProposals(sr.id).subscribe({ next: p => this.proposals.set(p) });
      },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  companyName(id: number): string {
    return this.companies().find(c => c.id === id)?.name ?? `Company #${id}`;
  }
  companyRating(id: number): number {
    return this.companies().find(c => c.id === id)?.rating ?? 0;
  }
  companyInitials(id: number): string {
    const name = this.companyName(id);
    return name.split(' ').map(w => w[0]).join('').slice(0, 2).toUpperCase();
  }
  companyColor(id: number): string {
    const colors = ['#0ea5e9', '#10b981', '#818cf8', '#f59e0b', '#ef4444', '#06b6d4'];
    return colors[id % colors.length];
  }

  specialtyIcon(spec: string): string {
    const map: Record<string, string> = {
      ELECTRICAL: '⚡', PLUMBING: '🔧', ROADWORKS: '🚧', LIGHTING: '💡', GENERAL: '🔨'
    };
    return map[spec] ?? '🏗';
  }

  totalProposals(): number {
    // Show total across all requests if we have proposals loaded, else approx
    return this.proposals().length;
  }

  pipelineCounts(): Record<string, number> {
    const counts: Record<string, number> = {};
    for (const s of this.pipeline) counts[s.key] = 0;
    for (const r of this.requests()) {
      if (r.status in counts) counts[r.status]++;
    }
    return counts;
  }

  isWorkflowDone(currentStatus: string, stepKey: string): boolean {
    const ci = WORKFLOW_ORDER.indexOf(currentStatus);
    const si = WORKFLOW_ORDER.indexOf(stepKey);
    return ci > si;
  }

  /** SVG stroke-dasharray for a score gauge (max score 100, circumference ≈ 97.4). */
  scoreDA(score: number): string {
    const full = 97.4;
    const filled = (score / 100) * full;
    return `${filled.toFixed(1)} ${(full - filled).toFixed(1)}`;
  }
}
