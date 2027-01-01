import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';

import { AuthService } from './auth.service';

/**
 * Web Push subscription flow:
 * 1) the user taps "Allow notifications" (permission prompt),
 * 2) the browser pushes a subscription via the service worker + VAPID key,
 * 3) the server stores it per actor and sends messages on workflow events.
 *
 * iPhone: Safari supports Web Push only for apps added to the Home Screen
 * (iOS 16.4+) over HTTPS — the layout shows a hint in that case.
 */
@Injectable({ providedIn: 'root' })
export class PushService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly supported =
    typeof window !== 'undefined' && 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;

  readonly permission = signal<NotificationPermission | 'unsupported'>(
    this.supported ? Notification.permission : 'unsupported');

  readonly isIOS =
    typeof navigator !== 'undefined' && /iphone|ipad|ipod/i.test(navigator.userAgent);

  readonly isStandalone =
    typeof window !== 'undefined' &&
    (window.matchMedia?.('(display-mode: standalone)').matches ||
      (navigator as any).standalone === true);

  async enable(): Promise<boolean> {
    if (!this.supported) return false;
    const permission = await Notification.requestPermission();
    this.permission.set(permission);
    if (permission !== 'granted') return false;

    const registration = await navigator.serviceWorker.register('/push-sw.js');
    await navigator.serviceWorker.ready;

    const { publicKey } = await this.http.get<{ publicKey: string }>('/api/push/vapid-public-key').toPromise()
      ?? { publicKey: '' };
    if (!publicKey) return false;

    const existing = await registration.pushManager.getSubscription();
    const subscription = existing ?? await registration.pushManager.subscribe({
      userVisibleOnly: true,
      applicationServerKey: this.urlBase64ToUint8Array(publicKey) as BufferSource
    });

    const session = this.auth.session();
    const recipient =
      session?.roleKey === 'technician' ? { recipientType: 'TECHNICIAN', recipientId: session.technicianId ?? 0 } :
      session?.roleKey === 'admin' || session?.roleKey === 'agent' ? { recipientType: 'ADMIN', recipientId: 0 } :
      { recipientType: 'CITIZEN', recipientId: session?.citizenId ?? 1 };

    const keys = (subscription.toJSON().keys ?? {}) as { p256dh?: string; auth?: string };
    await this.http.post('/api/push/subscriptions', {
      endpoint: subscription.endpoint,
      p256dh: keys.p256dh,
      auth: keys.auth,
      ...recipient
    }).toPromise();
    return true;
  }

  /**
   * Re-register the existing browser subscription on every app open.
   * The H2 backend is in-memory and loses rows on restart; without this,
   * a restarted backend silently has zero targets until the user re-taps
   * "Enable notifications" (which disappears once permission is granted).
   */
  async resync(): Promise<boolean> {
    if (!this.supported || Notification.permission !== 'granted') return false;
    try {
      const registration = await navigator.serviceWorker.getRegistration();
      if (!registration) return false;
      const subscription = await registration.pushManager.getSubscription();
      if (!subscription) return false;

      const session = this.auth.session();
      const recipient =
        session?.roleKey === 'technician' ? { recipientType: 'TECHNICIAN', recipientId: session.technicianId ?? 0 } :
        session?.roleKey === 'admin' || session?.roleKey === 'agent' ? { recipientType: 'ADMIN', recipientId: 0 } :
        { recipientType: 'CITIZEN', recipientId: session?.citizenId ?? 1 };

      const keys = (subscription.toJSON().keys ?? {}) as { p256dh?: string; auth?: string };
      await this.http.post('/api/push/subscriptions', {
        endpoint: subscription.endpoint,
        p256dh: keys.p256dh,
        auth: keys.auth,
        ...recipient
      }).toPromise();
      return true;
    } catch {
      return false;
    }
  }

  private urlBase64ToUint8Array(base64String: string): Uint8Array {
    const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
    const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
    const raw = window.atob(base64);
    const output = new Uint8Array(raw.length);
    for (let i = 0; i < raw.length; i++) output[i] = raw.charCodeAt(i);
    return output;
  }
}
