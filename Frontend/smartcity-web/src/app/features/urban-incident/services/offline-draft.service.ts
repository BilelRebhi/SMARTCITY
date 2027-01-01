import { Injectable, signal } from '@angular/core';

export interface OfflineDraft {
  localId: string;
  title: string;
  description: string;
  category: string;
  latitude: number | null;
  longitude: number | null;
  address: string;
  danger: boolean;
  structuredDetails: string | null;
  photoUrls: string[];
  /** data-URLs of locally chosen photos (kept only in this browser) */
  photoPreviews: string[];
  createdAt: string;
  synced: boolean;
}

const KEY = 'urbanpulse-offline-drafts-v1';

/** Offline Smart Reporting: drafts + photo previews persisted in localStorage, synced later by the wizard. */
@Injectable({ providedIn: 'root' })
export class OfflineDraftService {
  readonly drafts = signal<OfflineDraft[]>(this.read());

  get count(): number {
    return this.drafts().filter(d => !d.synced).length;
  }

  add(draft: Omit<OfflineDraft, 'localId' | 'createdAt' | 'synced'>): OfflineDraft {
    const item: OfflineDraft = {
      ...draft,
      localId: 'LOCAL-' + Date.now().toString(36).toUpperCase(),
      createdAt: new Date().toISOString(),
      synced: false
    };
    this.drafts.update(list => [item, ...list]);
    this.persist();
    return item;
  }

  markSynced(localId: string): void {
    this.drafts.update(list => list.map(d => d.localId === localId ? { ...d, synced: true } : d));
    this.persist();
  }

  remove(localId: string): void {
    this.drafts.update(list => list.filter(d => d.localId !== localId));
    this.persist();
  }

  private persist(): void {
    try {
      localStorage.setItem(KEY, JSON.stringify(this.drafts()));
    } catch { /* storage full/blocked: keep in-memory only */ }
  }

  private read(): OfflineDraft[] {
    try {
      const raw = localStorage.getItem(KEY);
      return raw ? (JSON.parse(raw) as OfflineDraft[]) : [];
    } catch {
      return [];
    }
  }
}
