import { Component } from '@angular/core';

/**
 * Miniature Smart City in pure CSS 3D (no images, no WebGL):
 * a rotating diorama platform with extruded buildings (front/top/side faces),
 * lit windows, a ring road with circulating cars, glowing street lamps,
 * trees and a soft sun. Slowly auto-rotates; drag horizontally to spin it.
 */
@Component({
  selector: 'ui-city-3d',
  template: `
    <div class="city3d-wrap" (pointerdown)="startDrag($event)" (pointermove)="moveDrag($event)" (pointerup)="stopDrag()" (pointerleave)="stopDrag()">
      <div class="city3d-scene">
        <div class="city3d-world" [style.transform]="'rotateX(58deg) rotateZ(' + angle + 'deg)'">
          <div class="city3d-ground"></div>
          <div class="city3d-road"></div>

          @for (b of buildings; track b.id) {
            <div class="bld" [style.left.px]="b.x" [style.top.px]="b.y" [style.--h]="b.h + 'px'" [style.--c]="b.color">
              <span class="face front"></span><span class="face top"></span><span class="face side"></span>
              <span class="roof-dot"></span>
            </div>
          }

          @for (l of lamps; track $index) {
            <span class="lamp3d" [style.left.px]="l.x" [style.top.px]="l.y"><i></i><b></b></span>
          }
          @for (t of trees; track $index) {
            <span class="tree3d" [style.left.px]="t.x" [style.top.px]="t.y"><i></i></span>
          }

          <div class="car3d c1"><i></i></div>
          <div class="car3d c2"><i></i></div>
          <div class="car3d c3"><i></i></div>
          <div class="beacon"><i></i><b></b></div>
        </div>
        <div class="city3d-shadow"></div>
      </div>
      <p class="city3d-hint">Drag to spin the city · <span class="live-dot"></span> live diorama</p>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .city3d-wrap { position: relative; height: 330px; perspective: 950px; overflow: hidden; border-radius: 20px;
      background: linear-gradient(180deg, #dff3ff 0%, #eef9ff 55%, #d9f2e2 115%); cursor: grab; touch-action: pan-y; user-select: none; }
    .city3d-wrap:active { cursor: grabbing; }
    .city3d-scene { position: absolute; inset: 0; display: grid; place-items: center; }
    .city3d-world { position: relative; width: 360px; height: 360px; transform-style: preserve-3d; transition: transform .08s linear; }
    .city3d-ground { position: absolute; inset: 0; border-radius: 28px;
      background:
        radial-gradient(circle at 30% 30%, rgba(255,255,255,.5), transparent 40%),
        linear-gradient(145deg, #bfe8c8, #8fd0a4 55%, #6fbf8f);
      box-shadow: 0 30px 60px -20px rgba(7,80,60,.55), inset 0 0 0 3px rgba(255,255,255,.35); }
    .city3d-road { position: absolute; inset: 108px; border-radius: 50%; border: 16px solid #475569;
      box-shadow: inset 0 0 0 3px rgba(255,255,255,.75); }
    .city3d-road::after { content:""; position:absolute; inset:6px; border-radius:50%; border:3px dashed rgba(255,214,64,.95); }

    .bld { --h: 60px; --c: #38bdf8; position: absolute; width: 34px; height: 34px; transform-style: preserve-3d; }
    .bld .face { position: absolute; inset: 0; }
    .bld .front { transform: translateZ(calc(var(--h) / 2)); background: linear-gradient(180deg, var(--c), color-mix(in srgb, var(--c) 70%, #0b3b5e));
      background-image: repeating-linear-gradient(0deg, transparent 0 7px, rgba(255,240,170,.75) 7px 10px, transparent 10px 15px),
                        linear-gradient(180deg, var(--c), color-mix(in srgb, var(--c) 70%, #0b3b5e)); }
    .bld .side { transform: rotateY(90deg) translateZ(17px); width: 34px; transform-origin: center;
      background: linear-gradient(180deg, color-mix(in srgb, var(--c) 72%, #082f49), color-mix(in srgb, var(--c) 48%, #082f49)); }
    .bld .side { left: 17px; }
    .bld .top { transform: rotateX(90deg) translateZ(calc(var(--h) / 2)); height: 34px;
      background: color-mix(in srgb, var(--c) 88%, #ffffff); }
    .bld .top { top: calc(var(--h) / -2); }
    .bld .roof-dot { position: absolute; left: 50%; top: 50%; width: 9px; height: 9px; border-radius: 50%; background: #ffe9a3;
      transform: translate(-50%,-50%) rotateX(90deg) translateZ(calc(var(--h) / 2 + 1px)); box-shadow: 0 0 10px 3px rgba(255,214,64,.8); }
    .bld { animation: bldGlow 3.4s ease-in-out infinite; }
    @keyframes bldGlow { 0%,100% { filter: brightness(1); } 50% { filter: brightness(1.10); } }

    .lamp3d { position: absolute; width: 4px; height: 26px; background: #33506b; border-radius: 3px; transform: translateZ(26px); transform-style: preserve-3d; }
    .lamp3d i { position: absolute; left: 50%; top: -8px; width: 11px; height: 11px; margin-left: -5px; border-radius: 50%;
      background: #ffe9a3; box-shadow: 0 0 14px 6px rgba(255,214,64,.85); animation: lampPulse 2.4s ease-in-out infinite; }
    .lamp3d b { position: absolute; left: 50%; top: -4px; width: 26px; height: 4px; margin-left: 2px; background: #33506b; border-radius: 3px; }
    @keyframes lampPulse { 0%,100% { opacity: 1; } 50% { opacity: .65; } }

    .tree3d { position: absolute; width: 5px; height: 14px; background: #7c4a21; border-radius: 2px; }
    .tree3d i { position: absolute; left: 50%; bottom: 10px; width: 24px; height: 24px; margin-left: -12px; border-radius: 50%;
      background: radial-gradient(circle at 35% 30%, #7be495, #2f9e63 70%); box-shadow: 0 8px 14px -6px rgba(7,80,60,.5); animation: treeSway 3.8s ease-in-out infinite; transform-origin: bottom center; }
    @keyframes treeSway { 0%,100% { transform: rotate(-3deg); } 50% { transform: rotate(3deg); } }

    .car3d { position: absolute; left: 50%; top: 50%; width: 30px; height: 15px; margin: -7px 0 0 -15px; border-radius: 7px 9px 6px 6px;
      background: linear-gradient(180deg, #fff, #cbd5e1); box-shadow: 0 6px 12px -4px rgba(15,23,42,.55); transform-style: preserve-3d; }
    .car3d i { position: absolute; inset: 3px 8px auto 8px; height: 6px; border-radius: 4px 4px 2px 2px; background: #7dd3fc; }
    .car3d.c1 { background: linear-gradient(180deg,#38bdf8,#0284c7); animation: drive1 9s linear infinite; }
    .car3d.c2 { background: linear-gradient(180deg,#fbbf24,#d97706); animation: drive2 13s linear infinite; }
    .car3d.c3 { background: linear-gradient(180deg,#f472b6,#db2777); animation: drive3 17s linear infinite reverse; }
    @keyframes drive1 { from { transform: rotate(0deg) translateX(130px) rotateY(90deg); } to { transform: rotate(360deg) translateX(130px) rotateY(90deg); } }
    @keyframes drive2 { from { transform: rotate(0deg) translateX(130px) rotateY(90deg); } to { transform: rotate(-360deg) translateX(130px) rotateY(90deg); } }
    @keyframes drive3 { from { transform: rotate(40deg) translateX(112px) rotateY(90deg); } to { transform: rotate(400deg) translateX(112px) rotateY(90deg); } }

    .beacon { position: absolute; left: 50%; top: 50%; width: 14px; height: 14px; margin: -7px; transform: translateZ(70px); }
    .beacon i { position: absolute; inset: 0; border-radius: 50%; border: 3px solid rgba(6,182,212,.9); animation: beaconPulse 2.6s ease-out infinite; }
    .beacon b { position: absolute; left: 50%; top: 50%; width: 9px; height: 9px; margin: -4px; border-radius: 50%; background: #06b6d4; box-shadow: 0 0 12px 4px rgba(6,182,212,.8); }
    @keyframes beaconPulse { 0% { transform: scale(.5); opacity: 1; } 100% { transform: scale(3.4); opacity: 0; } }

    .city3d-shadow { position: absolute; width: 340px; height: 60px; bottom: 28px; left: 50%; transform: translateX(-50%);
      background: radial-gradient(ellipse, rgba(7,55,99,.35), transparent 70%); filter: blur(6px); }
    .city3d-hint { position: absolute; left: 14px; bottom: 10px; margin: 0; font-size: .78rem; font-weight: 800; color: #0b4f82;
      background: rgba(255,255,255,.85); border-radius: 999px; padding: .35rem .75rem; backdrop-filter: blur(6px); }
    .live-dot { display:inline-block; width:8px; height:8px; border-radius:50%; background:#1fbf8f; margin-right:.3rem; animation: lampPulse 1.6s infinite; }
  `]
})
export class City3d {
  angle = 28;
  private dragging = false;
  private lastX = 0;
  readonly buildings = [
    { id: 1, x: 52, y: 60, h: 92, color: '#38bdf8' },
    { id: 2, x: 118, y: 44, h: 64, color: '#34d399' },
    { id: 3, x: 196, y: 58, h: 110, color: '#818cf8' },
    { id: 4, x: 268, y: 70, h: 74, color: '#fbbf24' },
    { id: 5, x: 300, y: 140, h: 56, color: '#f472b6' },
    { id: 6, x: 282, y: 222, h: 84, color: '#22d3ee' },
    { id: 7, x: 200, y: 270, h: 62, color: '#a78bfa' },
    { id: 8, x: 108, y: 258, h: 98, color: '#fb923c' },
    { id: 9, x: 44, y: 190, h: 70, color: '#2dd4bf' },
    { id: 10, x: 160, y: 150, h: 48, color: '#facc15' }
  ];
  readonly lamps = [
    { x: 96, y: 112 }, { x: 180, y: 100 }, { x: 252, y: 118 },
    { x: 262, y: 196 }, { x: 176, y: 250 }, { x: 92, y: 210 }
  ];
  readonly trees = [
    { x: 142, y: 96 }, { x: 232, y: 92 }, { x: 296, y: 176 },
    { x: 236, y: 292 }, { x: 128, y: 286 }, { x: 66, y: 250 }
  ];

  startDrag(event: PointerEvent): void {
    this.dragging = true;
    this.lastX = event.clientX;
  }

  moveDrag(event: PointerEvent): void {
    if (!this.dragging) return;
    const dx = event.clientX - this.lastX;
    this.lastX = event.clientX;
    this.angle = (this.angle + dx * 0.45 + 360) % 360;
  }

  stopDrag(): void {
    this.dragging = false;
  }
}
