import { CommunityActivityResponse } from './activity.model';
export const registrationStatuses = [
  'PENDING',
  'CONFIRMED',
  'ATTENDED',
  'ABSENT',
  'CANCELLED',
] as const;
export type RegistrationStatus = (typeof registrationStatuses)[number];

export interface ActivityRegistrationResponse {
  id: number;
  citizenId: string;
  activityId: number;
  activityTitle: string;
  facilityId: number;
  facilityName: string;
  activityStartTime: string;
  activityEndTime: string;
  registrationDate: string;
  status: RegistrationStatus;
  cancelledAt: string | null;
}

export function canWithdraw(row: ActivityRegistrationResponse, now: number) {
  return (row.status === 'CONFIRMED' || row.status === 'PENDING') &&
    Date.parse(row.activityStartTime) > now;
}

export type RegistrationRow = Omit<ActivityRegistrationResponse, 'citizenId'>;
export interface RegistrationFilter {
  query: string;
  status: RegistrationStatus | '';
}
export const emptyRegistrationFilter: RegistrationFilter = { query: '', status: '' };

export const registrationLabels = {
  cancel: 'Cancel registration',
  attended: 'Mark attended',
  absent: 'Mark absent',
} as const;
export type RegistrationAction = keyof typeof registrationLabels;
export interface RegistrationSelection {
  row: RegistrationRow;
  action: RegistrationAction;
}

export function registrationActions(
  row: RegistrationRow,
  activity: CommunityActivityResponse,
  now: number,
): RegistrationAction[] {
  if (row.activityId !== activity.id || activity.status === 'CANCELLED') return [];
  if (
    (row.status === 'CONFIRMED' || row.status === 'PENDING') &&
    Date.parse(activity.startTime) > now
  )
    return ['cancel'];
  if (row.status !== 'CONFIRMED') return [];
  if (activity.status === 'COMPLETED') return ['attended', 'absent'];
  if (activity.status === 'ONGOING') return ['attended'];
  return [];
}
