import { AfterViewInit, Component, ElementRef, Input, OnChanges, OnDestroy, SimpleChanges, ViewChild } from '@angular/core';
import * as THREE from 'three';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';

export interface CityPulseItem {
  id: number;
  code?: string;
  name?: string;
  title?: string;
  type?: string;
  kind?: string;
  status?: string;
  latitude: number;
  longitude: number;
  state?: string;
}

const STATUS_COLORS: Record<string, number> = {
  REPORTED: 0xff7a45, UNDER_REVIEW: 0xe8a100, ACCEPTED: 0x00a8e8, ASSIGNED: 0x7c5cff,
  IN_PROGRESS: 0x0a7dcc, RESOLVED: 0x1fbf8f, VERIFIED: 0x0d9d6c, CLOSED: 0x94a3b8,
  REOPENED: 0xff5d73, REJECTED: 0xff5d73, OPERATIONAL: 0x22c55e, OPEN: 0x22c55e
};

/**
 * Real 3D miniature city (Three.js / WebGL): extruded buildings with real
 * shadows, a ring road with circulating cars, glowing lamps, trees and a
 * pulsing incident beacon. OrbitControls: drag to rotate, scroll to zoom.
 * Incidents from the backend pulse are placed on the diorama by GPS offset.
 */
@Component({
  selector: 'ui-city-3d',
  template: `
    <div class="city3d-wrap">
      <div #canvasHost class="city3d-canvas"></div>
      <p class="city3d-hint">🖱️ Drag to orbit · scroll to zoom · <span class="live-dot"></span> live 3D twin</p>
      @if (selectedLabel) { <p class="city3d-selected">{{ selectedLabel }}</p> }
    </div>
  `,
  styles: [`
    :host { display: block; }
    .city3d-wrap { position: relative; height: 360px; border-radius: 20px; overflow: hidden;
      background: linear-gradient(180deg, #bfe6ff 0%, #e8f7ff 55%, #d9f2e2 115%);
      box-shadow: inset 0 0 0 2px rgba(255,255,255,.7), 0 24px 44px -20px rgba(8,145,178,.45); }
    .city3d-canvas { position: absolute; inset: 0; }
    .city3d-canvas canvas { display: block; }
    .city3d-hint { position: absolute; left: 14px; bottom: 10px; margin: 0; font-size: .78rem; font-weight: 800; color: #0b4f82;
      background: rgba(255,255,255,.88); border-radius: 999px; padding: .35rem .75rem; backdrop-filter: blur(6px); pointer-events: none; }
    .live-dot { display:inline-block; width:8px; height:8px; border-radius:50%; background:#1fbf8f; margin-right:.3rem; animation: cdPulse 1.6s infinite; }
    @keyframes cdPulse { 0%,100% { opacity:1; } 50% { opacity:.35; } }
    .city3d-selected { position: absolute; right: 14px; bottom: 12px; margin: 0; max-width: 62%;
      font-size: .82rem; font-weight: 800; color: #073763; background: rgba(255,255,255,.94); border: 2px solid #06b6d4;
      border-radius: 12px; padding: .5rem .75rem; pointer-events: none; animation: cdIn .3s ease; }
    @keyframes cdIn { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
  `]
})
export class City3d implements AfterViewInit, OnChanges, OnDestroy {
  @Input() pulse: CityPulseItem[] = [];
  @ViewChild('canvasHost') private host!: ElementRef<HTMLDivElement>;

  selectedLabel = '';

  private renderer: THREE.WebGLRenderer | null = null;
  private scene: THREE.Scene | null = null;
  private camera: THREE.PerspectiveCamera | null = null;
  private controls: OrbitControls | null = null;
  private raf = 0;
  private cars: THREE.Group[] = [];
  private beacons: THREE.Mesh[] = [];
  private incidentGroup: THREE.Group | null = null;
  private clock = new THREE.Clock();
  private destroyed = false;

  ngAfterViewInit(): void {
    this.initScene();
    this.renderPulse();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['pulse'] && this.scene) this.renderPulse();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    cancelAnimationFrame(this.raf);
    this.controls?.dispose();
    this.renderer?.dispose();
    this.host?.nativeElement.replaceChildren();
  }

  private initScene(): void {
    const host = this.host.nativeElement;
    const width = host.clientWidth || 640;
    const height = host.clientHeight || 360;

    this.renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    this.renderer.setSize(width, height);
    this.renderer.setPixelRatio(Math.min(2, window.devicePixelRatio || 1));
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    host.appendChild(this.renderer.domElement);

    this.scene = new THREE.Scene();
    this.camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 500);
    this.camera.position.set(14, 13, 16);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.06;
    this.controls.autoRotate = true;
    this.controls.autoRotateSpeed = 0.9;
    this.controls.minDistance = 8;
    this.controls.maxDistance = 42;
    this.controls.maxPolarAngle = Math.PI * 0.49;
    this.controls.target.set(0, 0.6, 0);
    this.controls.addEventListener('start', () => { this.controls!.autoRotate = false; });
    this.renderer.domElement.addEventListener('pointerdown', e => this.onSceneTap(e));

    // Lights: warm sun with real shadows + sky/hemisphere fill.
    const sun = new THREE.DirectionalLight(0xfff2cf, 2.6);
    sun.position.set(12, 20, 8);
    sun.castShadow = true;
    sun.shadow.mapSize.set(2048, 2048);
    sun.shadow.camera.left = -16; sun.shadow.camera.right = 16;
    sun.shadow.camera.top = 16; sun.shadow.camera.bottom = -16;
    this.scene.add(sun);
    this.scene.add(new THREE.HemisphereLight(0xbfe6ff, 0x7bc47f, 0.95));
    const fill = new THREE.DirectionalLight(0x9fd8ff, 0.5);
    fill.position.set(-10, 8, -10);
    this.scene.add(fill);

    this.buildCity();
    this.animate();
  }

  private buildCity(): void {
    if (!this.scene) return;
    const scene = this.scene;

    // Ground plate with beveled look.
    const ground = new THREE.Mesh(
      new THREE.BoxGeometry(20, 0.7, 20),
      new THREE.MeshStandardMaterial({ color: 0x8fd0a4, roughness: 0.95 })
    );
    ground.position.y = -0.35;
    ground.receiveShadow = true;
    scene.add(ground);

    // Sidewalk inner plate.
    const inner = new THREE.Mesh(
      new THREE.BoxGeometry(17.6, 0.16, 17.6),
      new THREE.MeshStandardMaterial({ color: 0xa7d9b6, roughness: 1 })
    );
    inner.position.y = 0.08;
    inner.receiveShadow = true;
    scene.add(inner);

    // Ring road.
    const road = new THREE.Mesh(
      new THREE.RingGeometry(4.4, 6.1, 72),
      new THREE.MeshStandardMaterial({ color: 0x475569, roughness: 0.9, side: THREE.DoubleSide })
    );
    road.rotation.x = -Math.PI / 2;
    road.position.y = 0.18;
    road.receiveShadow = true;
    scene.add(road);
    const lane = new THREE.Mesh(
      new THREE.RingGeometry(5.22, 5.32, 72),
      new THREE.MeshBasicMaterial({ color: 0xfde047, side: THREE.DoubleSide })
    );
    lane.rotation.x = -Math.PI / 2;
    lane.position.y = 0.2;
    scene.add(lane);

    // Straight avenues.
    const avenueMat = new THREE.MeshStandardMaterial({ color: 0x64748b, roughness: 0.9 });
    const mkAve = (w: number, d: number, x: number, z: number) => {
      const m = new THREE.Mesh(new THREE.BoxGeometry(w, 0.05, d), avenueMat);
      m.position.set(x, 0.19, z);
      m.receiveShadow = true;
      scene.add(m);
    };
    mkAve(20, 1.1, 0, 0);
    mkAve(1.1, 20, 0, 0);

    // Buildings (extruded boxes with lit-window texture generated on canvas).
    const spots: Array<[number, number, number, number, number]> = [
      [-7.4, -6.8, 2.6, 5.2, 3.0], [-3.4, -7.6, 2.2, 3.4, 2.4], [3.6, -7.2, 2.8, 6.0, 3.0],
      [7.4, -6.4, 2.2, 4.2, 2.4], [7.6, 1.8, 2.4, 3.6, 2.4], [6.8, 6.6, 2.8, 5.0, 3.0],
      [2.8, 7.4, 2.2, 3.2, 2.4], [-3.8, 7.2, 2.6, 4.6, 2.8], [-7.6, 6.2, 2.2, 3.8, 2.4],
      [-7.4, -1.8, 2.4, 4.0, 2.4], [-1.8, -3.2, 1.8, 2.6, 2.0], [1.9, 3.1, 1.8, 3.0, 2.0]
    ];
    const hues = [0x38bdf8, 0x34d399, 0x818cf8, 0xfbbf24, 0xf472b6, 0x22d3ee, 0xa78bfa, 0xfb923c, 0x2dd4bf, 0xfacc15, 0x60a5fa, 0xf87171];
    spots.forEach(([x, z, w, h, d], i) => {
      const geo = new THREE.BoxGeometry(w, h, d);
      const tex = this.windowTexture(hues[i % hues.length]);
      const mats = [
        new THREE.MeshStandardMaterial({ map: tex, roughness: 0.65 }),
        new THREE.MeshStandardMaterial({ map: tex, roughness: 0.65 }),
        new THREE.MeshStandardMaterial({ color: 0xf1f5f9, roughness: 0.8 }),
        new THREE.MeshStandardMaterial({ color: 0x94a3b8, roughness: 0.9 }),
        new THREE.MeshStandardMaterial({ map: tex, roughness: 0.65 }),
        new THREE.MeshStandardMaterial({ map: tex, roughness: 0.65 })
      ];
      const b = new THREE.Mesh(geo, mats);
      b.position.set(x, h / 2, z);
      b.castShadow = true;
      b.receiveShadow = true;
      scene.add(b);
    });

    // Central beacon (city pulse source).
    const beacon = new THREE.Mesh(
      new THREE.SphereGeometry(0.32, 20, 20),
      new THREE.MeshStandardMaterial({ color: 0x06b6d4, emissive: 0x06b6d4, emissiveIntensity: 1.4 })
    );
    beacon.position.set(0, 1.1, 0);
    scene.add(beacon);
    this.beacons.push(beacon);
    const tower = new THREE.Mesh(
      new THREE.CylinderGeometry(0.07, 0.12, 1.1, 10),
      new THREE.MeshStandardMaterial({ color: 0x33506b, roughness: 0.6 })
    );
    tower.position.set(0, 0.55, 0);
    tower.castShadow = true;
    scene.add(tower);

    // Street lamps with glowing heads + point-light feel via emissive.
    const poleMat = new THREE.MeshStandardMaterial({ color: 0x33506b, roughness: 0.5, metalness: 0.4 });
    const lampHeadMat = new THREE.MeshStandardMaterial({ color: 0xffe9a3, emissive: 0xffd64a, emissiveIntensity: 2.2 });
    [[-5.6, -5.6], [5.6, -5.6], [5.6, 5.6], [-5.6, 5.6], [0, -6.4], [0, 6.4], [-6.4, 0], [6.4, 0]].forEach(([x, z]) => {
      const g = new THREE.Group();
      const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.05, 0.08, 1.7, 8), poleMat);
      pole.position.y = 0.85;
      pole.castShadow = true;
      const head = new THREE.Mesh(new THREE.SphereGeometry(0.17, 14, 14), lampHeadMat);
      head.position.y = 1.78;
      g.add(pole, head);
      g.position.set(x, 0.16, z);
      scene.add(g);
    });

    // Trees.
    const trunkMat = new THREE.MeshStandardMaterial({ color: 0x7c4a21, roughness: 1 });
    const leafMat = new THREE.MeshStandardMaterial({ color: 0x2f9e63, roughness: 0.9 });
    [[-8.2, -3.4], [8.2, -3.2], [-8.4, 3.6], [8.4, 4.2], [-2.6, 8.4], [3.2, -8.4]].forEach(([x, z]) => {
      const g = new THREE.Group();
      const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.07, 0.1, 0.7, 8), trunkMat);
      trunk.position.y = 0.35;
      const crown = new THREE.Mesh(new THREE.SphereGeometry(0.55, 14, 14), leafMat);
      crown.position.y = 1.15;
      crown.castShadow = true;
      g.add(trunk, crown);
      g.position.set(x, 0.16, z);
      scene.add(g);
    });

    // Cars circulating on the ring road.
    const carColors = [0x38bdf8, 0xfbbf24, 0xf472b6];
    carColors.forEach((color, i) => {
      const car = new THREE.Group();
      const body = new THREE.Mesh(
        new THREE.BoxGeometry(0.9, 0.28, 0.45),
        new THREE.MeshStandardMaterial({ color, roughness: 0.35, metalness: 0.25 })
      );
      body.position.y = 0.28;
      body.castShadow = true;
      const cabin = new THREE.Mesh(
        new THREE.BoxGeometry(0.45, 0.22, 0.38),
        new THREE.MeshStandardMaterial({ color: 0xbae6fd, roughness: 0.15, metalness: 0.1 })
      );
      cabin.position.set(-0.05, 0.52, 0);
      cabin.castShadow = true;
      car.add(body, cabin);
      car.userData = { angle: (i * Math.PI * 2) / 3, speed: 0.25 + i * 0.07, radius: 5.25, dir: i === 2 ? -1 : 1 };
      scene.add(car);
      this.cars.push(car);
    });

    this.incidentGroup = new THREE.Group();
    scene.add(this.incidentGroup);
  }

  private windowTexture(color: number): THREE.CanvasTexture {
    const c = document.createElement('canvas');
    c.width = 128; c.height = 256;
    const ctx = c.getContext('2d')!;
    const col = '#' + color.toString(16).padStart(6, '0');
    ctx.fillStyle = col;
    ctx.fillRect(0, 0, 128, 256);
    ctx.fillStyle = 'rgba(255,240,170,0.95)';
    for (let y = 10; y < 246; y += 22) {
      for (let x = 10; x < 118; x += 24) {
        if (Math.random() > 0.35) ctx.fillRect(x, y, 13, 14);
      }
    }
    const tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
  }

  private renderPulse(): void {
    if (!this.scene || !this.incidentGroup) return;
    this.incidentGroup.clear();
    const origin = { lat: 36.862, lng: 10.195 };
    const scale = 2600; // metres -> world units (approx)
    for (const item of this.pulse) {
      if (item.latitude == null || item.longitude == null) continue;
      const dx = (item.longitude - origin.lng) * scale * Math.cos(origin.lat * Math.PI / 180);
      const dz = -(item.latitude - origin.lat) * scale;
      const clampedX = Math.max(-9.2, Math.min(9.2, dx));
      const clampedZ = Math.max(-9.2, Math.min(9.2, dz));
      const key = (item.status || item.state || 'OPERATIONAL').toUpperCase();
      const color = STATUS_COLORS[key] ?? (item.kind === 'ASSET' ? 0x22c55e : 0x00a8e8);
      const isIncident = item.kind === 'INCIDENT' || ['REPORTED','ACCEPTED','ASSIGNED','IN_PROGRESS','RESOLVED','REOPENED'].includes(key);
      const h = isIncident ? 1.6 : 0.9;
      const pin = new THREE.Mesh(
        new THREE.ConeGeometry(isIncident ? 0.34 : 0.26, h, 20),
        new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: isIncident ? 1.1 : 0.35, roughness: 0.4 })
      );
      pin.position.set(clampedX, 0.18 + h / 2 + (isIncident ? Math.sin(this.clock.elapsedTime) * 0.05 : 0), clampedZ);
      pin.rotation.x = Math.PI;
      pin.castShadow = true;
      pin.userData = { label: `${item.code || (item.kind === 'INCIDENT' ? 'Incident #' + item.id : item.name || item.title || '')} — ${item.status || item.state || ''}`.trim() };
      this.incidentGroup.add(pin);
      this.beacons.push(pin);
    }
  }

  private animate = (): void => {
    if (this.destroyed) return;
    this.raf = requestAnimationFrame(this.animate);
    const t = this.clock.getElapsedTime();
    this.controls?.update();

    for (const car of this.cars) {
      const u = car.userData as { angle: number; speed: number; radius: number; dir: number };
      u.angle += u.speed * u.dir * 0.016;
      const x = Math.cos(u.angle) * u.radius;
      const z = Math.sin(u.angle) * u.radius;
      car.position.set(x, 0.32, z);
      car.rotation.y = -u.angle + (u.dir > 0 ? 0 : Math.PI);
    }
    this.beacons.forEach((b, i) => {
      const s = 1 + Math.sin(t * 3 + i) * 0.12;
      b.scale.setScalar(s);
      if (b.geometry instanceof THREE.ConeGeometry) {
        b.position.y += Math.sin(t * 2 + i) * 0.0015;
      }
    });

    // Raycast-free hover label update is handled on click via renderer.domElement listener below.
    this.renderer?.render(this.scene!, this.camera!);
  };

  private onSceneTap(event: PointerEvent): void {
    if (!this.renderer || !this.scene || !this.camera || !this.incidentGroup) return;
    const rect = this.renderer.domElement.getBoundingClientRect();
    const ndc = new THREE.Vector2(
      ((event.clientX - rect.left) / rect.width) * 2 - 1,
      -((event.clientY - rect.top) / rect.height) * 2 + 1
    );
    const raycaster = new THREE.Raycaster();
    raycaster.setFromCamera(ndc, this.camera);
    const hits = raycaster.intersectObjects(this.incidentGroup.children, false);
    const first = hits[0];
    this.selectedLabel = first ? String(first.object.userData['label'] || '') : '';
  }
}
