import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { MobilityAuthService, MOBILITY_ACCOUNTS, MobilityAccount } from '../../services/mobility-auth.service';

@Component({
  selector: 'app-mobility-login',
  templateUrl: './mobility-login.html',
  styleUrls: ['./mobility-login.css', '../../shared/mobility-shared.css']
})
export class MobilityLogin {
  private readonly auth = inject(MobilityAuthService);
  private readonly router = inject(Router);

  readonly accounts = MOBILITY_ACCOUNTS;

  select(account: MobilityAccount): void {
    this.auth.login(account);
    this.router.navigateByUrl(this.auth.homePath);
  }

  roleIcon(role: string): string {
    return ({ citizen: '🚶', agent: '👷', admin: '🏛️', technician: '🔧' } as any)[role] ?? '👤';
  }

  roleAccent(role: string): string {
    return ({
      citizen:    'linear-gradient(135deg,#0ea5e9,#38d9e0)',
      agent:      'linear-gradient(135deg,#0fb5ba,#1fbf8f)',
      admin:      'linear-gradient(135deg,#2f83b8,#7c5cff)',
      technician: 'linear-gradient(135deg,#ff8a3d,#ffb020)'
    } as any)[role] ?? '#888';
  }
}
