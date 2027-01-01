import { HttpErrorResponse } from '@angular/common/http';
export function facilityError(error: unknown) {
  switch (error instanceof HttpErrorResponse ? error.status : -1) {
    case 0:
      return 'Cannot reach Smart Places. Check your connection and try again.';
    case 400:
      return 'The server rejected the facility details. Check your entries and try again.';
    case 401:
    case 403:
      return 'You need staff access to make this change. Check your sign-in.';
    case 404:
      return 'This facility is no longer available. Refresh the list.';
    case 409:
      return 'This change conflicts with the current facility state. Refresh and try again.';
    default:
      return 'Could not save the change. Please try again.';
  }
}
