import {Component,inject,signal} from '@angular/core';
import {DatePipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {HttpClient} from '@angular/common/http';
import {AuthService} from '../../auth';
interface Facility {id:number;name:string;type:string;address:string;openingHours:string;capacity:number;status:string}
interface Activity {id:number;title:string;facilityName:string;startTime:string;remainingPlaces:number}
interface Slot {id:number;startTime:string;endTime:string}
@Component({imports:[FormsModule,DatePipe],template:`
<p class="eyebrow">Community</p><h1>Smart Places</h1>
<div class="city-toolbar">
<label>Find a facility<input type="search" [(ngModel)]="query" placeholder="Name, address or type"></label>
<button class="btn outline" (click)="reload()">Refresh</button>
@if(auth.staff()){<button class="btn" (click)="adding=!adding">{{adding?'Close':'+ Add facility'}}</button>}
</div>
@if(adding){
<form class="card" #form="ngForm" (ngSubmit)="create()">
<h2>New facility</h2>
<div class="city-fields">
<label>Name<input required maxlength="255" name="name" [(ngModel)]="draft.name"></label>
<label>Type<select name="type" [(ngModel)]="draft.type">@for(t of types;track t){<option [value]="t">{{t.replaceAll('_',' ')}}</option>}</select></label>
<label>Address<input required maxlength="255" name="address" [(ngModel)]="draft.address"></label>
<label>Capacity<input required type="number" min="1" name="capacity" [(ngModel)]="draft.capacity"></label>
<label>Opening hours<input maxlength="255" name="hours" [(ngModel)]="draft.openingHours"></label>
</div><button class="btn" [disabled]="form.invalid || saving()">Save facility</button></form>}
<p role="status">{{notice()}}</p>
<h2>Public facilities</h2>
<div class="city-grid">
@for(p of filtered();track p.id){
<article class="card"><span class="eyebrow">{{p.type.replaceAll('_',' ')}}</span>
<h2>{{p.name}}</h2><p>{{p.address}}</p><p class="muted">{{p.openingHours}} · Capacity {{p.capacity}} · {{p.status}}</p>
<button class="btn outline" (click)="showSlots(p)">{{selected()===p.id?'Hide times':'Available times'}}</button>
@if(selected()===p.id){<p role="status">{{slotMessage()}}</p>
@for(s of slots();track s.id){<p>{{s.startTime|date:'medium'}} – {{s.endTime|date:'shortTime'}}</p>}}
</article>
} @empty {<p class="muted">{{facilityState() || 'No matching facilities.'}}</p>}
</div>
<h2>Upcoming activities</h2>
<div class="city-grid">@for(a of activities();track a.id){
<article class="card"><strong>{{a.title}}</strong><p>{{a.facilityName}}</p><p>{{a.startTime|date:'medium'}} · {{a.remainingPlaces}} places left</p></article>
} @empty {<p class="muted">{{activityState()}}</p>}</div>`})
export class SmartPlaces {
 readonly auth=inject(AuthService);
 private http=inject(HttpClient);
 private base='/api/smartPlaces';
 types=['LIBRARY','SPORTS_FIELD','SPORTS_CENTER','CULTURAL_CENTER','COMMUNITY_HALL','PUBLIC_PARK','SWIMMING_POOL','YOUTH_CENTER','OTHER'];
 query='';adding=false;draft=this.empty();
 empty(){return {name:'',address:'',capacity:1,openingHours:'',type:'LIBRARY'};}
 facilities=signal<Facility[]>([]); activities=signal<Activity[]>([]);slots=signal<Slot[]>([]);
 selected=signal<number|null>(null);saving=signal(false);notice=signal('');
 facilityState=signal('');activityState=signal('');slotMessage=signal('');
 constructor(){this.reload();}
 filtered(){return this.facilities().filter(p=>[p.name,p.address,p.type.replaceAll('_',' ')].join(' ').toLowerCase().includes(this.query.trim().toLowerCase()));}
 reload(){
 this.selected.set(null);this.facilityState.set('Loading facilities…');this.activityState.set('Loading activities…');
 this.facilities.set([]);this.activities.set([]);
 this.http.get<Facility[]>(this.base+'/facilities').subscribe({next:data=>{this.facilities.set(data);this.facilityState.set(data.length?'':'No facilities yet.');},error:()=>this.facilityState.set('Unable to load facilities. Try Refresh.')});
 this.http.get<Activity[]>(this.base+'/activities/upcoming').subscribe({next:data=>{this.activities.set(data);this.activityState.set('No upcoming activities.');},error:()=>this.activityState.set('Unable to load activities. Try Refresh.')});
 }
 showSlots(p:Facility){
 if(this.selected()===p.id){this.selected.set(null);return;}
 this.selected.set(p.id);this.slots.set([]);this.slotMessage.set('Loading…');
 this.http.get<Slot[]>(this.base+'/slots/facility/'+p.id+'/available').subscribe({next:data=>{if(this.selected()===p.id){this.slots.set(data);this.slotMessage.set(data.length?'':'No available times.');}},error:()=>{if(this.selected()===p.id)this.slotMessage.set('Unable to load times.');}});
 }
 create(){
 if(!this.auth.staff()||this.saving())return;
 this.saving.set(true);
 this.http.post(this.base+'/facilities',{...this.draft,managerId:this.auth.subject}).subscribe({
 next:()=>{this.adding=false;this.draft=this.empty();this.query='';this.saving.set(false);this.notice.set('Facility added.');this.reload();},
 error:()=>{this.saving.set(false);this.notice.set('Facility could not be saved. Check the details and try again.');}});
 }
}
