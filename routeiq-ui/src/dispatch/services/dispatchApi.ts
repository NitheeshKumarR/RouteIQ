import { apiFetch } from '../../services/apiClient';
import type {
  DashboardSummary,
  Cluster,
  Assignment,
  Route,
  CapacityCheckRequest,
  CapacityCheckResponse,
  RouteOptimizationResult,
} from '../types/dispatch.types';

export type ClusterGenerationResult = {
  clustersCreated: number;
  parcelsClustered: number;
  needsGeocodingCount: number;
  needsGeocodingTrackingNumbers: string[];
  clusters: Cluster[];
};

export type VehicleFit = {
  vehicleId: number;
  registrationNumber: string;
  vehicleType: string;
  brand?: string;
  model?: string;
  manufacturingYear?: number;
  fuelType?: string;
  maxLoadCapacityKg: number;
  remainingCapacityKg: number;
  utilizationPercentage: number;
  fitsCluster: boolean;
  hasExpiredDocuments: boolean;
};

export type FleetVehicle = {
  id: number;
  registrationNumber: string;
  vehicleType: string;
  brand?: string;
  model?: string;
  manufacturingYear?: number;
  colour?: string;
  fuelType?: string;
  maxLoadCapacityKg: number;
  status: string;
  hasExpiredDocuments: boolean;
  hasExpiringDocuments: boolean;
};

export type EligibleDriver = {
  driverId: number;
  username: string;
  displayName: string;
  licenseNumber: string;
  availabilityStatus: string;
  busyWithActiveAssignment: boolean;
};

export type DispatchAnalytics = {
  totalClusters: number;
  assignedClusters: number;
  pendingAssignments: number;
  activeDispatches: number;
  completedDispatches: number;
  cancelledDispatches: number;
  totalRoutesGenerated: number;
  averageRouteDistanceKm: number;
  averageVehicleUtilizationPercentage: number;
};

const EMPTY_DASHBOARD: DashboardSummary = {
  totalParcels: 0,
  activeDrivers: 0,
  availableVehicles: 0,
  completedDeliveries: 0,
  systemStatus: 'Offline',
  unreadNotificationsCount: 0,
  recentAlerts: [],
  recentActivity: [],
  deliveryAnalytics: {
    selectedRange: '7 Days',
    labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
    deliveriesCompleted: [0, 0, 0, 0, 0, 0, 0],
    onTimePercentage: [100, 100, 100, 100, 100, 100, 100],
    overallEfficiency: 100,
  },
};

export async function fetchDashboardSummary(): Promise<{ data: DashboardSummary; isLive: boolean }> {
  try {
    const data = await apiFetch<DashboardSummary>('/api/dispatch/dashboard');
    return { data, isLive: true };
  } catch {
    return { data: EMPTY_DASHBOARD, isLive: false };
  }
}

export async function fetchClusters(): Promise<{ data: Cluster[]; isLive: boolean }> {
  try {
    const data = await apiFetch<Cluster[]>('/api/clusters');
    return { data, isLive: true };
  } catch {
    return { data: [], isLive: false };
  }
}

export async function fetchAssignments(): Promise<{ data: Assignment[]; isLive: boolean }> {
  try {
    const data = await apiFetch<Assignment[]>('/api/assignments');
    return { data, isLive: true };
  } catch {
    return { data: [], isLive: false };
  }
}

export async function fetchRoutes(): Promise<{ data: Route[]; isLive: boolean }> {
  try {
    const data = await apiFetch<Route[]>('/api/routes');
    return { data, isLive: true };
  } catch {
    return { data: [], isLive: false };
  }
}

export async function generateClusters(epsKm?: number): Promise<ClusterGenerationResult> {
  const qs = epsKm ? `?epsKm=${epsKm}` : '';
  return apiFetch(`/api/clusters/generate${qs}`, { method: 'POST' });
}

export async function fetchClusterVehicles(clusterId: number): Promise<VehicleFit[]> {
  return apiFetch(`/api/clusters/${clusterId}/vehicles`);
}

export async function fetchClusterDrivers(clusterId: number): Promise<EligibleDriver[]> {
  return apiFetch(`/api/clusters/${clusterId}/drivers`);
}

export async function createManualAssignment(payload: {
  clusterId: number;
  driverId: number;
  vehicleId: number;
}): Promise<Assignment> {
  return apiFetch('/api/assignments', { method: 'POST', body: JSON.stringify(payload) });
}

export async function autoAssignClusters(): Promise<Assignment[]> {
  return apiFetch('/api/assignments/auto-assign', { method: 'POST' });
}

export async function confirmDispatch(assignmentId: number): Promise<Assignment> {
  return apiFetch(`/api/dispatch/${assignmentId}/confirm`, { method: 'POST' });
}

export async function optimizeRoute(routeId: number): Promise<RouteOptimizationResult> {
  return apiFetch(`/api/routes/${routeId}/optimize`, { method: 'POST' });
}

export async function optimizeRouteForAssignment(assignmentId: number): Promise<RouteOptimizationResult> {
  return apiFetch(`/api/routes/optimize/${assignmentId}`, { method: 'POST' });
}

export async function checkVehicleCapacity(request: CapacityCheckRequest): Promise<CapacityCheckResponse> {
  return apiFetch('/api/assignments/capacity-check', {
    method: 'POST',
    body: JSON.stringify(request),
  });
}

export async function fetchDispatchAnalytics(): Promise<DispatchAnalytics> {
  return apiFetch('/api/dispatch/analytics');
}

export async function fetchFleetVehicles(): Promise<FleetVehicle[]> {
  try {
    const res = await apiFetch<{ content: FleetVehicle[] }>('/api/vehicles?size=100');
    return res.content || [];
  } catch {
    return [];
  }
}
