import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { CompanyProposal, MaintenanceCompany, ServiceRequest } from '../../../models/urban-incident.model';
import { MarketplaceApiService } from '../../../services/marketplace-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';

/** Admin page (sidebar > Marketplace): publish, compare smartly, award into the existing work-order flow. */
@Component({
  selector: 'app-admin-marketplace',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './admin-marketplace.html',
  styleUrls: ['./admin-marketplace.css', '../../../shared/urban-shared.css']
})
export class AdminMarketplace implements OnInit {
  private readonly service = inject(MarketplaceApiService);

  readonly requests = signal<ServiceRequest[]>([]);
  readonly companies = signal<MaintenanceCompany[]>([]);
  readonly proposals = signal<CompanyProposal[]>([]);
  readonly selected = signal<ServiceRequest | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);

  title = 'Electrical infrastructure repair';
  specialty = 'ELECTRICAL';
  priority = 'HIGH';
  location = 'Ariana, Tunisia';
  expected = 'Inspection and repair of damaged electrical infrastructure.';
  maxBudget = 2000;
  incidentIdText = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.listRequests().subscribe({
      next: list => { this.requests.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.listCompanies().subscribe({ next: c => this.companies.set(c), error: () => { /* optional */ } });
  }

  publish(): void {
    this.error.set(null);
    this.message.set(null);
    const payload: any = {
      title: this.title.trim(),
      specialty: this.specialty,
      priority: this.priority,
      location: this.location.trim(),
      expectedIntervention: this.expected.trim(),
      maxBudget: Number(this.maxBudget) || null
    };
    const inc = Number(this.incidentIdText);
    if (inc > 0) payload.incidentId = inc;
    this.service.publish(payload).subscribe({
      next: created => { this.message.set(`Request #${created.id} published — companies can now bid.`); this.load(); this.select(created); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  select(sr: ServiceRequest): void {
    this.selected.set(sr);
    this.proposals.set([]);
    this.service.listProposals(sr.id).subscribe({ next: p => this.proposals.set(p), error: () => { /* optional */ } });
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
      next: r => { this.message.set(`Awarded. Work order #${r.workOrderId ?? '—'} created in the existing flow.`); this.load(); this.service.listProposals(sr.id).subscribe({ next: p => this.proposals.set(p) }); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  companyName(id: number): string {
    return this.companies().find(c => c.id === id)?.name || ('Company #' + id);
  }

  companyRating(id: number): number {
    return this.companies().find(c => c.id === id)?.rating ?? 0;
  }
}
