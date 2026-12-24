import {Component,inject} from '@angular/core';
import {RouterLink} from '@angular/router';
import {AuthService} from '../../auth';
import {visibleModules} from '../../navigation';
@Component({selector:'app-home',imports:[RouterLink],template:`
<p class="eyebrow">SmartCity / Overview</p>
<h1>{{auth.username() ? 'Welcome, '+auth.username() : 'City services'}}</h1>
@if(auth.username() && !auth.roles().length){<p role="status">Access pending. Contact your municipality to activate your account.</p>}
@else{
<p class="muted">{{auth.username() ? 'Choose a service to get started.' : 'Sign in to access your city services.'}}</p>
<div class="city-grid">@for(item of links();track item.path){
<a class="card service-tile" [routerLink]="'/'+item.path"><svg viewBox="0 0 24 24"><path [attr.d]="item.icon"/></svg><h2>{{item.label}}</h2><span>{{item.detail}}</span></a>
}</div>}`})
export class Home {readonly auth=inject(AuthService);readonly links=()=>visibleModules(this.auth);}
