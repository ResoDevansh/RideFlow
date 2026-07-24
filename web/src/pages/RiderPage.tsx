import { useEffect, useMemo, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { api } from "../api";
import { useAuth } from "../auth";
import type { FareEstimate, NotificationItem, Payment, Trip, TripStatus } from "../types";

const STATUSES: TripStatus[] = [
  "REQUESTED",
  "MATCHED",
  "ACCEPTED",
  "ARRIVED",
  "IN_PROGRESS",
  "COMPLETED",
];

const BLR = {
  pickup: { lat: 12.9716, lng: 77.5946 },
  dropoff: { lat: 12.9352, lng: 77.6245 },
};

const TERMINAL: TripStatus[] = ["COMPLETED", "CANCELLED"];
const ACTIVE: TripStatus[] = ["REQUESTED", "MATCHED", "ACCEPTED", "ARRIVED", "IN_PROGRESS"];

function statusIndex(status: TripStatus) {
  if (status === "CANCELLED") return -1;
  return STATUSES.indexOf(status);
}

function isActive(trip: Trip | null): boolean {
  return !!trip && ACTIVE.includes(trip.status);
}

export function RiderPage() {
  const { session, logout } = useAuth();
  const [pickupLat, setPickupLat] = useState(BLR.pickup.lat);
  const [pickupLng, setPickupLng] = useState(BLR.pickup.lng);
  const [dropoffLat, setDropoffLat] = useState(BLR.dropoff.lat);
  const [dropoffLng, setDropoffLng] = useState(BLR.dropoff.lng);
  const [estimate, setEstimate] = useState<FareEstimate | null>(null);
  const [trip, setTrip] = useState<Trip | null>(null);
  const [payment, setPayment] = useState<Payment | null>(null);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [requesting, setRequesting] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);

  const activeIdx = trip ? statusIndex(trip.status) : -1;

  // On load, restore any in-progress trip and show existing notifications.
  useEffect(() => {
    if (!session || session.role !== "RIDER") return;
    let cancelled = false;

    (async () => {
      try {
        const trips = await api.listRiderTrips(session.token, session.userId);
        if (cancelled) return;
        const live = trips.find((t) => ACTIVE.includes(t.status));
        if (live) setTrip(live);
      } catch {
        /* ignore */
      }
      try {
        const notifs = await api.listNotifications(session.token, session.userId);
        if (!cancelled) setNotifications(notifs);
      } catch {
        /* ignore */
      }
      if (!cancelled) setInitialLoading(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [session]);

  // Live polling: trip status + notifications refresh while a trip is active.
  useEffect(() => {
    if (!trip || !session || session.role !== "RIDER") return;
    if (TERMINAL.includes(trip.status)) return;

    const tripId = trip.id;
    const id = window.setInterval(async () => {
      try {
        const latest = await api.getTrip(session.token, tripId);
        setTrip(latest);
        try {
          setNotifications(await api.listNotifications(session.token, session.userId));
        } catch {
          /* notifications best-effort */
        }
        if (latest.status === "COMPLETED") {
          try {
            setPayment(await api.getPayment(session.token, latest.id));
          } catch {
            /* payment may lag */
          }
        }
      } catch {
        /* keep polling */
      }
    }, 2000);

    return () => window.clearInterval(id);
  }, [trip, session]);

  const fareLabel = useMemo(() => {
    if (trip?.fareAmount != null) return `₹${Number(trip.fareAmount).toFixed(2)}`;
    if (estimate) return `₹${Number(estimate.estimatedFare).toFixed(2)}`;
    return "—";
  }, [trip, estimate]);

  if (!session) return <Navigate to="/auth" replace />;
  if (session.role !== "RIDER") return <Navigate to="/driver" replace />;

  const auth = session;
  const rideActive = isActive(trip);

  async function onEstimate() {
    setError(null);
    setBusy(true);
    try {
      const result = await api.estimateFare(
        auth.token,
        pickupLat,
        pickupLng,
        dropoffLat,
        dropoffLng
      );
      setEstimate(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Estimate failed");
    } finally {
      setBusy(false);
    }
  }

  async function onRequestRide() {
    if (isActive(trip)) {
      setError("You already have a ride in progress. Complete or cancel it before requesting another.");
      return;
    }
    setError(null);
    setBusy(true);
    setRequesting(true);
    setPayment(null);
    try {
      const created = await api.createTrip(
        auth.token,
        auth.userId,
        pickupLat,
        pickupLng,
        dropoffLat,
        dropoffLng
      );
      setTrip(created);
      setNotifications(await api.listNotifications(auth.token, auth.userId));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not request ride");
      // Backend rejects a second concurrent trip; surface the existing one.
      try {
        const trips = await api.listRiderTrips(auth.token, auth.userId);
        const live = trips.find((t) => ACTIVE.includes(t.status));
        if (live) setTrip(live);
      } catch {
        /* ignore */
      }
    } finally {
      setBusy(false);
      setRequesting(false);
    }
  }

  async function onCancel() {
    if (!trip) return;
    setBusy(true);
    try {
      const cancelled = await api.cancelTrip(auth.token, trip.id, auth.userId);
      setTrip(cancelled);
      try {
        setNotifications(await api.listNotifications(auth.token, auth.userId));
      } catch {
        /* best-effort */
      }
      // Reconcile: surface any other still-active trip (e.g. legacy orphans).
      try {
        const trips = await api.listRiderTrips(auth.token, auth.userId);
        const live = trips.find((t) => ACTIVE.includes(t.status));
        if (live) setTrip(live);
      } catch {
        /* ignore */
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Cancel failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="app-shell panel-page">
      <header className="site-header" style={{ padding: 0 }}>
        <Link className="brand" to="/">
          Ride<span>Flow</span>
        </Link>
        <div className="nav-actions">
          <span className="user-meta">{auth.email}</span>
          <button className="btn btn-ghost" type="button" onClick={logout}>
            Sign out
          </button>
        </div>
      </header>

      <div className="panel-grid">
        <section className="panel">
          <h1>Request a ride</h1>
          <p className="sub">Pick coordinates or keep the Bengaluru defaults, then watch matching live.</p>
          {error && <div className="alert">{error}</div>}

          <div className="map-stage" aria-hidden="true">
            <div className="map-grid" />
            <div className="map-route" />
            <div className="map-pin pickup" />
            <div className="map-pin dropoff" />
          </div>

          <div className="form-stack" style={{ marginTop: "1.1rem" }}>
            <label>
              Pickup lat / lng
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.5rem" }}>
                <input type="number" step="any" value={pickupLat} onChange={(e) => setPickupLat(Number(e.target.value))} />
                <input type="number" step="any" value={pickupLng} onChange={(e) => setPickupLng(Number(e.target.value))} />
              </div>
            </label>
            <label>
              Dropoff lat / lng
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.5rem" }}>
                <input type="number" step="any" value={dropoffLat} onChange={(e) => setDropoffLat(Number(e.target.value))} />
                <input type="number" step="any" value={dropoffLng} onChange={(e) => setDropoffLng(Number(e.target.value))} />
              </div>
            </label>
          </div>

          <div className="action-row">
            <button className="btn btn-ghost" type="button" disabled={busy || rideActive} onClick={onEstimate}>
              {busy && !requesting ? (
                <>
                  <span className="spinner" /> Estimating…
                </>
              ) : (
                "Estimate fare"
              )}
            </button>
            <button
              className="btn btn-primary"
              type="button"
              disabled={busy || rideActive}
              onClick={onRequestRide}
            >
              {requesting ? (
                <>
                  <span className="spinner" /> Requesting…
                </>
              ) : rideActive ? (
                "Ride in progress"
              ) : (
                "Request ride"
              )}
            </button>
            {rideActive && (
              <button className="btn btn-danger" type="button" disabled={busy} onClick={onCancel}>
                Cancel
              </button>
            )}
          </div>
          {rideActive && (
            <p className="empty" style={{ marginTop: "0.75rem" }}>
              Tracking your current ride live — you can request a new one once it completes or is cancelled.
            </p>
          )}

          <div className="metric-row">
            <div className="metric">
              <div className="label">Fare</div>
              <div className="value">{fareLabel}</div>
            </div>
            <div className="metric">
              <div className="label">Distance</div>
              <div className="value">
                {estimate ? `${Number(estimate.distanceKm).toFixed(1)} km` : "—"}
              </div>
            </div>
          </div>
        </section>

        <section className="panel">
          <h2>Live trip</h2>
          <p className="sub">
            {trip
              ? `Status ${trip.status}${trip.driverId ? ` · driver ${trip.driverId.slice(0, 8)}…` : ""}`
              : requesting
                ? "Requesting your ride…"
                : "No active trip yet."}
          </p>

          {requesting && !trip ? (
            <div className="skeleton-card">
              <div className="skeleton-line sm" />
              <div className="skeleton-line md" />
              <div className="skeleton-line md" style={{ width: "55%" }} />
            </div>
          ) : (
            <div className="status-rail">
              {STATUSES.map((s, i) => (
                <span
                  key={s}
                  className={`status-chip ${activeIdx === i ? "active" : ""} ${activeIdx > i ? "done" : ""}`}
                >
                  {s.replace("_", " ")}
                </span>
              ))}
            </div>
          )}

          {payment && (
            <div className="alert ok">
              Payment {payment.status} · ₹{Number(payment.amount).toFixed(2)}
            </div>
          )}

          <h2 style={{ marginTop: "1.5rem" }}>Notifications</h2>
          {initialLoading ? (
            <ul className="skeleton-list">
              {[0, 1, 2].map((i) => (
                <li key={i} className="skeleton-card">
                  <div className="skeleton-line sm" />
                  <div className="skeleton-line md" />
                </li>
              ))}
            </ul>
          ) : notifications.length === 0 ? (
            <p className="empty">Trip events will land here as Kafka fires.</p>
          ) : (
            <ul className="notif-list">
              {notifications.slice(0, 8).map((n) => (
                <li key={n.id}>
                  <div className="type">{n.type}</div>
                  <div className="msg">{n.message}</div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  );
}
