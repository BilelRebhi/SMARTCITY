export const reservationStatuses = [
  'PENDING',
  'APPROVED',
  'REJECTED',
  'CANCELLED',
  'COMPLETED',
] as const;
export type ReservationStatus = (typeof reservationStatuses)[number];
export interface FacilityReservationRequest {
  slotId: number;
  numberOfParticipants: number;
}
export interface FacilityReservationResponse {
  id: number;
  citizenId: string;
  slotId: number;
  facilityId: number;
  facilityName: string;
  startTime: string;
  endTime: string;
  reservationDate: string;
  status: ReservationStatus;
  numberOfParticipants: number;
  cancellationReason: string | null;
  rejectionReason: string | null;
  cancelledAt: string | null;
  createdAt: string;
}
export interface ReasonRequest {
  reason: string;
}
export type ReservationAction = 'approve' | 'reject' | 'cancel' | 'complete';
export interface ReservationSelection {
  reservation: FacilityReservationResponse;
  action: ReservationAction;
}
export const actionLabels = {
  approve: 'Approve',
  reject: 'Reject',
  cancel: 'Cancel',
  complete: 'Complete',
} as const;
export const successLabels = {
  approve: 'approved',
  reject: 'rejected',
  cancel: 'cancelled',
  complete: 'completed',
} as const;
export interface ReservationFiltersValue {
  query: string;
  facilityId: number | null;
  date: string;
  status: ReservationStatus | '';
}
export const initialFilters: ReservationFiltersValue = {
  query: '',
  facilityId: null,
  date: '',
  status: '',
};
export function requiresReason(action: ReservationAction) {
  return action === 'cancel' || action === 'reject';
}
export function eligibleActions(
  r: FacilityReservationResponse,
  active: boolean,
  now: number,
): ReservationAction[] {
  const future = Date.parse(r.startTime) > now;
  const actions: ReservationAction[] = [];
  if (r.status === 'PENDING') {
    if (active && future) actions.push('approve');
    actions.push('reject');
  }
  if (future && (r.status === 'APPROVED' || r.status === 'PENDING')) actions.push('cancel');
  if (r.status === 'APPROVED' && Date.parse(r.endTime) <= now) actions.push('complete');
  return actions;
}
