import { DestroyRef, inject, signal } from '@angular/core';
import { Observable, Subscription } from 'rxjs';

export class ListState<T> {
  private subscription?: Subscription;
  readonly value = signal<T[]>([]);
  readonly error = signal(false);
  readonly isLoading = signal(false);
  constructor(
    private readonly fetchList: () => Observable<T[]>,
    autoLoad = true,
  ) {
    inject(DestroyRef).onDestroy(() => this.subscription?.unsubscribe());
    if (autoLoad) this.reload();
  }
  reload() {
    this.subscription?.unsubscribe();
    this.isLoading.set(true);
    this.error.set(false);
    this.subscription = this.fetchList().subscribe({
      next: (items) => {
        this.value.set(items);
        this.isLoading.set(false);
      },
      error: () => {
        this.error.set(true);
        this.isLoading.set(false);
      },
    });
  }
}
