import { Component } from '@angular/core';

/** Animated Smart City backdrop: slow drifting skyline silhouettes + signal pulses. Pure CSS, no images. */
@Component({
  selector: 'ui-city-pulse-bg',
  template: `
    <div class="pulse-bg" aria-hidden="true">
      <span class="orb o1"></span><span class="orb o2"></span><span class="orb o3"></span>
      <span class="ring r1"></span><span class="ring r2"></span><span class="ring r3"></span>
      <svg class="skyline" viewBox="0 0 1440 180" preserveAspectRatio="none">
        <path d="M0,180 L0,120 L60,120 L60,84 L120,84 L120,132 L180,132 L180,64 L250,64 L250,110 L320,110 L320,88 L390,88 L390,140 L450,140 L450,54 L530,54 L530,118 L600,118 L600,94 L670,94 L670,146 L740,146 L740,72 L820,72 L820,116 L890,116 L890,86 L960,86 L960,136 L1030,136 L1030,60 L1110,60 L1110,112 L1180,112 L1180,92 L1250,92 L1250,140 L1320,140 L1320,78 L1400,78 L1400,124 L1440,124 L1440,180 Z" fill="currentColor" opacity=".10"/>
      </svg>
      <div class="drift d1"></div><div class="drift d2"></div>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .pulse-bg { position: fixed; inset: 0; z-index: -1; overflow: hidden; pointer-events: none; color: #0891b2; }
    .orb { position: absolute; border-radius: 50%; filter: blur(2px); opacity: .5; animation: orbFloat 14s ease-in-out infinite; }
    .o1 { width: 340px; height: 340px; right: -80px; top: -120px; background: radial-gradient(circle, rgba(6,182,212,.35), transparent 65%); }
    .o2 { width: 420px; height: 420px; left: -160px; top: 22%; background: radial-gradient(circle, rgba(20,184,166,.30), transparent 65%); animation-delay: -5s; }
    .o3 { width: 260px; height: 260px; right: 18%; bottom: -90px; background: radial-gradient(circle, rgba(124,92,255,.22), transparent 65%); animation-delay: -9s; }
    @keyframes orbFloat { 0%,100% { transform: translateY(0) scale(1); } 50% { transform: translateY(-26px) scale(1.06); } }
    .ring { position: absolute; border-radius: 50%; border: 2px solid rgba(6,182,212,.35); animation: ringPulse 5s ease-out infinite; }
    .r1 { width: 90px; height: 90px; right: 16%; top: 12%; }
    .r2 { width: 90px; height: 90px; right: 16%; top: 12%; animation-delay: 1.7s; }
    .r3 { width: 90px; height: 90px; left: 12%; bottom: 16%; animation-delay: 3.2s; border-color: rgba(20,184,166,.35); }
    @keyframes ringPulse { 0% { transform: scale(.4); opacity: 0; } 25% { opacity: .8; } 100% { transform: scale(2.6); opacity: 0; } }
    .skyline { position: absolute; left: 0; right: 0; bottom: 0; width: 100%; height: 150px; }
    .drift { position: absolute; width: 180px; height: 14px; border-radius: 999px; background: rgba(255,255,255,.85); filter: blur(1px); opacity: .7; animation: driftMove 46s linear infinite; }
    .drift.d1 { top: 9%; } .drift.d2 { top: 20%; animation-duration: 68s; animation-delay: -24s; width: 120px; opacity: .5; }
    @keyframes driftMove { from { transform: translateX(-240px); } to { transform: translateX(calc(100vw + 240px)); } }
  `]
})
export class CityPulseBg {}
