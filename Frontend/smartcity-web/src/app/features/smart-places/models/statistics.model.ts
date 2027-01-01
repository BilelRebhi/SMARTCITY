import { FacilityStatus, FacilityType, label } from './facility.model';
import { ReservationStatus } from './reservation.model';
import { ActivityStatus } from './activity.model';
import { RegistrationStatus } from './registration.model';

export interface StatisticsFilters {
  from: string;
  to: string;
  facilityId: number | null;
}
export const allStatistics: StatisticsFilters = { from: '', to: '', facilityId: null };
export interface FacilityOption { id: number; name: string }
export interface FacilityStatistics extends FacilityOption {
  reservations: number;
  acceptedReservations: number;
  utilizedPlaces: number;
  offeredPlaces: number;
  utilizationRate: number | null;
  reviews: number;
  averageRating: number | null;
}
export interface StatisticsOverview {
  from: string | null;
  to: string | null;
  facilityId: number | null;
  asOf: string;
  facilityOptions: FacilityOption[];
  totalFacilities: number;
  facilityStatuses: Record<FacilityStatus, number>;
  facilityTypes: Record<FacilityType, number>;
  facilities: FacilityStatistics[];
  popularFacilities: FacilityStatistics[];
  topRatedFacilities: FacilityStatistics[];
  totalReservations: number;
  reservationStatuses: Record<ReservationStatus, number>;
  reservationsByMonth: Record<string, number>;
  requestedParticipants: number;
  bookedParticipants: number;
  offeredPlaces: number;
  utilizedPlaces: number;
  utilizationRate: number | null;
  approvalRate: number | null;
  cancellationRate: number | null;
  totalActivities: number;
  activityStatuses: Record<ActivityStatus, number>;
  upcomingActivities: number;
  totalRegistrations: number;
  registrationStatuses: Record<RegistrationStatus, number>;
  attendanceRate: number | null;
  participationByMonth: Record<string, number>;
  popularActivities: { id: number; title: string; participants: number }[];
  totalReviews: number;
  averageRating: number | null;
  ratings: Record<string, number>;
}

export interface Bar { name: string; value: number; note?: string }
export function groups(values: Record<string, number>): Bar[] {
  return Object.entries(values).map(([key, value]) => ({ name: label(key), value }));
}
export function charts(data: StatisticsOverview) {
  return {
    popular: data.popularFacilities.map(f => ({ name: f.name, value: f.acceptedReservations })),
    top: data.topRatedFacilities.map(f => ({ name: f.name, value: f.averageRating!, note: f.reviews + (f.reviews === 1 ? ' review' : ' reviews') })),
    stars: Object.entries(data.ratings).reverse().map(([key, value]) =>
      ({ name: key + (key === '1' ? ' star' : ' stars'), value })),
    activities: data.popularActivities.map(a => ({ name: a.title, value: a.participants })),
    attendance: groups({ attended: data.registrationStatuses.ATTENDED, absent: data.registrationStatuses.ABSENT }),
    bookings: groups(data.reservationsByMonth),
    participation: groups(data.participationByMonth),
    reservations: groups(data.reservationStatuses),
    types: groups(data.facilityTypes),
    facilities: groups(data.facilityStatuses),
    lifecycle: groups(data.activityStatuses),
    registrations: groups(data.registrationStatuses),
  };
}
