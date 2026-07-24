import { useMemo, useState, type FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { api } from "../api";
import { useAuth } from "../auth";
import type { Role } from "../types";

export function AuthPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const { setSession } = useAuth();

  const initialMode = params.get("mode") === "register" ? "register" : "login";
  const initialRole = (params.get("role") === "DRIVER" ? "DRIVER" : "RIDER") as Role;

  const [mode, setMode] = useState<"login" | "register">(initialMode);
  const [role, setRole] = useState<Role>(initialRole);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [vehicleModel, setVehicleModel] = useState("Sedan");
  const [vehiclePlate, setVehiclePlate] = useState("");
  const [licenseNumber, setLicenseNumber] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const title = useMemo(
    () => (mode === "login" ? "Welcome back" : "Create your lane"),
    [mode]
  );

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const auth =
        mode === "login"
          ? await api.login(email, password)
          : await api.register(email, password, role);

      if (mode === "register") {
        if (auth.role === "RIDER") {
          try {
            await api.createRiderProfile(auth.token, auth.userId, name || email.split("@")[0], phone || undefined);
          } catch {
            // Profile may already exist on re-register edge cases.
          }
        } else {
          try {
            await api.createDriverProfile(auth.token, {
              userId: auth.userId,
              name: name || email.split("@")[0],
              phone: phone || undefined,
              vehicleModel: vehicleModel || "Sedan",
              vehiclePlate: vehiclePlate || `RF-${Math.floor(Math.random() * 9000 + 1000)}`,
              licenseNumber: licenseNumber || `LIC-${Math.floor(Math.random() * 90000 + 10000)}`,
            });
          } catch {
            // ignore duplicate profile
          }
        }
      }

      setSession({
        userId: auth.userId,
        email: auth.email,
        role: auth.role,
        token: auth.token,
      });

      navigate(auth.role === "DRIVER" ? "/driver" : "/rider", { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : "Authentication failed");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-layout">
      <aside className="auth-aside">
        <div className="brand" style={{ marginBottom: "auto" }}>
          <Link to="/">
            Ride<span>Flow</span>
          </Link>
        </div>
        <h1>
          Asphalt
          <br />
          to arrival.
        </h1>
        <p>One account, two lanes — riders request, drivers claim the street in real time.</p>
      </aside>

      <div className="auth-form-wrap">
        <form className="auth-form panel" onSubmit={onSubmit}>
          <h2>{title}</h2>
          <p className="sub">Connected to the RideFlow gateway at localhost:8080.</p>
          {error && <div className="alert">{error}</div>}

          {mode === "register" && (
            <div className="role-toggle" role="group" aria-label="Account type">
              <button
                type="button"
                className={`role-option ${role === "RIDER" ? "active" : ""}`}
                onClick={() => setRole("RIDER")}
              >
                Rider
              </button>
              <button
                type="button"
                className={`role-option ${role === "DRIVER" ? "active" : ""}`}
                onClick={() => setRole("DRIVER")}
              >
                Driver
              </button>
            </div>
          )}

          <div className="form-stack">
            {mode === "register" && (
              <>
                <label>
                  Name
                  <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Alex Rivera" />
                </label>
                <label>
                  Phone
                  <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+91 98765 43210" />
                </label>
              </>
            )}

            <label>
              Email
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@city.io"
              />
            </label>
            <label>
              Password
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="At least 6 characters"
              />
            </label>

            {mode === "register" && role === "DRIVER" && (
              <>
                <label>
                  Vehicle model
                  <input value={vehicleModel} onChange={(e) => setVehicleModel(e.target.value)} />
                </label>
                <label>
                  Plate
                  <input value={vehiclePlate} onChange={(e) => setVehiclePlate(e.target.value)} placeholder="KA01AB1234" />
                </label>
                <label>
                  License number
                  <input value={licenseNumber} onChange={(e) => setLicenseNumber(e.target.value)} />
                </label>
              </>
            )}

            <button className="btn btn-primary" type="submit" disabled={loading}>
              {loading ? "Working…" : mode === "login" ? "Sign in" : "Create account"}
            </button>
          </div>

          <p className="auth-switch">
            {mode === "login" ? "New here?" : "Already rolling?"}{" "}
            <button type="button" onClick={() => setMode(mode === "login" ? "register" : "login")}>
              {mode === "login" ? "Create an account" : "Sign in"}
            </button>
          </p>
        </form>
      </div>
    </div>
  );
}
