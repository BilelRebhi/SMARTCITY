import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { CompanyProposal, ServiceRequest } from '../../../models/urban-incident.model';
import { AuthService } from '../../../services/auth.service';
import { MarketplaceApiService } from '../../../services/marketplace-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';

/** Company Portal: available requests, bid submission, my proposals. */
@Component({
  selector: 'app-company-portal',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './company-portal.html',
  styleUrls: ['./company-portal.css', '../../../shared/urban-shared.css']
})
export class CompanyPortal implements OnInit {
  private readonly service = inject(MarketplaceApiService);
  private readonly auth = inject(AuthService);

  readonly requests = signal<ServiceRequest[]>([]);
  readonly mine = signal<CompanyProposal[]>([]);
  readonly selected = signal<ServiceRequest | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);

  price = 1650;
  days = 2;
  team = 3;
  method = 'Inspection, repair and photo proof of completion.';

  get companyCode(): string {
    return this.auth.session()?.companyCode || 'CMP-ELECTROTECH';
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.listRequests().subscribe({
      next: list => {
        this.requests.set(list.filter(r => ['PUBLISHED', 'PROPOSAL_RECEIVED', 'UNDER_EVALUATION', 'AWARDED'].includes(r.status)));
        this.loading.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
    this.service.myProposals(this.companyCode).subscribe({ next: p => this.mine.set(p), error: () => { /* optional */ } });
  }

  submit(): void {
    const sr = this.selected();
    if (!sr) return;
    this.error.set(null);
    this.message.set(null);
    this.service.submitProposal(sr.id, {
      companyCode: this.companyCode,
      estimatedPrice: Number(this.price) || undefined,
      estimatedDays: Number(this.days) || undefined,
      teamSize: Number(this.team) || undefined,
      method: this.method.trim(),
      certified: true
    }).subscribe({
      next: () => { this.message.set('Proposal submitted — the municipality will compare all offers.'); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  alreadyBid(requestId: number): boolean {
    return this.mine().some(p => p.serviceRequestId === requestId);
  }
}
