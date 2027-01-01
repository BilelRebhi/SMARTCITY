/** Types matching the DTOs of MS3 Smart Mobility service (Backend/smart-mobility-service). */

export type RoadStatus = 'OPEN' | 'CLOSED' | 'UNDER_MAINTENANCE' | 'RESTRICTED';

export const ROAD_STATUSES: RoadStatus[] = ['OPEN', 'CLOSED', 'UNDER_MAINTENANCE', 'RESTRICTED'];

export interface RoadSegment {
  id: number;
  name: string;
  status: RoadStatus;
}

export interface RoadSegmentRequest {
  name: string;
  status: RoadStatus;
}

export interface TrafficCondition {
  id: number;
  congestionLevel: string;
  updatedAt: string;
  roadSegmentId: number;
  roadSegmentName: string;
}

export interface TrafficConditionRequest {
  congestionLevel: string;
  roadSegmentId: number;
}

export interface AccessiblePlace {
  id: number;
  name: string;
  accessibilityType: string;
}

export interface AccessiblePlaceRequest {
  name: string;
  accessibilityType: string;
}

export interface AccessibilityFeedback {
  id: number;
  comment: string;
  rating: number;
  accessiblePlaceId: number;
  accessiblePlaceName: string;
}

export interface AccessibilityFeedbackRequest {
  comment: string;
  rating: number;
  accessiblePlaceId: number;
}

export interface MobilityRoute {
  id: number;
  origin: string;
  destination: string;
  distanceKm: number;
  roadSegments: RoadSegment[];
  destinationPlaceId: number | null;
  destinationAccessibilityType?: string | null;
  destinationPlaceName: string | null;
}

export interface MobilityRouteRequest {
  origin: string;
  destination: string;
  distanceKm: number;
  roadSegmentIds: number[];
  destinationPlaceId?: number | null;
}
