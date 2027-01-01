import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import QRCode from 'qrcode';

import { DEMO_CITIZEN_NAME, INCIDENT_CATEGORIES, Incident, GuidedQuestion } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { CitizenApiService } from '../../../services/citizen-api.service';
import { OfflineDraftService } from '../../../services/offline-draft.service';
import { MiniMap } from '../../../components/mini-map/mini-map';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/**
 * Citizen page (sidebar > Report Incident) — 3 short steps:
 * 1 Photo (URL + upload merged, previews) -> 2 Location (Leaflet pin, "Use my location",
 * auto address, duplicate warning) -> 3 Details (category tiles, voice draft).
 * No default coordinates: a report can only be sent with a real pin.
 */
@Component({
  selector: 'app-citizen-report',
  imports: [FormsModule, MiniMap, UiIcon],
  templateUrl: './citizen-report.html',
  styleUrls: ['./citizen-report.css', '../../../shared/urban-shared.css']
})
export class CitizenReport implements OnDestroy {
  private readonly service = inject(CitizenApiService);
  private readonly router = inject(Router);
  private readonly offline = inject(OfflineDraftService);

  readonly categories = INCIDENT_CATEGORIES;
  readonly submitting = signal(false);
  readonly error = signal<string | null>(null);
  readonly step = signal<1 | 2 | 3>(1);

  title = '';
  description = '';
  category: string = INCIDENT_CATEGORIES[0];
  address = '';
  draftLat: number | null = null;
  draftLng: number | null = null;

  danger = false;

  // QR phone-upload session
  readonly phoneOpen = signal(false);
  readonly qrDataUrl = signal<string | null>(null);
  readonly phoneMsg = signal<string | null>(null);
  phoneHost = typeof window !== 'undefined' ? window.location.hostname : 'localhost';
  readonly phoneHosts = signal<string[]>([]);
  private phoneToken: string | null = null;
  private phoneTimer: ReturnType<typeof setInterval> | null = null;

  ngOnDestroy(): void {
    this.stopPhonePolling();
  }

  phoneUrl(): string | null {
    if (!this.phoneToken) return null;
    const base = this.phoneHost.trim() || 'localhost';
    return `http://${base}:8082/api/media/phone/${this.phoneToken}`;
  }

  openPhoneUpload(): void {
    this.phoneMsg.set(null);
    this.service.createPhoneSession().subscribe({
      next: session => {
        this.phoneToken = session.token;
        this.phoneOpen.set(true);
        // The QR must contain the PC's LAN IP — "localhost" on the phone means the phone itself.
        if (session.suggestedHosts?.length) {
          this.phoneHosts.set(session.suggestedHosts);
          if (!this.phoneHost || this.phoneHost === 'localhost' || this.phoneHost === '127.0.0.1') {
            this.phoneHost = session.suggestedHost || session.suggestedHosts[0];
          }
        }
        this.refreshQr();
        this.startPhonePolling();
      },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  refreshQr(): void {
    const url = this.phoneUrl();
    if (!url) return;
    QRCode.toDataURL(url, { width: 230, margin: 2 }).then(d => this.qrDataUrl.set(d)).catch(() => this.qrDataUrl.set(null));
  }

  closePhone(): void {
    this.stopPhonePolling();
    this.phoneOpen.set(false);
    this.phoneToken = null;
    this.qrDataUrl.set(null);
  }

  private startPhonePolling(): void {
    this.stopPhonePolling();
    this.phoneTimer = setInterval(() => {
      if (!this.phoneToken) return;
      this.service.phoneSessionStatus(this.phoneToken).subscribe({
        next: st => {
          if (st.status === 'DONE' && st.url) {
            this.photoUrls.update(list => [...list, st.url]);
            this.phoneMsg.set('Photo received from your phone ✓');
            this.stopPhonePolling();
          } else if (st.status === 'EXPIRED') {
            this.phoneMsg.set('Link expired — close and scan a new QR code.');
            this.stopPhonePolling();
          }
        },
        error: () => { /* keep polling briefly */ }
      });
    }, 3000);
  }

  private stopPhonePolling(): void {
    if (this.phoneTimer) {
      clearInterval(this.phoneTimer);
      this.phoneTimer = null;
    }
  }

  photoUrlInput = '';
  readonly photoUrls = signal<string[]>([]);
  readonly selectedFiles = signal<File[]>([]);
  readonly filePreviews = signal<string[]>([]);

  readonly nearby = signal<Incident[]>([]);
  readonly nearbyDismissed = signal(false);

  // AI Guided Reporting (step 3 assistant)
  readonly guidedQuestions = signal<GuidedQuestion[]>([]);
  readonly guidedAnswers: Record<string, string> = {};
  readonly dragOver = signal(false);
  readonly online = signal(typeof navigator !== 'undefined' ? navigator.onLine : true);
  readonly offlineMsg = signal<string | null>(null);

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.dragOver.set(true);
  }

  onDragLeave(): void {
    this.dragOver.set(false);
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragOver.set(false);
    const files = event.dataTransfer?.files ? [...event.dataTransfer.files].filter(f => f.type.startsWith('image/')) : [];
    if (files.length) {
      const merged = [...this.selectedFiles(), ...files];
      this.selectedFiles.set(merged);
      this.filePreviews.set([...this.filePreviews(), ...files.map(f => URL.createObjectURL(f))]);
    }
  }

  onCategoryPickedGuided(category: string): void {
    this.category = category;
    this.checkNearby();
    this.guidedQuestions.set([]);
    this.service.getGuidedQuestions(category).subscribe({
      next: qs => this.guidedQuestions.set(qs as GuidedQuestion[]),
      error: () => this.guidedQuestions.set([])
    });
  }

  applyGuidedSummary(): void {
    const parts = Object.entries(this.guidedAnswers)
      .filter(([, v]) => v && String(v).trim())
      .map(([k, v]) => `${k}: ${v}`);
    if (!parts.length) return;
    const base = this.description.trim();
    this.description = (base ? base.replace(/\.?\s*$/, '. ') : '') + `Details: ${parts.join('; ')}.`;
  }

  saveOffline(): void {
    this.offline.add({
      title: this.title.trim() || 'Untitled report',
      description: this.description.trim(),
      category: this.category,
      latitude: this.draftLat,
      longitude: this.draftLng,
      address: this.address.trim(),
      danger: this.danger,
      structuredDetails: this.structuredDetailsJson(),
      photoUrls: this.photoUrls(),
      photoPreviews: this.filePreviews()
    });
    this.offlineMsg.set('Report saved locally on this device — it will sync when you are back online.');
    this.router.navigate(['/urban-incident/citizen/my-reports']);
  }

  private structuredDetailsJson(): string | null {
    const entries = Object.entries(this.guidedAnswers).filter(([, v]) => v && String(v).trim());
    if (!entries.length) return null;
    return JSON.stringify(Object.fromEntries(entries));
  }

  // ---- voice draft ----
  readonly voiceSupported = typeof window !== 'undefined'
    && !!((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);
  voiceLang = 'en-US';
  readonly listening = signal(false);
  transcript = '';
  readonly aiNote = signal<string | null>(null);

  readonly categoryMeta: Record<string, { label: string; color: string; monogram: string }> = {
    ROAD_DAMAGE: { label: 'Road damage', color: '#ff7a45', monogram: 'RD' },
    STREET_LIGHT: { label: 'Street light', color: '#e8a100', monogram: 'SL' },
    WATER_LEAK: { label: 'Water leak', color: '#00a8e8', monogram: 'WL' },
    WASTE_MANAGEMENT: { label: 'Waste', color: '#1fbf8f', monogram: 'WM' },
    PUBLIC_SAFETY: { label: 'Public safety', color: '#ff5d73', monogram: 'PS' },
    VANDALISM: { label: 'Vandalism', color: '#b02a3f', monogram: 'VA' },
    NOISE_POLLUTION: { label: 'Noise', color: '#7c5cff', monogram: 'NP' },
    TRAFFIC: { label: 'Traffic', color: '#0a7dcc', monogram: 'TF' },
    PARK_MAINTENANCE: { label: 'Park', color: '#2e9e5b', monogram: 'PK' },
    OTHER: { label: 'Other', color: '#7d94a8', monogram: 'OT' }
  };

  // ---- step navigation ----
  next(): void {
    this.error.set(null);
    if (this.step() === 2 && (this.draftLat === null || this.draftLng === null)) {
      this.error.set('Pin the location first: click the map or use “Use my location”.');
      return;
    }
    this.step.update(s => (s < 3 ? (s + 1) as 1 | 2 | 3 : s));
  }

  back(): void {
    this.error.set(null);
    this.step.update(s => (s > 1 ? (s - 1) as 1 | 2 | 3 : s));
  }

  goTo(step: number): void {
    const target = step as 1 | 2 | 3;
    if (target < this.step()) this.step.set(target);
  }

  // ---- step 1: photos (URL + upload in one area) ----
  addPhotoUrl(): void {
    const url = this.photoUrlInput.trim();
    if (!url) return;
    this.photoUrls.update(list => [...list, url]);
    this.photoUrlInput = '';
  }

  removePhotoUrl(index: number): void {
    this.photoUrls.update(list => list.filter((_, i) => i !== index));
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? [...input.files] : [];
    this.selectedFiles.set(files);
    const previews: string[] = [];
    files.forEach(file => {
      const reader = new FileReader();
      reader.onload = () => {
        previews.push(String(reader.result));
        this.filePreviews.set([...previews]);
      };
      reader.readAsDataURL(file);
    });
    if (!files.length) this.filePreviews.set([]);
  }

  // ---- step 2: location + duplicates ----
  onPinPicked(pin: { lat: number; lng: number }): void {
    this.draftLat = pin.lat;
    this.draftLng = pin.lng;
    this.nearbyDismissed.set(false);
    this.checkNearby();
  }

  onAddressResolved(address: string): void {
    if (address) this.address = address;
  }

  onCategoryPicked(category: string): void {
    this.category = category;
    this.checkNearby();
  }

  private checkNearby(): void {
    if (this.draftLat === null || this.draftLng === null) return;
    this.service.getNearby(this.draftLat, this.draftLng, this.category, 100).subscribe({
      next: list => this.nearby.set(list),
      error: () => this.nearby.set([])
    });
  }

  supportNearby(incident: Incident): void {
    this.service.supportIncident(incident.id).subscribe({
      next: () => this.router.navigate(['/urban-incident/citizen/track', incident.id]),
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  distanceLabel(incident: Incident): string {
    const d = incident.distanceMeters;
    if (d === null || d === undefined) return '';
    return d < 1000 ? `${Math.round(d)} m` : `${(d / 1000).toFixed(1)} km`;
  }

  // ---- step 3: voice draft (EN / FR / Arabic) ----
  startVoice(): void {
    const Rec = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!Rec) return;
    const rec = new Rec();
    rec.lang = this.voiceLang;
    rec.interimResults = false;
    rec.maxAlternatives = 1;
    this.listening.set(true);
    rec.onresult = (e: any) => {
      const text = [...e.results].map((r: any) => r[0].transcript).join(' ').trim();
      this.transcript = text;
      this.listening.set(false);
      if (text) this.applyAiDraft(text);
    };
    rec.onerror = () => this.listening.set(false);
    rec.onend = () => this.listening.set(false);
    rec.start();
  }

  /** Heuristic "AI draft": title from the first clause, category from keywords (EN/FR/Arabic). */
  applyAiDraft(text: string): void {
    const spoken = (text || this.transcript).trim();
    if (!spoken) return;
    this.description = spoken;
    const firstClause = spoken.split(/[.!?\n]/)[0].trim();
    this.title = (firstClause.charAt(0).toUpperCase() + firstClause.slice(1)).slice(0, 80);

    const lower = spoken.toLowerCase();
    const keywordMap: Record<string, string[]> = {
      STREET_LIGHT: ['light', 'lamp', 'dark', 'éclairage', 'lampe', 'ampoule', 'ضاو', 'إنارة', 'ضوء'],
      ROAD_DAMAGE: ['pothole', 'road', 'asphalt', 'crater', 'nid de poule', 'chaussée', 'trou', 'حفرة', 'طريق'],
      WATER_LEAK: ['water', 'leak', 'flood', 'pipe', 'eau', 'fuite', 'inondation', 'ماء', 'تسرب'],
      WASTE_MANAGEMENT: ['garbage', 'waste', 'bin', 'trash', 'poubelle', 'déchet', 'ordure', 'زبل', 'نفايات'],
      PARK_MAINTENANCE: ['park', 'bench', 'tree', 'parc', 'banc', 'arbre', 'منتزه'],
      TRAFFIC: ['traffic', 'jam', 'signal', 'feu', 'circulation', 'bouchon', 'ازدحام'],
      PUBLIC_SAFETY: ['danger', 'accident', 'dangereux', 'خطر'],
      NOISE_POLLUTION: ['noise', 'loud', 'bruit', 'ضجيج']
    };
    for (const [cat, words] of Object.entries(keywordMap)) {
      if (words.some(w => lower.includes(w))) {
        this.category = cat;
        break;
      }
    }
    this.aiNote.set('AI draft created from your voice — please check the title, category and description before sending.');
  }

  // ---- submit ----
  submit(): void {
    if (!this.title.trim() || !this.description.trim()) {
      this.error.set('Please give a title and a description for your report.');
      return;
    }
    if (this.draftLat === null || this.draftLng === null) {
      this.error.set('Please pin the location by clicking the map or “Use my location”.');
      this.step.set(2);
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.service.reportIncident({
      title: this.title.trim(),
      description: this.description.trim(),
      category: this.category,
      latitude: this.draftLat,
      longitude: this.draftLng,
      address: this.address.trim(),
      citizenId: this.service.citizenId,
      citizenName: DEMO_CITIZEN_NAME,
      photoUrls: this.photoUrls(),
      danger: this.danger,
      structuredDetails: this.structuredDetailsJson() ?? undefined
    }).pipe(
      switchMap(incident => {
        const files = this.selectedFiles();
        if (!files.length) return of(incident);
        return this.service.uploadPhotos(incident.id, files);
      })
    ).subscribe({
      next: incident => this.router.navigate(['/urban-incident/citizen/track', incident.id]),
      error: err => {
        this.error.set(UrbanIncidentService.errorMessage(err));
        this.submitting.set(false);
      }
    });
  }
}
