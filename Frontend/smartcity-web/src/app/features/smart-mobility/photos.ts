import { Component, input, signal, inject, OnDestroy, viewChild, ElementRef } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

@Component({
  selector:'app-photo-picker',
  template:`
    <fieldset [disabled]="disabled() || pending()">
      <legend>{{label()}} (optional)</legend>
      <label>
        <input type="file" accept="image/jpeg,image/png" [attr.aria-label]="label()" (change)="select($event)">
        {{pending() ? 'Preparing…' : preview() ? 'Replace photo' : '+ Add photo'}}
      </label>
      <small>JPEG or PNG · up to 8 MB</small>
      @if(preview()){
        <img [src]="preview()" [alt]="label()">
        <button type="button" (click)="clear()">Remove photo</button>
      }
      @if(error()){<p role="alert">{{error()}}</p>}
    </fieldset>
  `,
  styles:[`
    fieldset{min-width:0;border:1px dashed #9ab8c4;background:#f6fafa;border-radius:14px;margin:18px 0;padding:14px}
    legend{font-size:14px;font-weight:650;color:#22465b}
    label,button{position:relative;display:inline-block;padding:9px 13px;border-radius:9px;background:white;color:#076b60;border:1px solid #b6d7d1;font:inherit;font-weight:600;cursor:pointer}
    label:focus-within{outline:2px solid #076b60}
    input{position:absolute;inset:0;opacity:0;width:100%;cursor:pointer}
    small{display:inline-block;margin:8px;color:#536e80}
    img{display:block;max-width:100%;max-height:220px;border-radius:10px;margin:12px 0}
    [role=alert],button{color:#a22340}
  `]
})
export class PhotoPicker {
  label=input.required<string>();
  disabled=input(false);
  pending=signal(false);
  preview=signal('');
  error=signal('');
  value(){return this.preview().split(',')[1] ?? null;}
  clear(){this.preview.set('');this.error.set('');}
  async select(event:Event){
    const field=event.target as HTMLInputElement;
    const file=field.files?.[0];
    if(!file) return;
    field.value='';
    this.clear();
    if(!['image/jpeg','image/png'].includes(file.type) || file.size>8_000_000){
      this.error.set('Choose a JPEG or PNG up to 8 MB.');return;
    }
    this.pending.set(true);
    let bitmap:ImageBitmap|undefined;
    try{
      bitmap=await createImageBitmap(file);
      const scale=Math.min(1,1440/Math.max(bitmap.width,bitmap.height));
      const canvas=document.createElement('canvas');
      canvas.width=Math.max(1,Math.round(bitmap.width*scale));
      canvas.height=Math.max(1,Math.round(bitmap.height*scale));
      const ctx=canvas.getContext('2d')!;
      ctx.fillStyle='white';
      ctx.fillRect(0,0,canvas.width,canvas.height);
      ctx.drawImage(bitmap,0,0,canvas.width,canvas.height);
      const jpeg=canvas.toDataURL('image/jpeg',0.82);
      if(!jpeg.startsWith('data:image/jpeg;base64,') || jpeg.length>2666600) throw new Error();
      this.preview.set(jpeg);
    }catch{this.error.set('Could not prepare this photo. Try a smaller JPEG or PNG.');}
    finally{bitmap?.close();this.pending.set(false);}
  }
}

@Component({
  selector:'app-evidence',
  template:`
    <button type="button" (click)="open()" [disabled]="loading()">{{loading() ? 'Loading…' : label()}}</button>
    @if(failed()){<span role="alert">Photo unavailable. Try again.</span>}
    <dialog #viewer (click)="viewer.close()" [attr.aria-label]="label()">
      <button type="button" (click)="viewer.close()">Close ×</button>
      @if(src()){<img [src]="src()" [alt]="label()">}
    </dialog>
  `,
  styles:[`
    button{background:#ebf6f5;border:1px solid #c6e0dd;color:#075e58;border-radius:9px;padding:9px 12px;margin:6px 5px 0 0;cursor:pointer;font:inherit;font-size:14px;font-weight:600}
    dialog{border:0;border-radius:16px;padding:14px;max-width:92vw}
    dialog::backdrop{background:#0b223bbd}
    img{display:block;max-width:85vw;max-height:75vh;margin-top:10px}
  `]
})
export class Evidence implements OnDestroy {
  label=input.required<string>();
  url=input.required<string>();
  src=signal('');
  failed=signal(false);
  loading=signal(false);
  private http=inject(HttpClient);
  private untilDestroyed=takeUntilDestroyed<Blob>();
  viewer=viewChild.required<ElementRef<HTMLDialogElement>>('viewer');
  open(){
    if(this.src()){this.viewer().nativeElement.showModal();return;}
    this.failed.set(false);this.loading.set(true);
    this.http.get(this.url(),{responseType:'blob'}).pipe(this.untilDestroyed).subscribe({
      next:blob=>{
        this.loading.set(false);
        this.src.set(URL.createObjectURL(blob));
        this.viewer().nativeElement.showModal();
      },
      error:()=>{this.failed.set(true);this.loading.set(false);}
    });
  }
  ngOnDestroy(){if(this.src())URL.revokeObjectURL(this.src());}
}
