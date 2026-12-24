import { Injectable, inject } from '@angular/core';
import { MobilityAuthService } from '../../services/mobility-auth.service';

@Injectable({providedIn: 'root'})
export class CitizenPreferences {
  private auth = inject(MobilityAuthService);
  private get key() { return 'mobility:' + this.auth.session()?.email; }
  get inclusive() { return localStorage.getItem(this.key + ':pmr') === 'true'; }
  set inclusive(value: boolean) { localStorage.setItem(this.key + ':pmr', String(value)); }
  get ids(): number[] { return JSON.parse(localStorage.getItem(this.key + ':reviews') || '[]'); }
  remember(id: number) { localStorage.setItem(this.key + ':reviews', JSON.stringify([...this.ids,id])); }
}
