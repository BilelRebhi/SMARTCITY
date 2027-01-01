import { Injectable, inject, signal } from '@angular/core';

import { TechnicianApiService } from './technician-api.service';

/** Frontend workspace keys — one per actor dashboard. */
export type RoleKey = 'citizen' | 'agent' | 'admin' | 'technician' | 'company';

export interface DemoAccount {
  name: string;
  email: string;
  /** Keycloak realm role this account carries. */
  keycloakRole: 'CITIZEN' | 'MUNICIPAL_AGENT' | 'ADMIN' | 'TECHNICAL_TEAM' | 'EXTERNAL_COMPANY';
  roleKey: RoleKey;
  technicianId?: number;
  citizenId?: number;
  companyCode?: string;
}

export interface Session {
  name: string;
  email: string;
  keycloakRole: DemoAccount['keycloakRole'];
  roleKey: RoleKey;
  technicianId?: number;
  citizenId?: number;
  companyCode?: string;
}

/**
 * Demo accounts mirroring the Keycloak realm "SmartCityRealm" roles:
 * CITIZEN, MUNICIPAL_AGENT, ADMIN, TECHNICAL_TEAM.
 * Picking an account = signing in with that Keycloak user; the role claim
 * then decides which dashboard (and which role API) the user can access.
 */
export const DEMO_ACCOUNTS: DemoAccount[] = [
  { name: 'Youssef Citizen', email: 'youssef@smartcity.tn', keycloakRole: 'CITIZEN', roleKey: 'citizen', citizenId: 1 },
  { name: 'Nadia Agent', email: 'nadia.agent@municipality.tn', keycloakRole: 'MUNICIPAL_AGENT', roleKey: 'agent' },
  { name: 'Slim Ben Ammar', email: 'slim.responsible@municipality.tn', keycloakRole: 'ADMIN', roleKey: 'admin' },
  { name: 'Lina Ben Ali', email: 'lina.tech@smartcity.tn', keycloakRole: 'TECHNICAL_TEAM', roleKey: 'technician', technicianId: 1 },
  { name: 'Karim Trabelsi', email: 'karim.tech@smartcity.tn', keycloakRole: 'TECHNICAL_TEAM', roleKey: 'technician', technicianId: 2 },
  { name: 'Amine Gharbi', email: 'amine.tech@smartcity.tn', keycloakRole: 'TECHNICAL_TEAM', roleKey: 'technician', technicianId: 3 },
  { name: 'Sara Mansour', email: 'sara.tech@smartcity.tn', keycloakRole: 'TECHNICAL_TEAM', roleKey: 'technician', technicianId: 4 },
  { name: 'ElectroTech Tunisia', email: 'contact@electrotech.tn', keycloakRole: 'EXTERNAL_COMPANY', roleKey: 'company', companyCode: 'CMP-ELECTROTECH' },
  { name: 'PowerFix Services', email: 'hello@powerfix.tn', keycloakRole: 'EXTERNAL_COMPANY', roleKey: 'company', companyCode: 'CMP-POWERFIX' }
];

const STORAGE_KEY = 'urban-incident-session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly technicianApi = inject(TechnicianApiService);

  readonly session = signal<Session | null>(this.readStorage());

  get isAuthenticated(): boolean {
    return this.session() !== null;
  }

  get roleKey(): RoleKey | null {
    return this.session()?.roleKey ?? null;
  }

  /** Dashboard URL of the signed-in role. */
  get homePath(): string {
    const role = this.roleKey;
    return role ? `/urban-incident/${role}/dashboard` : '/urban-incident/login';
  }

  login(account: DemoAccount): void {
    const session: Session = {
      name: account.name,
      email: account.email,
      keycloakRole: account.keycloakRole,
      roleKey: account.roleKey,
      technicianId: account.technicianId,
      citizenId: account.citizenId,
      companyCode: account.companyCode
    };
    this.session.set(session);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    if (account.technicianId) {
      this.technicianApi.activeTechnicianId.set(account.technicianId);
    }
  }

  logout(): void {
    this.session.set(null);
    localStorage.removeItem(STORAGE_KEY);
  }

  /**
   * Demo auto-login for a workspace when no session exists (Keycloak is not
   * configured on the microservice yet, so opening a dashboard directly
   * signs you in as that role's demo account instead of forcing the login page).
   */
  loginDemoForRole(roleKey: RoleKey): void {
    const account = DEMO_ACCOUNTS.find(a => a.roleKey === roleKey);
    if (account) this.login(account);
  }

  private readStorage(): Session | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as Session) : null;
    } catch {
      return null;
    }
  }
}
