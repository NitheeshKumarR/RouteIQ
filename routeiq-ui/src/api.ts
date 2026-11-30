/* api.ts – typed API client for RouteIQ
 *
 * Design decisions for your presentation:
 *  - All requests go through one apiFetch() function so the JWT header,
 *    base URL and error handling are in one place.
 *  - On a 401 the token is cleared and the user is sent back to login.
 *  - A failed request never silently falls back to sample/demo data.
 *  - The base URL is read from VITE_API_URL (env var) so it works in
 *    dev (localhost:8080) and after deployment without code changes.
 */

export const API_BASE = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

// ── Types (mirror the backend DTOs) ─────────────────────────────────────────

export type ParcelStatusEnum =
  | 'CREATED'
  | 'ASSIGNED'
  | 'IN_TRANSIT'
  | 'DELAYED'
  | 'DELIVERED'
  | 'CANCELLED';

export interface TrackingEventDto {
  id: number;
  eventType: string;
  status: ParcelStatusEnum;
  statusLabel: string;
  description: string;
  occurredAt: string; // ISO-8601 UTC
  source: string;
}

export interface ParcelDto {
  id: number;
  trackingId: string;
  customerId: number;
  customerName: string;
  recipientName: string;
  recipientPhone: string | null;
  deliveryStreet: string;
  deliveryCity: string;
  deliveryState: string | null;
  deliveryPostal: string | null;
  deliveryCountry: string;
  weightKg: number;
  description: string | null;
  deadline: string; // ISO-8601 UTC
  status: ParcelStatusEnum;
  statusLabel: string;
  assignedDriverId: number | null;
  assignedDriverName: string | null;
  createdAt: string;
  updatedAt: string;
  trackingEvents: TrackingEventDto[] | null;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface AuthResponseDto {
  token: string;
  role: string;
  userId: number;
  fullName: string;
  email: string;
}

export interface ApiError {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}

// ── Core fetch wrapper ───────────────────────────────────────────────────────

async function apiFetch<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const token = localStorage.getItem('routeiq-token');

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string>),
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (res.status === 401) {
    // Token expired or invalid – clear session and redirect
    localStorage.removeItem('routeiq-token');
    localStorage.removeItem('routeiq-user');
    window.location.href = '/';
    throw { status: 401, message: 'Session expired. Please log in again.' } as ApiError;
  }

  if (!res.ok) {
    let err: ApiError;
    try {
      err = await res.json();
    } catch {
      err = { status: res.status, message: res.statusText || 'Request failed' };
    }
    throw err;
  }

  // 204 No Content
  if (res.status === 204) return undefined as unknown as T;

  return res.json() as Promise<T>;
}

// ── Auth ─────────────────────────────────────────────────────────────────────

export const authApi = {
  register: (body: {
    email: string;
    password: string;
    fullName: string;
    role?: string;
  }) => apiFetch<AuthResponseDto>('/api/auth/register', { method: 'POST', body: JSON.stringify(body) }),

  login: (email: string, password: string) =>
    apiFetch<AuthResponseDto>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),
};

// ── Parcels ───────────────────────────────────────────────────────────────────

export interface CreateParcelBody {
  recipientName: string;
  recipientPhone?: string;
  deliveryStreet: string;
  deliveryCity: string;
  deliveryState?: string;
  deliveryPostal?: string;
  deliveryCountry?: string;
  weightKg: number;
  description?: string;
  deadline: string; // ISO-8601 UTC
}

export const parcelApi = {
  /** Create a parcel – customer must be logged in. */
  create: (body: CreateParcelBody) =>
    apiFetch<ParcelDto>('/api/parcels', { method: 'POST', body: JSON.stringify(body) }),

  /** Customer's own orders, paginated. */
  myParcels: (page = 0, size = 20) =>
    apiFetch<PageResponse<ParcelDto>>(`/api/customer/me/parcels?page=${page}&size=${size}`),

  /** Single parcel by database ID (owner or admin). */
  getById: (id: number) => apiFetch<ParcelDto>(`/api/parcels/${id}`),

  /** Admin search all parcels. */
  adminSearch: (params: { status?: string; query?: string; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.status) qs.set('status', params.status);
    if (params.query) qs.set('query', params.query);
    qs.set('page', String(params.page ?? 0));
    qs.set('size', String(params.size ?? 20));
    return apiFetch<PageResponse<ParcelDto>>(`/api/parcels?${qs}`);
  },

  /** Update allowed fields (recipient, address, deadline). */
  update: (id: number, body: CreateParcelBody) =>
    apiFetch<ParcelDto>(`/api/parcels/${id}`, { method: 'PUT', body: JSON.stringify(body) }),

  /** Cancel an eligible parcel. */
  cancel: (id: number, reason?: string) => {
    const qs = reason ? `?reason=${encodeURIComponent(reason)}` : '';
    return apiFetch<ParcelDto>(`/api/parcels/${id}/cancel${qs}`, { method: 'POST' });
  },

  /** Public tracking by tracking ID. */
  track: (trackingId: string) => apiFetch<ParcelDto>(`/api/tracking/${trackingId}`),
};
