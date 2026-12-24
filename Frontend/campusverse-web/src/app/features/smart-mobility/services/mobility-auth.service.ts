import { Injectable, signal } from '@angular/core';

export type MobilityRole = 'citizen' | 'agent' | 'admin' | 'technician';

export interface MobilityAccount {
  name: string;
  email: string;
  role: MobilityRole;
  roleLabel: string;
}

export interface MobilitySession {
  name: string;
  email: string;
  role: MobilityRole;
  roleLabel: string;
}

export const MOBILITY_ACCOUNTS: MobilityAccount[] = [
  { name: 'Youssef Citoyen',   email: 'youssef@smartcity.tn',         role: 'citizen',    roleLabel: 'Citizen' },
  { name: 'Nadia Agent',       email: 'nadia.agent@municipality.tn',  role: 'agent',      roleLabel: 'Municipality Agent' },
  { name: 'Slim Admin',        email: 'slim.admin@municipality.tn',   role: 'admin',      roleLabel: 'Administrator' },
  { name: 'Lina Technicienne', email: 'lina.tech@smartcity.tn',       role: 'technician', roleLabel: 'Field Technician' },
];

const STORAGE_KEY = 'smart-mobility-session';

@Injectable({ providedIn: 'root' })
export class MobilityAuthService {

  readonly session = signal<MobilitySession | null>(this.readStorage());

  get isAuthenticated(): boolean { return this.session() !== null; }
  get role(): MobilityRole | null { return this.session()?.role ?? null; }
  get homePath(): string {
    const r = this.role;
    return r ? `/mobility/${r}/dashboard` : '/mobility/login';
  }

  login(account: MobilityAccount): void {
    const s: MobilitySession = { name: account.name, email: account.email, role: account.role, roleLabel: account.roleLabel };
    this.session.set(s);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(s));
  }

  loginDemoForRole(role: MobilityRole): void {
    const acc = MOBILITY_ACCOUNTS.find(a => a.role === role);
    if (acc) this.login(acc);
  }

  logout(): void {
    this.session.set(null);
    localStorage.removeItem(STORAGE_KEY);
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  private readStorage(): MobilitySession | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch { return null; }
  }
}
