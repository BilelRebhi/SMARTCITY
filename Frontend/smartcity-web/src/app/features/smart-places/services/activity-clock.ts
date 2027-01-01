import { toSignal } from '@angular/core/rxjs-interop';
import { interval, map } from 'rxjs';
// Re-evaluate time-sensitive actions on open pages. Submissions also check the current instant.
export function activityClock() {
  return toSignal(interval(1000).pipe(map(() => Date.now())), { initialValue: Date.now() });
}
