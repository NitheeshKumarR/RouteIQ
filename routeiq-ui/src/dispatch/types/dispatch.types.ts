export interface Cluster {
  id: number;
  clusterCode: string;
  name: string;
  zone: string;
  parcelCount: number;
  centerLatitude: number;
  centerLongitude: number;
  radiusMeters: number;
  status: 'ACTIVE' | 'OPTIMIZED' | 'DISPATCHED' | 'PENDING';
  color: string;
  priority: 'HIGH' | 'NORMAL' | 'EXPRESS';
}

export interface Assignment {
  id: number;
  assignmentCode: string;
  driverId: number;
  driverName: string;
  vehicleId: number;
  vehiclePlate: string;
  vehicleType: string;
  maxWeightKg: number;
  currentWeightKg: number;
  maxVolumeM3: number;
  currentVolumeM3: number;
  assignedParcelsCount: number;
  capacityUtilizationPercentage: number;
  status: 'OPTIMIZED' | 'DISPATCHED' | 'PENDING' | 'IN_TRANSIT';
  clusterId: number;
  clusterName: string;
}

export interface RouteStop {
  id: number;
  routeId: number;
  stopOrder: number;
  parcelTrackingNumber: string;
  recipientName: string;
  address: string;
  latitude: number;
  longitude: number;
  packageWeightKg: number;
  timeWindow: string;
  estimatedArrival: string;
  status: 'PENDING' | 'IN_TRANSIT' | 'COMPLETED' | 'FAILED';
}

export interface Route {
  id: number;
  routeCode: string;
  clusterCode: string;
  driverId: number;
  driverName: string;
  vehicleId: number;
  vehiclePlate: string;
  zone: string;
  totalStops: number;
  totalDistanceKm: number;
  estimatedDurationMinutes: number;
  status: 'PLANNED' | 'ACTIVE' | 'COMPLETED';
  optimized: boolean;
  stops: RouteStop[];
}

export interface AlertItem {
  id: string;
  title: string;
  description: string;
  severity: 'CRITICAL' | 'WARNING' | 'INFO';
  timestamp: string;
}

export interface ActivityItem {
  time: string;
  event: string;
  details: string;
}

export interface DeliveryAnalyticsData {
  selectedRange: '7 Days' | '30 Days' | '90 Days';
  labels: string[];
  deliveriesCompleted: number[];
  onTimePercentage: number[];
  overallEfficiency: number;
}

export interface DashboardSummary {
  totalParcels: number;
  activeDrivers: number;
  availableVehicles: number;
  completedDeliveries: number;
  systemStatus: string;
  unreadNotificationsCount: number;
  recentAlerts: AlertItem[];
  recentActivity: ActivityItem[];
  deliveryAnalytics: DeliveryAnalyticsData;
}

export interface CapacityCheckRequest {
  vehicleId: number;
  addedWeightKg: number;
  addedVolumeM3: number;
  addedParcelsCount: number;
}

export interface CapacityCheckResponse {
  valid: boolean;
  currentWeightKg: number;
  maxWeightKg: number;
  projectedWeightKg: number;
  weightUtilizationPercentage: number;
  currentVolumeM3: number;
  maxVolumeM3: number;
  projectedVolumeM3: number;
  volumeUtilizationPercentage: number;
  message: string;
}

export interface RouteOptimizationResult {
  routeId: number;
  routeCode: string;
  originalDistanceKm: number;
  optimizedDistanceKm: number;
  distanceSavedKm: number;
  originalDurationMinutes: number;
  optimizedDurationMinutes: number;
  timeSavedMinutes: number;
  optimizationPercentage: number;
  orderedStops: RouteStop[];
  algorithmUsed: string;
}
