import { Injectable, computed, inject } from '@angular/core';
import { AuthService as CityAuth, profiles } from '../../../auth';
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


@Injectable({providedIn:'root'})
export class MobilityAuthService {
 private readonly city=inject(CityAuth);
 readonly session=computed<MobilitySession | null>(()=>{
 const key=this.city.roles()[0], name=this.city.username();
 if(!key || !name) return null;
 return {name,email:this.city.email,role:profiles[key],roleLabel:key.replaceAll('_',' ')};
 });
 get isAuthenticated(){return !!this.session();}
 get role(){return this.session()?.role ?? null;}
 get homePath(){return this.isAuthenticated ? '/mobility/'+this.role+'/dashboard' : '/';}
 logout(){void this.city.logout();}
 initials(name:string){return name.slice(0,2).toUpperCase();}
}
