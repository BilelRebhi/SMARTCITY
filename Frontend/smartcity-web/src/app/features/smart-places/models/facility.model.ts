export const types = [
  'LIBRARY',
  'SPORTS_FIELD',
  'SPORTS_CENTER',
  'CULTURAL_CENTER',
  'COMMUNITY_HALL',
  'PUBLIC_PARK',
  'SWIMMING_POOL',
  'YOUTH_CENTER',
  'OTHER',
] as const;
export const statuses = ['ACTIVE', 'INACTIVE', 'UNDER_MAINTENANCE', 'CLOSED'] as const;
export type FacilityType = (typeof types)[number];
export type FacilityStatus = (typeof statuses)[number];
export type FacilityAction =
  | { kind: 'create'; place: null }
  | { kind: 'edit' | 'status' | 'deactivate'; place: PublicFacilityResponse };
export interface PublicFacilityRequest {
  name: string;
  type: FacilityType;
  address: string;
  capacity: number;
  description?: string | null;
  openingHours?: string | null;
  managerId?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  imageUrl?: string | null;
}
export interface PublicFacilityResponse extends Required<PublicFacilityRequest> {
  id: number;
  status: FacilityStatus;
  createdAt: string;
  updatedAt: string;
}
export interface Filters {
  name: string;
  type: FacilityType | '';
  status: FacilityStatus | '';
}
export const clearFilters: Filters = { name: '', type: '', status: '' };
export function label(value: string) {
  return value?.replaceAll('_', ' ').toLowerCase();
}
