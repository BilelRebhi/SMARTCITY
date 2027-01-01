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
  urbanEventId: number | null;
  structuredDetails: string | null;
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
  structuredDetails?: string;
}

export interface UrbanEvent {
  id: number;
  title: string;
  eventType: string;
  description: string;
  hypothesis: string;
  suggestedAction: string;
  zone: string;
  startDate: string;
  endDate: string;
  status: string;
  latitude: number | null;
  longitude: number | null;
  incidentCount: number;
  incidents: Incident[] | null;
}

export interface SafetyMeasure {
  id: number;
  incidentId: number;
  measureType: string;
  description: string;
  status: string;
  responsible: string | null;
  deadline: string | null;
  completedAt: string | null;
  createdAt: string;
}

export interface SafetyMeasureRequest {
  measureType: string;
  description?: string;
  responsible?: string;
  deadline?: string;
}

export interface SimilarCase {
  incidentId: number;
  title: string;
  category: string;
  status: string;
  similarityPercent: number;
  distanceMeters: number;
  resolutionDays: number;
  resolutionMethod: string;
  lessonsLearned: string;
  recurringFailure: boolean;
}

export interface GuidedQuestion {
  key: string;
  label: string;
  type: 'CHOICE' | 'TEXT' | 'BOOLEAN';
  options: string[] | null;
  required: boolean;
}

export interface IncidentEvidence {
  id: number;
  incidentId: number;
  fileUrl: string;
  fileHash: string | null;
  perceptualHash: string | null;
  verificationStatus: string;
  notes: string | null;
  latitude: number | null;
  longitude: number | null;
  uploadedAt: string;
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
  confidenceLabel?: string;
  summary?: string;
  textEvidence?: string[];
  imageEvidence?: string[];
  notes?: string[];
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

export interface CityAsset {
  id: number;
  code: string;
  name: string;
  type: string;
  district: string | null;
  address: string | null;
  latitude: number;
  longitude: number;
  lengthMeters: number | null;
  status: string;
}

export interface SimulationScenario {
  id: number;
  name: string;
  actionType: string;
  assetId: number | null;
  incidentId: number | null;
  durationDays: number | null;
  startDate: string | null;
  endDate: string | null;
  status: string;
  createdAt: string;
}

export interface SimulationResult {
  id: number;
  scenarioId: number;
  alternativeRouteCount: number;
  nearbyFacilityCount: number;
  affectedWorkOrders: number;
  nearbyIncidents: number;
  alternativeAssetCodes: string[];
  suggestions: string[];
  summary: string;
  createdAt: string;
}

export interface SimulationCompare {
  scenario: SimulationScenario;
  result: SimulationResult | null;
  before: Array<Record<string, any>>;
  after: Array<Record<string, any>>;
}

export interface PredictionResponse {
  predictionId: number;
  assetId: number;
  assetCode: string;
  assetName: string;
  assetType: string;
  district: string | null;
  latitude: number;
  longitude: number;
  riskPercent: number;
  riskLevel: string;
  factors: string[];
  pastFailures: number;
  recommendedInspection: boolean;
}

export interface PredictionAlert {
  id: number;
  predictionId: number;
  assetId: number;
  riskPercent: number;
  status: string;
  decisionNotes: string | null;
  createdAt: string;
}

export interface MaintenanceCompany {
  id: number;
  code: string;
  name: string;
  email: string | null;
  phone: string | null;
  specialty: string;
  certified: boolean;
  rating: number;
  teamSize: number;
  status: string;
}

export interface ServiceRequest {
  id: number;
  title: string;
  incidentId: number | null;
  specialty: string;
  priority: string;
  location: string | null;
  expectedIntervention: string | null;
  maxBudget: number | null;
  submissionDeadline: string | null;
  status: string;
  createdAt: string;
}

export interface CompanyProposal {
  id: number;
  serviceRequestId: number;
  companyId: number;
  estimatedPrice: number | null;
  estimatedDays: number | null;
  teamSize: number | null;
  method: string | null;
  certified: boolean;
  documents: string | null;
  status: string;
  evaluationScore: number | null;
  createdAt: string;
}
