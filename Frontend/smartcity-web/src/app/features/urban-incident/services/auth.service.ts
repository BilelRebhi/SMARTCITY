import { Injectable, computed, inject } from '@angular/core';
import { AuthService as CityAuth, profiles } from '../../../auth';
export type RoleKey = 'citizen' | 'agent' | 'admin' | 'technician';

export interface DemoAccount {
  name: string;
  email: string;
  /** Keycloak realm role this account carries. */
  keycloakRole: 'CITIZEN' | 'MUNICIPAL_AGENT' | 'ADMIN' | 'TECHNICIAN';
  roleKey: RoleKey;
  technicianId?: number;
  citizenId?: number;
}

export interface Session {
  name: string;
  email: string;
  keycloakRole: DemoAccount['keycloakRole'];
  roleKey: RoleKey;
  technicianId?: number;
  citizenId?: number;
}



@Injectable({providedIn:'root'})
export class AuthService {
 private readonly city=inject(CityAuth);
 readonly session=computed<Session | null>(()=>{
 const key=this.city.roles()[0], name=this.city.username();
 if(!key || !name) return null;
 return {name,email:this.city.email,roleKey:profiles[key],keycloakRole:key};
 });
 get isAuthenticated(){return !!this.session();}
 get roleKey(){return this.session()?.roleKey ?? null;}
 get homePath(){return this.isAuthenticated ? '/urban-incident/'+this.roleKey+'/dashboard' : '/';}
 logout(){void this.city.logout();}
 initials(name:string){return name.slice(0,2).toUpperCase();}
}
