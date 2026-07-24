import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { api } from "../api";
import { useAuth } from "../auth";
import type { NotificationItem, Trip } from "../types";

const DEFAULT_LOC = { lat: 12.972, lng: 77.595 };

export function DriverPage() {
  const { session, logout } = useAuth();
  const [online, setOnline] = useState(false);
  const [lat, setLat] = useState(DEFAULT_LOC.lat);
  const [lng, setLng] = useState(DEFAULT_LOC.lng);
  const [trips, setTrips] = useState<Trip[]>([]);
  const [active, setActive] = useState<Trip | null>(null);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);

  useEffect(() => {
    if (!session || session.role !== "DRIVER") return;
    const auth = session;
    let cancelled = false;

    async function refresh() {
      try {
        const list = await api.listDriverTrips(auth.token, auth.userId);
        if (cancelled) return;
        setTrips(list);
        const live =
          list.find((t) =>
            ["MATCHED", "ACCEPTED", "ARRIVED", "IN_PROGRESS"].includes(t.status)
          ) ?? null;
        setActive(live);
        setNotifications(await api.listNotifications(auth.token, auth.userId));
      } catch {
        /* keep UI calm while offline */
      } finally {
        if (!cancelled) setInitialLoading(false);
      }
    }

    refresh();
    const id = window.setInterval(refresh, 2500);
    return () => {
      cancelled = true;
      window.clearInterval(id);
    };
  }, [session]);

  if (!session) return <Navigate to="/auth" replace />;
  if (session.role !== "DRIVER") return <Navigate to="/rider" replace />;

  const auth = session;

  async function toggleOnline() {
    setError(null);
    setBusy(true);
    try {
      if (online) {
        await api.goOffline(auth.token, auth.userId);
        setOnline(false);
      } else {
        await api.goOnline(auth.token, auth.userId);
        await api.updateLocation(auth.token, auth.userId, lat, lng);
        setOnline(true);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not update availability");
    } finally {
      setBusy(false);
    }
  }

  async function pingLocation() {
    setBusy(true);
    setError(null);
    try {
      await api.updateLocation(auth.token, auth.userId, lat, lng);
      if (!online) {
        await api.goOnline(auth.token, auth.userId);
        setOnline(true);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Location update failed");
    } finally {
      setBusy(false);
    }
  }

  async function advance(action: "accept" | "arrive" | "start" | "complete") {
    if (!active) return;
    setBusy(true);
    setError(null);
    try {
      const fn = {
        accept: api.acceptTrip,
        arrive: api.arriveTrip,
        start: api.startTrip,
        complete: api.completeTrip,
      }[action];
      const updated = await fn(auth.token, active.id, auth.userId);
      setActive(updated);
      const list = await api.listDriverTrips(auth.token, auth.userId);
      setTrips(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Action failed");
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
          <h1>Driver lane</h1>
          <p className="sub">
            Go online near pickup demand, then step the trip from matched to complete.
          </p>
          {error && <div className="alert">{error}</div>}
          {online && <div className="alert ok">You are online and visible to matching.</div>}

          <div className="form-stack">
            <label>
              Your lat / lng
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.5rem" }}>
                <input type="number" step="any" value={lat} onChange={(e) => setLat(Number(e.target.value))} />
                <input type="number" step="any" value={lng} onChange={(e) => setLng(Number(e.target.value))} />
              </div>
            </label>
          </div>

          <div className="action-row">
            <button
              className={`btn ${online ? "btn-danger" : "btn-signal"}`}
              type="button"
              disabled={busy}
              onClick={toggleOnline}
            >
              {busy ? <span className="spinner" /> : null}
              {online ? "Go offline" : "Go online"}
            </button>
            <button className="btn btn-ghost" type="button" disabled={busy} onClick={pingLocation}>
              {busy ? <span className="spinner" /> : null}
              Push GPS
            </button>
          </div>

          <div className="map-stage" style={{ marginTop: "1.25rem" }} aria-hidden="true">
            <div className="map-grid" />
            <div className="map-pin pickup" style={{ left: "48%", top: "46%" }} />
          </div>
        </section>

        <section className="panel">
          <h2>Active assignment</h2>
          {!active ? (
            <p className="empty">Waiting for a match. Keep GPS near rider pickups.</p>
          ) : (
            <>
              <p className="sub">
                Trip {active.id.slice(0, 8)}… · {active.status} · ₹{Number(active.fareAmount).toFixed(2)}
              </p>
              <div className="action-row">
                {active.status === "MATCHED" && (
                  <button className="btn btn-primary" type="button" disabled={busy} onClick={() => advance("accept")}>
                    {busy ? <span className="spinner" /> : null}
                    Accept
                  </button>
                )}
                {active.status === "ACCEPTED" && (
                  <button className="btn btn-primary" type="button" disabled={busy} onClick={() => advance("arrive")}>
                    {busy ? <span className="spinner" /> : null}
                    Arrived
                  </button>
                )}
                {active.status === "ARRIVED" && (
                  <button className="btn btn-primary" type="button" disabled={busy} onClick={() => advance("start")}>
                    {busy ? <span className="spinner" /> : null}
                    Start trip
                  </button>
                )}
                {active.status === "IN_PROGRESS" && (
                  <button className="btn btn-signal" type="button" disabled={busy} onClick={() => advance("complete")}>
                    {busy ? <span className="spinner" /> : null}
                    Complete
                  </button>
                )}
              </div>
            </>
          )}

          <h2 style={{ marginTop: "1.5rem" }}>Recent trips</h2>
          {initialLoading ? (
            <ul className="skeleton-list">
              {[0, 1, 2].map((i) => (
                <li key={i} className="skeleton-card">
                  <div className="skeleton-line sm" />
                  <div className="skeleton-line md" />
                </li>
              ))}
            </ul>
          ) : trips.length === 0 ? (
            <p className="empty">No trips assigned yet.</p>
          ) : (
            <ul className="notif-list">
              {trips.slice(0, 6).map((t) => (
                <li key={t.id}>
                  <div className="type">{t.status}</div>
                  <div className="msg">
                    {t.id.slice(0, 8)}… · ₹{Number(t.fareAmount).toFixed(2)}
                  </div>
                </li>
              ))}
            </ul>
          )}

          <h2 style={{ marginTop: "1.5rem" }}>Notifications</h2>
          {initialLoading ? (
            <ul className="skeleton-list">
              {[0, 1].map((i) => (
                <li key={i} className="skeleton-card">
                  <div className="skeleton-line sm" />
                  <div className="skeleton-line md" />
                </li>
              ))}
            </ul>
          ) : notifications.length === 0 ? (
            <p className="empty">No events yet.</p>
          ) : (
            <ul className="notif-list">
              {notifications.slice(0, 6).map((n) => (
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
