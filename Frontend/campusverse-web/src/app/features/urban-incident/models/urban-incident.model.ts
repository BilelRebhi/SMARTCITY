/** Models of the Urban Incident feature (MS2), aligned with the backend DTOs (port 8082). */

export type IncidentStatus =
  | 'REPORTED' | 'UNDER_REVIEW' | 'ACCEPTED' | 'REJECTED' | 'ASSIGNED'
  | 'IN_PROGRESS' | 'RESOLVED' | 'VERIFIED' | 'REOPENED' | 'CLOSED' | 'CANCELLED';

export type WorkOrderStatus = 'PENDING' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Severity = 'MINOR' | 'MODERATE' | 'MAJOR' | 'SEVERE';

export interface Incident {
  id: number;
  title: string;
  description: string;
  category: string;
  photoUrls: string[];
  latitude: number;
  longitude: number;
  address: string;
  createdAt: string;
  updatedAt: string;
  status: IncidentStatus;
  priority: Priority | null;
  severity: Severity | null;
  citizenId: number;
  citizenName: string;
  rejectionReason: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  workOrderId: number | null;
  workOrderProgress: number | null;
  resolutionVerified: boolean | null;
  deadlineAt: string | null;
  supportCount: number;
  recurrenceCount: number;
  recurringFailure: boolean;
  distanceMeters: number | null;
  plannedDate: string | null;
  danger: boolean;
}

export type DutyStatus = 'FREE' | 'BUSY' | 'ON_SITE' | 'OFF_DUTY';

export interface IncidentRequest {
  title: string;
  description: string;
  category: string;
  latitude: number;
  longitude: number;
  address: string;
  citizenId: number;
  citizenName: string;
  photoUrls: string[];
  danger?: boolean;
}

export interface ReviewRequest {
  decision: 'ACCEPT' | 'REJECT';
  category: string;
  priority: Priority;
  severity: Severity;
  rejectionReason?: string | null;
  reviewedBy: string;
}

export interface WorkOrder {
  id: number;
  title: string;
  description: string;
  priority: Priority;
  status: WorkOrderStatus;
  plannedDate: string | null;
  startTime: string | null;
  estimatedDuration: number | null;
  technicianId: number | null;
  progressPercent: number | null;
  resultNotes: string | null;
  incidentId: number;
  incidentTitle: string;
  latitude: number;
  longitude: number;
  address: string;
  interventionId: number | null;
  linkedIncidentIds: number[];
}

export interface WorkOrderRequest {
  incidentId: number;
  title: string;
  description?: string;
  priority?: Priority;
  plannedDate?: string | null;
  startTime?: string | null;
  estimatedDuration?: number | null;
  technicianId?: number | null;
  additionalIncidentIds?: number[];
}

export interface Intervention {
  id: number;
  workOrderId: number;
  workOrderTitle: string;
  technicianId: number;
  startDateTime: string | null;
  completedAt: string | null;
  workDate: string | null;
  workDescription: string;
  result: string | null;
  progressPercent: number;
  resultPhotoUrls: string[];
}

export interface ProgressRequest {
  progressPercent: number;
  workDescription?: string;
  result?: string;
  resultPhotoUrls?: string[];
}

export interface ConfirmationRequest {
  incidentId: number;
  isResolved: boolean;
  feedback?: string;
  confirmedBy?: string;
  photoUrls?: string[];
}

export interface ResolutionConfirmation {
  id: number;
  isResolved: boolean;
  feedback: string;
  confirmedBy: string | null;
  confirmationDate: string;
  incidentId: number;
  verificationPhotoUrls: string[];
}

export interface TriageResponse {
  suggestedCategory: string;
  suggestedSeverity: string;
  confidencePercent: number;
  reasons: string[];
}

export interface Technician {
  id: number;
  name: string;
  specialty: string;
  phone: string;
  available: boolean;
  avatarColor: string;
  dutyStatus: DutyStatus;
}

export interface AppNotification {
  id: number;
  recipientId: number;
  recipientType: string;
  message: string;
  notificationType: string;
  isRead: boolean;
  createdAt: string;
  incidentId: number | null;
}

export interface DashboardStats {
  totalIncidents: number;
  reported: number;
  accepted: number;
  inProgress: number;
  resolved: number;
  rejected: number;
  openWorkOrders: number;
  techniciansAvailable: number;
}

export interface TimelineEvent {
  actor: string;
  action: string;
  detail: string;
  at: string;
}

export interface ApiError {
  timestamp?: string;
  status?: number;
  message?: string;
}

export const INCIDENT_CATEGORIES = [
  'ROAD_DAMAGE', 'STREET_LIGHT', 'WATER_LEAK', 'WASTE_MANAGEMENT', 'PUBLIC_SAFETY',
  'VANDALISM', 'NOISE_POLLUTION', 'TRAFFIC', 'PARK_MAINTENANCE', 'OTHER'
] as const;

export const PRIORITIES: Priority[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
export const SEVERITIES: Severity[] = ['MINOR', 'MODERATE', 'MAJOR', 'SEVERE'];

/** Demo citizen used by this feature until Keycloak login is wired in the gateway. */
export const DEMO_CITIZEN_ID = 1;
export const DEMO_CITIZEN_NAME = 'Youssef Citizen';
