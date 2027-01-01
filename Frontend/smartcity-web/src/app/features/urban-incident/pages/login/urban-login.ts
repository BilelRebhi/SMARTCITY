import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { AuthService, DEMO_ACCOUNTS, DemoAccount } from '../../services/auth.service';
import { UiIcon } from '../../components/ui-icon/ui-icon';

/**
 * Keycloak-style sign-in page (demo): pick the account matching your Keycloak
 * realm role — the role claim immediately opens ONLY that actor's dashboard;
 * the other workspaces stay unreachable (see role.guard.ts).
 */
@Component({
  selector: 'app-urban-login',
  imports: [UiIcon, RouterLink],
  templateUrl: './urban-login.html',
  styleUrls: ['./urban-login.css', '../../shared/urban-shared.css']
})
export class UrbanLogin {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly accounts = DEMO_ACCOUNTS;

  readonly roleMeta: Record<DemoAccount['keycloakRole'], { label: string; icon: string; color: string; dashboard: string }> = {
    CITIZEN: { label: 'Citizen', icon: 'pin', color: 'linear-gradient(140deg,#00a8e8,#0fb5ba)', dashboard: 'Report · Track · Verify' },
    MUNICIPAL_AGENT: { label: 'Municipality Agent', icon: 'check', color: 'linear-gradient(140deg,#0fb5ba,#1fbf8f)', dashboard: 'Review & validate' },
    ADMIN: { label: 'Municipality Responsible', icon: 'calendar', color: 'linear-gradient(140deg,#2f83b8,#7c5cff)', dashboard: 'Organize interventions' },
    TECHNICAL_TEAM: { label: 'Technician', icon: 'wrench', color: 'linear-gradient(140deg,#ff8a3d,#ffb020)', dashboard: 'Execute & update' },
    EXTERNAL_COMPANY: { label: 'External Company', icon: 'clipboard', color: 'linear-gradient(140deg,#0ea5e9,#6366f1)', dashboard: 'Bid & deliver' }
  };

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  login(account: DemoAccount): void {
    this.auth.login(account);
    this.router.navigateByUrl(this.auth.homePath);
  }
}
