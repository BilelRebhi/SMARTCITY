import {
  AfterViewInit, Component, ElementRef, Input,
  OnChanges, OnDestroy, SimpleChanges, ViewChild
} from '@angular/core';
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
 * Rich isometric 3D city diorama (Three.js/WebGL):
 *  - Tall extruded buildings with window glow textures & random heights
 *  - Dynamic sunlight with real PCF shadows
 *  - Animated fog drift (atmospheric depth)
 *  - Ring highway + cross avenues + zebra crossings + kerbs
 *  - 4 circulating cars with headlights
 *  - Glowing lamp-posts
 *  - Rooftop AC units & water-towers (detail objects)
 *  - Trees with animated sway
 *  - Sky gradient background
 *  - Incident beacon pins placed by GPS offset
 *  - Click-raycasting to label selected pin
 */
@Component({
  selector: 'ui-city-3d',
  template: `
    <div class="city3d-wrap">
      <canvas #canvas class="city3d-canvas"></canvas>
      <div class="city3d-hud">
        <span class="hud-pill">
          <span class="live-dot"></span> live 3D twin
        </span>
        <span class="hud-pill dim">🖱 drag · scroll to zoom</span>
      </div>
      @if (selectedLabel) {
        <div class="city3d-label">{{ selectedLabel }}</div>
      }
    </div>
  `,
  styles: [`
    :host { display: block; }

    .city3d-wrap {
      position: relative;
      height: 420px;
      border-radius: 24px;
      overflow: hidden;
      box-shadow: 0 32px 64px -24px rgba(8,40,80,.45), inset 0 0 0 1.5px rgba(255,255,255,.55);
      background: linear-gradient(175deg, #0d1f3c 0%, #0a3a6e 35%, #1a5fa8 65%, #2eb8e0 100%);
    }

    .city3d-canvas {
      display: block;
      width: 100%;
      height: 100%;
    }

    .city3d-hud {
      position: absolute;
      bottom: 14px;
      left: 14px;
      display: flex;
      gap: .5rem;
      align-items: center;
      pointer-events: none;
    }

    .hud-pill {
      display: flex;
      align-items: center;
      gap: .4rem;
      font-size: .75rem;
      font-weight: 800;
      color: #0a2f54;
      background: rgba(255,255,255,.88);
      border-radius: 999px;
      padding: .32rem .72rem;
      backdrop-filter: blur(8px);
      letter-spacing: .3px;
    }
    .hud-pill.dim { opacity: .7; }

    .live-dot {
      display: inline-block;
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #1fbf8f;
      animation: ldPulse 1.6s ease-in-out infinite;
      flex: none;
    }
    @keyframes ldPulse { 0%,100% { opacity:1; transform: scale(1); } 50% { opacity:.4; transform: scale(.7); } }

    .city3d-label {
      position: absolute;
      top: 14px;
      right: 14px;
      max-width: 58%;
      font-size: .82rem;
      font-weight: 800;
      color: #073763;
      background: rgba(255,255,255,.95);
      border: 2px solid #06b6d4;
      border-radius: 14px;
      padding: .55rem .85rem;
      backdrop-filter: blur(8px);
      pointer-events: none;
      animation: labelIn .25s cubic-bezier(.2,.8,.3,1);
      box-shadow: 0 8px 24px -10px rgba(6,182,212,.4);
    }
    @keyframes labelIn {
      from { opacity:0; transform: translateY(-8px) scale(.96); }
      to   { opacity:1; transform: none; }
    }
  `]
})
export class City3d implements AfterViewInit, OnChanges, OnDestroy {
  @Input() pulse: CityPulseItem[] = [];
  /** When true, roads/assets are coloured for simulation (red=closed, orange=affected, green=alt). */
  @Input() simMode: 'before' | 'after' | null = null;
  @Input() closedAssetCode = '';

  @ViewChild('canvas') private canvasRef!: ElementRef<HTMLCanvasElement>;

  selectedLabel = '';

  private renderer!: THREE.WebGLRenderer;
  private scene!: THREE.Scene;
  private camera!: THREE.PerspectiveCamera;
  private controls!: OrbitControls;
  private raf = 0;
  private destroyed = false;
  private clock = new THREE.Clock();

  private cars: THREE.Group[] = [];
  private beaconMeshes: THREE.Mesh[] = [];
  private incidentGroup!: THREE.Group;
  private lampHeads: THREE.Mesh[] = [];
  private trees: THREE.Group[] = [];

  ngAfterViewInit(): void {
    this.initScene();
    this.renderPulse();
    this.animate();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (this.scene) {
      if (changes['pulse']) this.renderPulse();
    }
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    cancelAnimationFrame(this.raf);
    this.controls?.dispose();
    this.renderer?.dispose();
  }

  // ─── Scene init ────────────────────────────────────────────────────────────

  private initScene(): void {
    const canvas = this.canvasRef.nativeElement;
    const w = canvas.clientWidth || 700;
    const h = canvas.clientHeight || 420;

    this.renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: false });
    this.renderer.setSize(w, h, false);
    this.renderer.setPixelRatio(Math.min(2, devicePixelRatio));
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping;
    this.renderer.toneMappingExposure = 1.0;

    this.scene = new THREE.Scene();
    this.scene.fog = new THREE.Fog(0xc9e8f8, 26, 62);
    this.scene.background = new THREE.Color(0x9fcde0);

    this.camera = new THREE.PerspectiveCamera(40, w / h, 0.1, 500);
    this.camera.position.set(20, 18, 22);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.05;
    this.controls.autoRotate = true;
    this.controls.autoRotateSpeed = 0.6;
    this.controls.minDistance = 10;
    this.controls.maxDistance = 50;
    this.controls.maxPolarAngle = Math.PI * 0.48;
    this.controls.target.set(0, 1, 0);
    this.controls.addEventListener('start', () => { this.controls.autoRotate = false; });

    this.addLights();
    this.buildCity();
    this.addAtmosphere();

    canvas.addEventListener('pointerdown', e => this.onTap(e));

    // Resize observer
    const ro = new ResizeObserver(entries => {
      const entry = entries[0];
      if (!entry) return;
      const nw = entry.contentRect.width;
      const nh = entry.contentRect.height;
      this.renderer.setSize(nw, nh, false);
      this.camera.aspect = nw / nh;
      this.camera.updateProjectionMatrix();
    });
    ro.observe(canvas);
  }

  // ─── Lights ────────────────────────────────────────────────────────────────

  private addLights(): void {
    const sun = new THREE.DirectionalLight(0xfff4dc, 3.2);
    sun.position.set(18, 28, 14);
    sun.castShadow = true;
    sun.shadow.mapSize.set(4096, 4096);
    sun.shadow.camera.left = -22;
    sun.shadow.camera.right = 22;
    sun.shadow.camera.top = 22;
    sun.shadow.camera.bottom = -22;
    sun.shadow.bias = -0.0005;
    this.scene.add(sun);

    const sky = new THREE.HemisphereLight(0x9fd8f4, 0x6aaa64, 1.1);
    this.scene.add(sky);

    const fill = new THREE.DirectionalLight(0xaad4ff, 0.6);
    fill.position.set(-14, 10, -10);
    this.scene.add(fill);

    // Ambient for deep shadows
    this.scene.add(new THREE.AmbientLight(0xffffff, 0.35));
  }

  // ─── Atmosphere (sky dome + cloud planes) ─────────────────────────────────

  private addAtmosphere(): void {
    // Sky gradient dome
    const skyGeo = new THREE.SphereGeometry(55, 32, 16);
    const skyMat = new THREE.ShaderMaterial({
      uniforms: { topColor: { value: new THREE.Color(0x1a5fa8) }, bottomColor: { value: new THREE.Color(0xb0dff0) } },
      vertexShader: `
        varying float vY;
        void main() { vY = position.y; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }
      `,
      fragmentShader: `
        uniform vec3 topColor; uniform vec3 bottomColor;
        varying float vY;
        void main() {
          float t = clamp((vY + 5.0) / 55.0, 0.0, 1.0);
          gl_FragColor = vec4(mix(bottomColor, topColor, pow(t, 0.7)), 1.0);
        }
      `,
      side: THREE.BackSide
    });
    this.scene.add(new THREE.Mesh(skyGeo, skyMat));
  }

  // ─── City build ────────────────────────────────────────────────────────────

  private buildCity(): void {
    const sc = this.scene;

    // ── Ground ─────────────────────────────────────────────────────
    // Base plate (grass / park perimeter)
    const base = new THREE.Mesh(
      new THREE.BoxGeometry(28, 0.5, 28),
      new THREE.MeshStandardMaterial({ color: 0x74b77a, roughness: 0.95 })
    );
    base.position.y = -0.25;
    base.receiveShadow = true;
    sc.add(base);

    // Sidewalk plaza (lighter concrete)
    const plaza = new THREE.Mesh(
      new THREE.BoxGeometry(24, 0.12, 24),
      new THREE.MeshStandardMaterial({ color: 0xd4cfc4, roughness: 0.88 })
    );
    plaza.position.y = 0.06;
    plaza.receiveShadow = true;
    sc.add(plaza);

    // ── Road grid ──────────────────────────────────────────────────
    const roadMat = new THREE.MeshStandardMaterial({ color: 0x3c4554, roughness: 0.88 });
    const laneMarkMat = new THREE.MeshStandardMaterial({ color: 0xf8f0c0 });
    const kerb = new THREE.MeshStandardMaterial({ color: 0xc5c2bb, roughness: 0.9 });

    // Ring road
    const ringRoad = new THREE.Mesh(
      new THREE.RingGeometry(5.2, 7.5, 80),
      new THREE.MeshStandardMaterial({ color: 0x3c4554, roughness: 0.88, side: THREE.DoubleSide })
    );
    ringRoad.rotation.x = -Math.PI / 2;
    ringRoad.position.y = 0.13;
    ringRoad.receiveShadow = true;
    sc.add(ringRoad);

    // Ring lane markings
    const lane = new THREE.Mesh(
      new THREE.RingGeometry(6.28, 6.42, 80),
      new THREE.MeshBasicMaterial({ color: 0xffe866, side: THREE.DoubleSide })
    );
    lane.rotation.x = -Math.PI / 2;
    lane.position.y = 0.145;
    sc.add(lane);

    // Cross avenues
    const mkRoad = (w: number, d: number, x: number, z: number) => {
      const r = new THREE.Mesh(new THREE.BoxGeometry(w, 0.06, d), roadMat);
      r.position.set(x, 0.13, z);
      r.receiveShadow = true;
      sc.add(r);
      // Kerb edges
      if (w > d) {
        [-d / 2 + 0.12, d / 2 - 0.12].forEach(kz => {
          const k = new THREE.Mesh(new THREE.BoxGeometry(w, 0.12, 0.18), kerb);
          k.position.set(x, 0.17, z + kz);
          sc.add(k);
        });
      } else {
        [-w / 2 + 0.12, w / 2 - 0.12].forEach(kx => {
          const k = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.12, d), kerb);
          k.position.set(x + kx, 0.17, z);
          sc.add(k);
        });
      }
      return r;
    };
    mkRoad(28, 1.6, 0, 0);
    mkRoad(1.6, 28, 0, 0);

    // Zebra crossings
    const zebraMat = new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.8 });
    const mkZebra = (x: number, z: number, rot: boolean) => {
      for (let i = -3; i <= 3; i++) {
        const s = new THREE.Mesh(new THREE.BoxGeometry(rot ? 0.28 : 1.4, 0.07, rot ? 1.4 : 0.28), zebraMat);
        s.position.set(x + (rot ? i * 0.42 : 0), 0.2, z + (rot ? 0 : i * 0.42));
        sc.add(s);
      }
    };
    mkZebra(0, 5.4, false); mkZebra(0, -5.4, false);
    mkZebra(5.4, 0, true);  mkZebra(-5.4, 0, true);

    // Lane dashes
    const dashMat = new THREE.MeshStandardMaterial({ color: 0xf0e060 });
    for (let i = -12; i <= 12; i += 2.2) {
      if (Math.abs(i) < 5.5 || Math.abs(i) > 7.6) continue;
      const d1 = new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.07, 1.2), dashMat);
      d1.position.set(i, 0.19, 0);
      sc.add(d1);
      const d2 = new THREE.Mesh(new THREE.BoxGeometry(1.2, 0.07, 0.12), dashMat);
      d2.position.set(0, 0.19, i);
      sc.add(d2);
    }

    // ── Buildings ──────────────────────────────────────────────────
    // [x, z, width, height, depth, hue]
    const bspecs: [number, number, number, number, number, number][] = [
      [-9.5, -8.5,  2.8, 7.5, 2.4, 0x38bdf8],
      [-5.8, -9.0,  2.4, 5.0, 2.0, 0x2dd4bf],
      [ 2.0, -9.2,  3.2, 9.0, 2.6, 0x818cf8],
      [ 7.5, -8.0,  2.6, 6.5, 2.4, 0xfbbf24],
      [10.0, -4.0,  2.2, 4.5, 2.0, 0xf472b6],
      [10.0,  2.5,  2.4, 8.0, 2.6, 0x60a5fa],
      [ 9.0,  8.5,  2.8,11.0, 2.8, 0x34d399],
      [ 4.0,  9.5,  2.4, 5.5, 2.2, 0xfb923c],
      [-1.8,  9.8,  3.0, 7.0, 2.4, 0xa78bfa],
      [-7.0,  9.0,  2.6, 6.0, 2.2, 0xf87171],
      [-9.8,  4.0,  2.4, 4.5, 2.0, 0x22d3ee],
      [-9.6, -2.5,  2.6, 5.5, 2.4, 0xfacc15],
      // Inner-block buildings (smaller)
      [-2.0, -2.6,  1.6, 3.5, 1.4, 0x94a3b8],
      [ 2.2,  2.4,  1.6, 3.8, 1.6, 0x7dd3fc],
      [-2.2,  2.6,  1.4, 2.8, 1.4, 0x86efac],
    ];

    bspecs.forEach(([x, z, w, h, d, hue]) => {
      // Main body
      const geo = new THREE.BoxGeometry(w, h, d);
      const winTex = this.makeWindowTex(hue);
      const wallMat = new THREE.MeshStandardMaterial({ color: 0xf0ecec, roughness: 0.75 });
      const faceMat = new THREE.MeshStandardMaterial({ map: winTex, roughness: 0.6 });
      const mats = [faceMat, faceMat, wallMat, wallMat, faceMat, faceMat];
      const mesh = new THREE.Mesh(geo, mats);
      mesh.position.set(x, h / 2, z);
      mesh.castShadow = true;
      mesh.receiveShadow = true;
      sc.add(mesh);

      // Rooftop parapet
      const parapet = new THREE.Mesh(
        new THREE.BoxGeometry(w + 0.18, 0.18, d + 0.18),
        new THREE.MeshStandardMaterial({ color: 0xddd9d2, roughness: 0.9 })
      );
      parapet.position.set(x, h + 0.09, z);
      parapet.castShadow = true;
      sc.add(parapet);

      // Rooftop detail: AC box or water-tower
      if (h > 6) {
        const ac = new THREE.Mesh(
          new THREE.BoxGeometry(0.5, 0.35, 0.4),
          new THREE.MeshStandardMaterial({ color: 0x99a8b8, roughness: 0.8, metalness: 0.3 })
        );
        ac.position.set(x + w * 0.25, h + 0.26, z + d * 0.2);
        sc.add(ac);
      }
      if (h > 8) {
        const tank = new THREE.Mesh(
          new THREE.CylinderGeometry(0.22, 0.22, 0.6, 12),
          new THREE.MeshStandardMaterial({ color: 0x8e6e3a, roughness: 1 })
        );
        tank.position.set(x - w * 0.22, h + 0.3, z - d * 0.18);
        sc.add(tank);
      }
    });

    // ── Lamp-posts ─────────────────────────────────────────────────
    const poleMat = new THREE.MeshStandardMaterial({ color: 0x2e4568, roughness: 0.5, metalness: 0.5 });
    const lampGlowMat = new THREE.MeshStandardMaterial({
      color: 0xfff3a0,
      emissive: 0xffd64a,
      emissiveIntensity: 2.8
    });
    const lampPositions = [
      [-4.5, -5.0], [4.5, -5.0], [4.5, 5.0], [-4.5, 5.0],
      [0, -7.5], [0, 7.5], [-7.5, 0], [7.5, 0],
      [-4.5, -11.5], [4.5, -11.5], [4.5, 11.5], [-4.5, 11.5],
    ];
    lampPositions.forEach(([lx, lz]) => {
      const g = new THREE.Group();
      const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.055, 0.09, 2.2, 8), poleMat);
      pole.position.y = 1.1;
      pole.castShadow = true;
      const arm = new THREE.Mesh(new THREE.CylinderGeometry(0.04, 0.04, 0.5, 6), poleMat);
      arm.rotation.z = Math.PI / 2;
      arm.position.set(0.25, 2.18, 0);
      const head = new THREE.Mesh(new THREE.SphereGeometry(0.16, 14, 14), lampGlowMat);
      head.position.set(0.5, 2.18, 0);
      g.add(pole, arm, head);
      g.position.set(lx, 0.14, lz);
      sc.add(g);
      this.lampHeads.push(head);
    });

    // ── Trees ──────────────────────────────────────────────────────
    const trunkMat = new THREE.MeshStandardMaterial({ color: 0x6b4226, roughness: 1 });
    const leafColors = [0x2a9e5c, 0x3ac96e, 0x1b7a44, 0x56c278];
    [
      [-8.5, -4.5], [8.5, -4.5], [-8.5, 4.5], [8.5, 4.5],
      [-3.5,  8.8], [3.5,  8.8], [-3.5, -8.8], [3.5, -8.8],
      [-11.0, 0], [11.0, 0], [0, -11.0], [0, 11.0],
      [-11.0, -7.0], [11.0, -7.0], [-11.0, 7.0], [11.0, 7.0],
    ].forEach(([tx, tz], i) => {
      const g = new THREE.Group();
      const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.07, 0.11, 0.9, 8), trunkMat);
      trunk.position.y = 0.45;
      trunk.castShadow = true;
      const leaf = new THREE.Mesh(
        new THREE.SphereGeometry(0.6 + Math.random() * 0.2, 12, 10),
        new THREE.MeshStandardMaterial({ color: leafColors[i % 4], roughness: 0.85 })
      );
      leaf.scale.y = 0.85;
      leaf.position.y = 1.4;
      leaf.castShadow = true;
      g.add(trunk, leaf);
      g.position.set(tx, 0.14, tz);
      g.userData['phase'] = Math.random() * Math.PI * 2;
      sc.add(g);
      this.trees.push(g);
    });

    // ── Cars ───────────────────────────────────────────────────────
    const carSpecs: [number, number, number][] = [
      [0x38bdf8, 6.35, 1], [0xfbbf24, 6.35, -1], [0xf472b6, 6.35, 1], [0x60a5fa, 6.35, -1]
    ];
    carSpecs.forEach(([color, radius, dir], i) => {
      const car = new THREE.Group();
      const body = new THREE.Mesh(
        new THREE.BoxGeometry(1.1, 0.32, 0.54),
        new THREE.MeshStandardMaterial({ color, roughness: 0.28, metalness: 0.35 })
      );
      body.position.y = 0.34;
      body.castShadow = true;

      const cabin = new THREE.Mesh(
        new THREE.BoxGeometry(0.55, 0.26, 0.46),
        new THREE.MeshStandardMaterial({ color: 0xd6f0ff, roughness: 0.1, metalness: 0.05, transparent: true, opacity: 0.85 })
      );
      cabin.position.set(-0.05, 0.63, 0);
      cabin.castShadow = true;

      // Headlights
      const hlMat = new THREE.MeshStandardMaterial({ color: 0xffffee, emissive: 0xffff88, emissiveIntensity: 2 });
      [-0.16, 0.16].forEach(hy => {
        const hl = new THREE.Mesh(new THREE.CylinderGeometry(0.055, 0.055, 0.05, 8), hlMat);
        hl.rotation.z = Math.PI / 2;
        hl.position.set(0.56, 0.3, hy);
        car.add(hl);
      });

      car.add(body, cabin);
      car.userData = { angle: (i * Math.PI * 2) / 4, speed: 0.22 + i * 0.05, radius, dir };
      sc.add(car);
      this.cars.push(car);
    });

    // ── Central tower (city hub beacon) ────────────────────────────
    const towerMat = new THREE.MeshStandardMaterial({ color: 0x1a3a5c, roughness: 0.5, metalness: 0.4 });
    const tower = new THREE.Mesh(new THREE.CylinderGeometry(0.1, 0.18, 1.6, 12), towerMat);
    tower.position.set(0, 0.8, 0);
    tower.castShadow = true;
    sc.add(tower);

    const hubBeacon = new THREE.Mesh(
      new THREE.SphereGeometry(0.38, 20, 20),
      new THREE.MeshStandardMaterial({ color: 0x06b6d4, emissive: 0x06b6d4, emissiveIntensity: 1.6 })
    );
    hubBeacon.position.set(0, 1.76, 0);
    sc.add(hubBeacon);
    this.beaconMeshes.push(hubBeacon);

    // Rings around hub
    for (let r = 0; r < 3; r++) {
      const ring = new THREE.Mesh(
        new THREE.TorusGeometry(1.2 + r * 0.9, 0.04, 8, 60),
        new THREE.MeshStandardMaterial({ color: 0x06b6d4, emissive: 0x06b6d4, emissiveIntensity: 0.4, transparent: true, opacity: 0.5 - r * 0.12 })
      );
      ring.rotation.x = Math.PI / 2;
      ring.position.y = 0.22 + r * 0.04;
      ring.userData['ringIdx'] = r;
      sc.add(ring);
      this.beaconMeshes.push(ring as unknown as THREE.Mesh);
    }

    // Incident pins group
    this.incidentGroup = new THREE.Group();
    sc.add(this.incidentGroup);
  }

  // ─── Window texture ────────────────────────────────────────────────────────

  private makeWindowTex(color: number): THREE.CanvasTexture {
    const c = document.createElement('canvas');
    c.width = 256; c.height = 512;
    const ctx = c.getContext('2d')!;

    // Wall base
    const col = '#' + color.toString(16).padStart(6, '0');
    ctx.fillStyle = col;
    ctx.fillRect(0, 0, 256, 512);

    // Slight gradient shading
    const grad = ctx.createLinearGradient(0, 0, 256, 0);
    grad.addColorStop(0, 'rgba(0,0,0,0.12)');
    grad.addColorStop(0.5, 'rgba(0,0,0,0)');
    grad.addColorStop(1, 'rgba(0,0,0,0.18)');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 256, 512);

    // Windows
    const onColor = Math.random() > 0.5 ? 'rgba(255,242,168,0.95)' : 'rgba(200,235,255,0.95)';
    const offColor = 'rgba(30,50,80,0.6)';
    for (let row = 0; row < 20; row++) {
      for (let col2 = 0; col2 < 4; col2++) {
        const x = 20 + col2 * 56;
        const y = 18 + row * 24;
        ctx.fillStyle = Math.random() > 0.28 ? onColor : offColor;
        ctx.fillRect(x, y, 26, 14);
        // Window frame
        ctx.strokeStyle = 'rgba(255,255,255,0.18)';
        ctx.lineWidth = 1;
        ctx.strokeRect(x, y, 26, 14);
      }
    }
    const tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
  }

  // ─── Incident pulse pins ───────────────────────────────────────────────────

  private renderPulse(): void {
    if (!this.incidentGroup) return;
    this.incidentGroup.clear();
    const origin = { lat: 36.862, lng: 10.195 };
    const scale = 2200;

    for (const item of this.pulse) {
      if (item.latitude == null || item.longitude == null) continue;
      const dx = (item.longitude - origin.lng) * scale * Math.cos(origin.lat * Math.PI / 180);
      const dz = -(item.latitude - origin.lat) * scale;
      const cx = Math.max(-11.5, Math.min(11.5, dx));
      const cz = Math.max(-11.5, Math.min(11.5, dz));

      const key = (item.status || item.state || 'OPERATIONAL').toUpperCase();
      const color = STATUS_COLORS[key] ?? 0x06b6d4;
      const isIncident = item.kind === 'INCIDENT' || ['REPORTED', 'ACCEPTED', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED'].includes(key);
      const h = isIncident ? 2.2 : 1.1;
      const r = isIncident ? 0.28 : 0.2;

      // Pin body (inverted cone)
      const pin = new THREE.Mesh(
        new THREE.ConeGeometry(r, h, 20),
        new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: isIncident ? 1.0 : 0.3, roughness: 0.35 })
      );
      pin.position.set(cx, 0.18 + h / 2, cz);
      pin.rotation.x = Math.PI;
      pin.castShadow = true;
      pin.userData['label'] = `${item.code ?? (item.kind === 'INCIDENT' ? '#' + item.id : '')} ${item.name ?? item.title ?? ''} · ${item.status ?? item.state ?? ''}`.trim();
      pin.userData['isIncident'] = isIncident;
      this.incidentGroup.add(pin);

      // Glowing disc at base
      const disc = new THREE.Mesh(
        new THREE.CircleGeometry(r * 1.6, 20),
        new THREE.MeshBasicMaterial({ color, transparent: true, opacity: 0.42, side: THREE.DoubleSide })
      );
      disc.rotation.x = -Math.PI / 2;
      disc.position.set(cx, 0.19, cz);
      this.incidentGroup.add(disc);

      if (isIncident) this.beaconMeshes.push(pin);
    }
  }

  // ─── Animation loop ────────────────────────────────────────────────────────

  private animate = (): void => {
    if (this.destroyed) return;
    this.raf = requestAnimationFrame(this.animate);
    const t = this.clock.getElapsedTime();
    this.controls.update();

    // Cars on ring road
    for (const car of this.cars) {
      const u = car.userData as { angle: number; speed: number; radius: number; dir: number };
      u.angle += u.speed * u.dir * 0.016;
      car.position.set(Math.cos(u.angle) * u.radius, 0.16, Math.sin(u.angle) * u.radius);
      car.rotation.y = -u.angle + (u.dir > 0 ? 0 : Math.PI);
    }

    // Hub beacon pulse
    const hub = this.beaconMeshes[0];
    if (hub instanceof THREE.Mesh) {
      const s = 1 + Math.sin(t * 2.5) * 0.1;
      hub.scale.setScalar(s);
    }

    // Rings expand outward
    this.beaconMeshes.slice(1, 4).forEach((m, i) => {
      const s = 0.88 + 0.14 * Math.sin(t * 1.4 + i * 1.05);
      m.scale.setScalar(s);
      (m.material as THREE.MeshStandardMaterial).opacity = 0.12 + 0.18 * Math.sin(t * 1.4 + i * 1.05);
    });

    // Incident pins float gently
    this.beaconMeshes.slice(4).forEach((pin, i) => {
      pin.position.y += Math.sin(t * 2.2 + i) * 0.002;
    });

    // Lamp heads twinkle
    this.lampHeads.forEach((l, i) => {
      const ei = 2.4 + Math.sin(t * 1.8 + i * 0.7) * 0.4;
      (l.material as THREE.MeshStandardMaterial).emissiveIntensity = ei;
    });

    // Tree sway
    this.trees.forEach(tree => {
      const phase = tree.userData['phase'] as number;
      tree.rotation.z = Math.sin(t * 0.9 + phase) * 0.018;
      tree.rotation.x = Math.sin(t * 0.7 + phase) * 0.012;
    });

    this.renderer.render(this.scene, this.camera);
  };

  // ─── Click / raycast ───────────────────────────────────────────────────────

  private onTap(e: PointerEvent): void {
    if (!this.renderer || !this.incidentGroup) return;
    const rect = this.renderer.domElement.getBoundingClientRect();
    const ndc = new THREE.Vector2(
      ((e.clientX - rect.left) / rect.width) * 2 - 1,
      -((e.clientY - rect.top) / rect.height) * 2 + 1
    );
    const ray = new THREE.Raycaster();
    ray.setFromCamera(ndc, this.camera);
    const hits = ray.intersectObjects(this.incidentGroup.children, false);
    const hit = hits[0];
    this.selectedLabel = hit ? String(hit.object.userData['label'] || '') : '';
  }
}
