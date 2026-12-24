import {Component,inject,signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {AuthService} from '../../auth';
interface Profile { id?:number; fullName:string;email:string;phone:string;address:string;neighborhood:string }
@Component({imports:[FormsModule,RouterLink],template:`
<p class="eyebrow">Community</p><h1>Citizen participation</h1>
<div class="city-toolbar">
<a class="btn outline" routerLink="/urban-incident">Incidents</a>
@if(auth.citizen() || auth.staff()){<a class="btn outline" routerLink="/smart-places">Community activities</a><a class="btn outline" routerLink="/events">Events</a>}
</div>
<section class="card">
<h2>{{profile.id ? 'My profile · #'+profile.id : 'Citizen profile'}}</h2>
@if(!profile.id){
<form class="city-toolbar" (ngSubmit)="load()">
<label>Existing profile ID<input name="lookup" type="number" min="1" [(ngModel)]="lookup" placeholder="Profile number"></label>
<button class="btn outline" [disabled]="busy() || !lookup">Load my profile</button>
</form>}
<p role="status">{{message()}}</p>
<form #form="ngForm" (ngSubmit)="save()">
<fieldset [disabled]="busy()" class="city-fields">
<label>Full name<input name="fullName" required maxlength="255" autocomplete="name" [(ngModel)]="profile.fullName"></label>
<label>Email<input name="email" type="email" required email maxlength="255" autocomplete="email" [(ngModel)]="profile.email"></label>
<label>Phone<input name="phone" maxlength="255" autocomplete="tel" [(ngModel)]="profile.phone"></label>
<label>Address<input name="address" maxlength="255" autocomplete="street-address" [(ngModel)]="profile.address"></label>
<label>Neighborhood<input name="neighborhood" maxlength="255" [(ngModel)]="profile.neighborhood"></label>
</fieldset>
<button class="btn" [disabled]="busy() || form.invalid">{{profile.id?'Save changes':'Create profile'}}</button>
</form></section>`})
export class CitizenProfile {
 readonly auth=inject(AuthService);
 private http=inject(HttpClient);
 private key='smartcity.profile.'+this.auth.subject;
 lookup=Number(localStorage.getItem(this.key)) || null;
 profile:Profile={fullName:this.auth.fullName,email:this.auth.email,phone:'',address:'',neighborhood:''};
 busy=signal(false);message=signal('');
 constructor(){if(this.lookup)this.load();}
 load(){if(this.lookup)this.request(this.http.get<Profile>('/api/citizens/'+this.lookup),'Profile loaded.');}
 save(){
 const {id,fullName,email,phone,address,neighborhood}=this.profile;
 const data={fullName,email,phone,address,neighborhood};
 this.request(id?this.http.put<Profile>('/api/citizens/'+id,data):this.http.post<Profile>('/api/citizens',data),'Profile saved.');
 }
 private request(call:import('rxjs').Observable<Profile>,ok:string){
 this.busy.set(true);this.message.set('Please wait…');
 call.subscribe({next:p=>{this.profile=p;this.busy.set(false);this.message.set(ok);
 if(p.id && this.auth.subject)localStorage.setItem(this.key,String(p.id));},
 error:e=>{this.busy.set(false);this.message.set(e.status===409?'A profile already exists. Load it using your profile ID.':e.status===404?'No matching profile for this account.':'Could not access your profile. Please try again.');}});
 }
}
