import type {
  AuthResponse,
  FareEstimate,
  NotificationItem,
  Payment,
  Role,
  Trip,
} from "./types";

const API_BASE = import.meta.env.VITE_API_BASE ?? "";

async function request<T>(
  path: string,
  options: RequestInit = {},
  token?: string | null
): Promise<T> {
  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && options.body) {
    headers.set("Content-Type", "application/json");
  }
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  let res: Response;
  try {
    res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  } catch {
    throw new Error("Can't reach RideFlow right now. Check your connection and try again.");
  }
  if (res.status === 204) {
    return undefined as T;
  }

  const text = await res.text();
  let data: unknown = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!res.ok) {
    throw new Error(friendlyError(res.status, data));
  }

  return data as T;
}

/**
 * Turn backend error payloads (Spring ProblemDetail, {message}, {error}, plain
 * text) and bare HTTP statuses into a message a rider or driver can actually act on.
 */
function friendlyError(status: number, data: unknown): string {
  const raw =
    typeof data === "object" && data
      ? (data as Record<string, unknown>).detail ??
        (data as Record<string, unknown>).message ??
        (data as Record<string, unknown>).error
      : typeof data === "string" && data.trim()
        ? data
        : undefined;

  const serverMessage = typeof raw === "string" ? raw.trim() : "";
  if (serverMessage) return serverMessage;

  switch (status) {
    case 400:
      return "Something in that request wasn't quite right. Please check the details and try again.";
    case 401:
      return "Your session has expired. Please sign in again.";
    case 403:
      return "You don't have permission to do that.";
    case 404:
      return "We couldn't find what you were looking for.";
    case 409:
      return "That action conflicts with the current state. Please refresh and try again.";
    case 429:
      return "You're going a bit fast — please wait a moment and try again.";
    case 500:
      return "Something went wrong on our end. Please try again in a moment.";
    case 502:
    case 503:
    case 504:
      return "The service is temporarily unavailable. Please try again shortly.";
    default:
      return "We hit an unexpected problem. Please try again.";
  }
}

export const api = {
  register(email: string, password: string, role: Role) {
    return request<AuthResponse>("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password, role }),
    });
  },

  login(email: string, password: string) {
    return request<AuthResponse>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
  },

  createRiderProfile(token: string, userId: string, name: string, phone?: string) {
    return request("/api/users/riders", {
      method: "POST",
      body: JSON.stringify({ userId, name, phone }),
    }, token);
  },

  createDriverProfile(
    token: string,
    payload: {
      userId: string;
      name: string;
      phone?: string;
      vehicleModel: string;
      vehiclePlate: string;
      licenseNumber: string;
    }
  ) {
    return request("/api/drivers", {
      method: "POST",
      body: JSON.stringify(payload),
    }, token);
  },

  estimateFare(
    token: string,
    pickupLat: number,
    pickupLng: number,
    dropoffLat: number,
    dropoffLng: number
  ) {
    return request<FareEstimate>("/api/pricing/estimate", {
      method: "POST",
      body: JSON.stringify({ pickupLat, pickupLng, dropoffLat, dropoffLng }),
    }, token);
  },

  createTrip(
    token: string,
    riderId: string,
    pickupLat: number,
    pickupLng: number,
    dropoffLat: number,
    dropoffLng: number
  ) {
    return request<Trip>("/api/trips", {
      method: "POST",
      body: JSON.stringify({ riderId, pickupLat, pickupLng, dropoffLat, dropoffLng }),
    }, token);
  },

  getTrip(token: string, tripId: string) {
    return request<Trip>(`/api/trips/${tripId}`, {}, token);
  },

  listRiderTrips(token: string, riderId: string) {
    return request<Trip[]>(`/api/trips/rider/${riderId}`, {}, token);
  },

  listDriverTrips(token: string, driverId: string) {
    return request<Trip[]>(`/api/trips/driver/${driverId}`, {}, token);
  },

  acceptTrip(token: string, tripId: string, driverId: string) {
    return request<Trip>(`/api/trips/${tripId}/accept?driverId=${driverId}`, { method: "POST" }, token);
  },

  arriveTrip(token: string, tripId: string, driverId: string) {
    return request<Trip>(`/api/trips/${tripId}/arrive?driverId=${driverId}`, { method: "POST" }, token);
  },

  startTrip(token: string, tripId: string, driverId: string) {
    return request<Trip>(`/api/trips/${tripId}/start?driverId=${driverId}`, { method: "POST" }, token);
  },

  completeTrip(token: string, tripId: string, driverId: string) {
    return request<Trip>(`/api/trips/${tripId}/complete?driverId=${driverId}`, { method: "POST" }, token);
  },

  cancelTrip(token: string, tripId: string, actorId: string) {
    return request<Trip>(`/api/trips/${tripId}/cancel?actorId=${actorId}`, { method: "POST" }, token);
  },

  goOnline(token: string, driverId: string) {
    return request<void>(`/api/locations/online?driverId=${driverId}`, { method: "POST" }, token);
  },

  goOffline(token: string, driverId: string) {
    return request<void>(`/api/locations/offline?driverId=${driverId}`, { method: "POST" }, token);
  },

  updateLocation(token: string, driverId: string, latitude: number, longitude: number) {
    return request("/api/locations", {
      method: "POST",
      body: JSON.stringify({ driverId, latitude, longitude }),
    }, token);
  },

  getPayment(token: string, tripId: string) {
    return request<Payment>(`/api/payments/trip/${tripId}`, {}, token);
  },

  listNotifications(token: string, userId: string) {
    return request<NotificationItem[]>(`/api/notifications/user/${userId}`, {}, token);
  },
};
