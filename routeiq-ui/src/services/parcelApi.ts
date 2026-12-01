import { apiFetch } from './apiClient'

export type AddressDto = {
  id?: number
  label?: string
  recipientName?: string
  addressLine1: string
  addressLine2?: string
  landmark?: string
  city: string
  state?: string
  postalCode: string
  country: string
  latitude?: number | null
  longitude?: number | null
  missingCoordinates?: boolean
}

export type TrackingEventDto = {
  id: number
  eventType: string
  status: string
  description: string
  eventTime: string
  location?: string
  sourceModule: string
  actorName?: string
  relatedAssignmentId?: number
  relatedDriverId?: number
  relatedIncidentId?: number
  relatedReassignmentId?: number
}

export type PodSummaryDto = {
  id: number
  recipientName: string
  recipientConfirmed: boolean
  remarks?: string
  deliveryLocation?: string
  hasSignatureOrPhoto: boolean
  fileReferenceUrl?: string
  deliveredAt: string
  driverName: string
}

export type ParcelSummary = {
  id: number
  trackingNumber: string
  customerId: number
  customerName: string
  recipientName: string
  destinationCity: string
  destinationState?: string
  weightKg: number
  status: string
  deadlineStatus: string
  deliveryDeadline: string
  currentAssignmentId?: number | null
  currentDriverId?: number | null
  currentDriverName?: string | null
  missingCoordinates: boolean
  createdAt: string
  updatedAt: string
}

export type ParcelDetail = {
  id: number
  trackingNumber: string
  customerId: number
  customerName: string
  recipientName: string
  recipientPhone: string
  recipientEmail?: string
  description: string
  category?: string
  weightKg: number
  lengthCm?: number
  widthCm?: number
  heightCm?: number
  deliveryInstructions?: string
  deliveryDeadline: string
  deadlineStatus: string
  status: string
  deliveryAddress: AddressDto
  currentAssignmentId?: number | null
  currentDriverId?: number | null
  currentDriverName?: string | null
  currentVehiclePlate?: string | null
  createdAt: string
  updatedAt: string
  cancelledAt?: string | null
  cancellationReason?: string | null
  deliveredAt?: string | null
  history: TrackingEventDto[]
  proofOfDelivery?: PodSummaryDto | null
}

export type PublicTracking = {
  trackingNumber: string
  currentStatus: string
  destinationCity: string
  destinationCountry: string
  deliveryDeadline?: string
  deliveredAt?: string
  latestDescription: string
  latestEventTime: string
  timeline: TrackingEventDto[]
}

export type ParcelStatistics = {
  totalParcels: number
  pendingParcels: number
  assignedParcels: number
  inTransitParcels: number
  outForDeliveryParcels: number
  deliveredParcels: number
  delayedParcels: number
  exceptionOrReassigningParcels: number
  cancelledParcels: number
  missingCoordinatesParcels: number
}

export type CustomerDashboardData = {
  totalOrders: number
  pendingOrders: number
  inTransitOrders: number
  deliveredOrders: number
  delayedOrders: number
  cancelledOrders: number
  recentOrders: ParcelSummary[]
  recentUpdates: TrackingEventDto[]
}

export type CustomerAnalyticsData = {
  days: number
  totalOrders: number
  deliveredCount: number
  inTransitCount: number
  delayedCount: number
  cancelledCount: number
  completionPercentage: number
  statusDistribution: { status: string; count: number }[]
  deliveriesOverTime: { date: string; created: number; delivered: number }[]
}

export type PageResult<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
}

export async function fetchCustomerDashboard(): Promise<CustomerDashboardData> {
  return apiFetch('/api/customer/dashboard')
}

export async function fetchCustomerOrders(params: {
  status?: string
  search?: string
  page?: number
  size?: number
  sortBy?: string
  sortDir?: string
}): Promise<PageResult<ParcelSummary>> {
  const qs = new URLSearchParams()
  if (params.status && params.status !== 'ALL') qs.set('status', params.status)
  if (params.search?.trim()) qs.set('search', params.search.trim())
  qs.set('page', String(params.page ?? 0))
  qs.set('size', String(params.size ?? 10))
  if (params.sortBy) qs.set('sortBy', params.sortBy)
  if (params.sortDir) qs.set('sortDir', params.sortDir)
  return apiFetch(`/api/customer/orders?${qs.toString()}`)
}

export async function fetchCustomerAnalytics(days: number): Promise<CustomerAnalyticsData> {
  return apiFetch(`/api/customer/analytics?days=${days}`)
}

export async function fetchSavedAddresses(): Promise<AddressDto[]> {
  return apiFetch('/api/customer/addresses')
}

export async function createSavedAddress(address: AddressDto): Promise<AddressDto> {
  return apiFetch('/api/customer/addresses', { method: 'POST', body: JSON.stringify(address) })
}

export async function deleteSavedAddress(id: number): Promise<void> {
  return apiFetch(`/api/customer/addresses/${id}`, { method: 'DELETE' })
}

export async function fetchAdminParcels(params: {
  status?: string
  search?: string
  page?: number
  size?: number
  sortBy?: string
  sortDir?: string
}): Promise<PageResult<ParcelSummary>> {
  const qs = new URLSearchParams()
  if (params.status && params.status !== 'ALL') qs.set('status', params.status)
  if (params.search?.trim()) qs.set('search', params.search.trim())
  qs.set('page', String(params.page ?? 0))
  qs.set('size', String(params.size ?? 15))
  if (params.sortBy) qs.set('sortBy', params.sortBy)
  if (params.sortDir) qs.set('sortDir', params.sortDir)
  return apiFetch(`/api/parcels?${qs.toString()}`)
}

export async function fetchParcelStatistics(): Promise<ParcelStatistics> {
  return apiFetch('/api/parcels/statistics')
}

export async function fetchParcelDetails(id: number): Promise<ParcelDetail> {
  return apiFetch(`/api/parcels/${id}`)
}

export async function createParcel(payload: Record<string, unknown>): Promise<ParcelDetail> {
  return apiFetch('/api/parcels', { method: 'POST', body: JSON.stringify(payload) })
}

export async function updateParcel(id: number, payload: Record<string, unknown>): Promise<ParcelDetail> {
  return apiFetch(`/api/parcels/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
}

export async function cancelParcel(id: number, reason: string): Promise<ParcelDetail> {
  return apiFetch(`/api/parcels/${id}/cancel`, { method: 'PATCH', body: JSON.stringify({ reason }) })
}

export async function lookupPublicTracking(trackingNumber: string): Promise<PublicTracking> {
  return apiFetch(`/api/tracking/${encodeURIComponent(trackingNumber.trim())}`)
}
