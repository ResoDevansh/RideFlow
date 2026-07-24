export type Role = "RIDER" | "DRIVER";

export type TripStatus =
  | "REQUESTED"
  | "MATCHED"
  | "ACCEPTED"
  | "ARRIVED"
  | "IN_PROGRESS"
  | "COMPLETED"
  | "CANCELLED";

export interface AuthResponse {
  userId: string;
  email: string;
  role: Role;
  token: string;
}

export interface Trip {
  id: string;
  riderId: string;
  driverId: string | null;
  pickupLat: number;
  pickupLng: number;
  dropoffLat: number;
  dropoffLng: number;
  status: TripStatus;
  fareAmount: number;
  createdAt: string;
  updatedAt: string;
}

export interface FareEstimate {
  estimatedFare: number;
  distanceKm: number;
  estimatedMinutes: number;
  surgeMultiplier: number;
  currency: string;
}

export interface Payment {
  id: string;
  tripId: string;
  riderId: string;
  amount: number;
  status: string;
  createdAt: string;
}

export interface NotificationItem {
  id: string;
  userId: string;
  tripId: string;
  type: string;
  message: string;
  channel: string;
  sent: boolean;
  createdAt: string;
}

export interface Session {
  userId: string;
  email: string;
  role: Role;
  token: string;
}
