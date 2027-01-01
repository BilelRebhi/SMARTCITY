import { PublicFacilityResponse } from './facility.model';
import { AvailabilitySlotResponse } from './slot.model';

export const activityStatuses = [
  'DRAFT',
  'PUBLISHED',
  'ONGOING',
  'COMPLETED',
  'CANCELLED',
] as const;
export type ActivityStatus = (typeof activityStatuses)[number];
export interface CommunityActivityRequest {
  facilityId: number;
  title: string;
  description?: string | null;
  organizerId: string;
  startTime: string;
  endTime: string;
  capacity: number;
  imageUrl?: string | null;
}
export interface CommunityActivityResponse extends Required<CommunityActivityRequest> {
  id: number;
  facilityName: string;
  registeredParticipants: number;
  remainingPlaces: number;
  status: ActivityStatus;
  createdAt: string;
  updatedAt: string;
}
export interface ActivityFilter {
  title: string;
  facilityId: number | null;
  date: string;
  status: ActivityStatus | '';
}
export const emptyActivityFilter: ActivityFilter = {
  title: '',
  facilityId: null,
  date: '',
  status: '',
};
export function filterActivities(rows: CommunityActivityResponse[], f: ActivityFilter) {
  const term = f.title.trim().toLowerCase();
  return rows.filter(
    (a) =>
      a.title.toLowerCase().includes(term) &&
      (!f.facilityId || a.facilityId === f.facilityId) &&
      (!f.date || a.startTime.startsWith(f.date)) &&
      (!f.status || a.status === f.status),
  );
}
export function isUpcoming(a: CommunityActivityResponse, now: number) {
  return a.status === 'PUBLISHED' && Date.parse(a.startTime) > now;
}
export function duration(a: CommunityActivityResponse) {
  const minutes = Math.round((Date.parse(a.endTime) - Date.parse(a.startTime)) / 60000);
  const hours = Math.floor(minutes / 60);
  return (
    [hours ? hours + ' hr' : '', minutes % 60 ? (minutes % 60) + ' min' : '']
      .filter(Boolean)
      .join(' ') || 'Under a minute'
  );
}
export type ActivityTarget = Exclude<ActivityStatus, 'DRAFT'>;
export const activityLabels: Record<ActivityTarget, string> = {
  PUBLISHED: 'Publish',
  ONGOING: 'Start',
  COMPLETED: 'Complete',
  CANCELLED: 'Cancel',
};
export interface ActivityChange {
  activity: CommunityActivityResponse;
  target: ActivityTarget;
}
export function allowedTargets(
  a: CommunityActivityResponse,
  facility: PublicFacilityResponse | undefined,
  now: number,
): ActivityTarget[] {
  const targets: ActivityTarget[] = [];
  const start = Date.parse(a.startTime),
    end = Date.parse(a.endTime);
  if (
    a.status === 'DRAFT' &&
    facility?.status === 'ACTIVE' &&
    a.capacity <= facility.capacity &&
    now < start
  )
    targets.push('PUBLISHED');
  if (a.status === 'PUBLISHED' && start <= now && now < end) targets.push('ONGOING');
  if ((a.status === 'PUBLISHED' || a.status === 'ONGOING') && now >= end) targets.push('COMPLETED');
  if (a.status === 'DRAFT' || a.status === 'PUBLISHED' || a.status === 'ONGOING')
    targets.push('CANCELLED');
  return targets;
}
export function validateActivity(
  body: CommunityActivityRequest,
  facility: PublicFacilityResponse | undefined,
  activities: CommunityActivityResponse[],
  slots: AvailabilitySlotResponse[],
) {
  if (!body.organizerId?.trim() || body.organizerId.length > 255)
    return 'Sign in again to identify the organizer.';
  if (!body.title.trim() || body.title.length > 255)
    return 'Enter a title of up to 255 characters.';
  if ((body.description?.length ?? 0) > 2000 || (body.imageUrl?.length ?? 0) > 2048)
    return 'Shorten the description or image URL.';
  if (!facility || facility.id !== body.facilityId || facility.status !== 'ACTIVE')
    return 'Select an active hosting facility.';
  if (!Number.isInteger(body.capacity) || body.capacity < 1 || body.capacity > facility.capacity)
    return 'Capacity must be a whole number from 1 to ' + facility.capacity + '.';
  const start = Date.parse(body.startTime),
    end = Date.parse(body.endTime);
  if (!Number.isFinite(start) || !Number.isFinite(end) || start <= Date.now())
    return 'Choose a future start time and a valid end time.';
  if (end <= start) return 'End time must be after start time.';
  const overlaps = (item: Pick<CommunityActivityRequest, 'facilityId' | 'startTime' | 'endTime'>) =>
    item.facilityId === body.facilityId &&
    Date.parse(item.startTime) < end &&
    Date.parse(item.endTime) > start;
  if (activities.some((a) => a.status !== 'CANCELLED' && overlaps(a)))
    return 'Another activity overlaps this time at the selected facility.';
  if (slots.some(overlaps))
    return 'An availability slot overlaps this time at the selected facility.';
  return '';
}
