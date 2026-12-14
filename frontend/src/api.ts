const API_BASE = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '';

export const ENDPOINTS = {
  login: `${API_BASE}/api/auth/login`,
  satellites: `${API_BASE}/api/satellites`,
  stations: `${API_BASE}/api/stations`,
  bookings: `${API_BASE}/api/bookings`,
  notifications: `${API_BASE}/api/notifications`,
} as const;

export interface AuthResponse {
  token: string;
  tokenType: string;
  username: string;
  role: string;
  expiresInSeconds: number;
}

export interface Satellite {
  id: number;
  name: string;
  type: string;
  priority: number;
  status: string;
}

export interface GroundStation {
  id: number;
  name: string;
  location: string;
  channelCapacity: number;
  status: string;
}

export type BookingStatus = 'CONFIRMED' | 'ALTERNATIVE_ASSIGNED' | 'REJECTED';

export interface Booking {
  id: number;
  satelliteId: number;
  stationId: number;
  startTime: string;
  endTime: string;
  satellitePriority: number;
  status: BookingStatus;
  message: string;
}

export interface NotificationItem {
  id: number;
  eventId: string;
  bookingId: number;
  satelliteId: number;
  stationId: number;
  eventType: string;
  severity: 'INFO' | 'WARN' | 'HIGH' | string;
  message: string;
  createdAt: string;
}

export interface ApiLogEntry {
  id: number;
  timestamp: string;
  method: 'GET' | 'POST';
  url: string;
  requestBody?: unknown;
  status: number | null;
  statusText: string;
  ok: boolean;
  durationMs: number;
  responseBody: unknown;
}

let logSeq = 1;
let authToken: string | null = sessionStorage.getItem('gateway_jwt');

export function getStoredToken(): string | null {
  return authToken;
}

export function setAuthToken(token: string | null) {
  authToken = token;
  if (token) {
    sessionStorage.setItem('gateway_jwt', token);
  } else {
    sessionStorage.removeItem('gateway_jwt');
  }
}

export async function callApi<T>(
  method: 'GET' | 'POST',
  url: string,
  body?: unknown,
): Promise<{ ok: boolean; data: T | null; log: ApiLogEntry }> {
  const start = performance.now();
  const timestamp = new Date().toLocaleTimeString();

  const headers: Record<string, string> = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (authToken) {
    headers['Authorization'] = `Bearer ${authToken}`;
  }

  try {
    const res = await fetch(url, {
      method,
      headers: Object.keys(headers).length > 0 ? headers : undefined,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });

    const durationMs = Math.round(performance.now() - start);
    const text = await res.text();
    let parsed: unknown = null;
    try {
      parsed = text ? JSON.parse(text) : null;
    } catch {
      parsed = text;
    }

    const log: ApiLogEntry = {
      id: logSeq++,
      timestamp,
      method,
      url,
      requestBody: body,
      status: res.status,
      statusText: res.statusText || (res.ok ? 'OK' : 'Error'),
      ok: res.ok,
      durationMs,
      responseBody: parsed,
    };

    return {
      ok: res.ok,
      data: res.ok ? (parsed as T) : null,
      log,
    };
  } catch (err) {
    const durationMs = Math.round(performance.now() - start);
    const message = err instanceof Error ? err.message : 'Network error';
    const log: ApiLogEntry = {
      id: logSeq++,
      timestamp,
      method,
      url,
      requestBody: body,
      status: null,
      statusText: 'OFFLINE / NETWORK ERROR',
      ok: false,
      durationMs,
      responseBody: { error: `${message} (is API Gateway running?)` },
    };

    return { ok: false, data: null, log };
  }
}
