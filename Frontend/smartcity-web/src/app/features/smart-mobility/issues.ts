import { Component, inject, signal, input, computed } from '@angular/core';
import { PhotoPicker, Evidence } from './photos';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, timer, finalize } from 'rxjs';
import { MobilityAuthService } from './services/mobility-auth.service';
import { MobilityService } from './services/mobility.service';

export const reportsUrl = '/api/mobility/reports';
export interface Issue {
  id:number; kind:string; state:string; priority:string; road:string|null; roadId:number|null;
  lat:number|null; lon:number|null; location:string|null; description:string|null;
  reportPhoto:number|null; beforePhoto:number|null; afterPhoto:number|null;
  technician:string|null; note:string|null; updated:string; mine:boolean;
}
export function active(i:Issue) { return i.state==='ASSIGNED' || i.state==='IN_PROGRESS'; }

@Component({
  selector:'app-issues',
  imports:[DatePipe, FormsModule, RouterLink, PhotoPicker, Evidence],
  templateUrl:'./issues.html',
  styleUrls:['./issues.css']
})
export class Issues {
  private http=inject(HttpClient);
  readonly role=inject(MobilityAuthService).role;
  readonly agent=this.role==='agent';
  readonly tech=this.role==='technician';
  readonly context=input<{id:number; status:string; level?:string}[]>([]);
  condition(id:number|null){ return this.context().find(r=>r.id===id); }
  readonly supplied=input<Issue[]|null>(null);
  readonly own=input(false);
  readonly reports=signal<Issue[]>([]);
  readonly roster=signal<string[]>([]);
  readonly busy=signal(false);
  readonly error=signal('');
  readonly loadError=signal('');
  readonly ready=signal(false);
  readonly history=signal(false);
  readonly draft:Record<number,{priority:string;technician:string;note:string}>={};
  readonly items=computed(() => (this.supplied() ?? this.reports())
    .filter(i => !this.own() || i.mine)
    .filter(i => !this.agent && !this.tech || this.history() === ['REJECTED','RESOLVED'].includes(i.state))
    .sort((a,b) => Number(!active(a) && a.state!=='PENDING')-Number(!active(b) && b.state!=='PENDING') || Number(b.priority==='CRITICAL')-Number(a.priority==='CRITICAL') || b.updated.localeCompare(a.updated)));
  readonly states:Record<string,string>={PENDING:'Awaiting review',ASSIGNED:'Assigned',IN_PROGRESS:'In progress',RESOLVED:'Resolved',REJECTED:'Rejected'};

  constructor(){
    if(this.agent) this.http.get<string[]>(reportsUrl+'/roster').subscribe({
      next:r=>this.roster.set(r),error:()=>this.error.set('Unable to load technicians. Reload to retry.')
    });
    if(!this.tech && !this.agent) return;
    timer(0,15000).pipe(exhaustMap(()=>this.http.get<Issue[]>(reportsUrl,{params:{role:this.tech?'TECHNICIAN':'MUNICIPAL_AGENT'}}).pipe(
      catchError(e=>{this.loadError.set(MobilityService.errorMessage(e));return EMPTY;})
    )),takeUntilDestroyed()).subscribe(rows=>{
      if(this.busy()) return;
      for(const i of rows) this.draft[i.id] ??= {priority:i.priority,technician:'',note:''};
      this.reports.set(rows); this.loadError.set(''); this.ready.set(true);
    });
  }

  photoUrl(id:number, photoId:number){
    const role=this.tech?'TECHNICIAN':this.agent?'MUNICIPAL_AGENT':'CITIZEN';
    return reportsUrl+'/'+id+'/photos/'+photoId+'?role='+role;
  }

  change(i:Issue,state:string,photo:string|null=null){
    if(this.busy()) return;
    const data=this.draft[i.id];
    this.error.set('');
    if((state==='RESOLVED'||state==='REJECTED') && !data.note.trim()){
      this.error.set('Enter a reason or completion report first.');return;
    }
    this.busy.set(true);
    this.http.post<Issue>(reportsUrl+'/'+i.id+(this.tech?'/work':'/review'),{...data,state,photo})
      .pipe(finalize(()=>this.busy.set(false))).subscribe({
        next:row=>this.reports.update(list=>list.map(old=>old.id===row.id?row:old)),
        error:e=>this.error.set(e.status===409?'This report has already changed. Refresh the page.':MobilityService.errorMessage(e))
      });
  }
}

// Keep router input binding separate from the optional data supplied by parent dashboards.
@Component({
  imports: [Issues],
  template: '<app-issues />'
})
export class TechnicianMissions {}
