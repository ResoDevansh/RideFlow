import { Link } from "react-router-dom";

export function LandingPage() {
  return (
    <div className="app-shell">
      <header className="site-header">
        <div className="brand">
          Ride<span>Flow</span>
        </div>
        <div className="nav-actions">
          <Link className="btn btn-ghost" to="/auth">
            Sign in
          </Link>
          <Link className="btn btn-primary" to="/auth?mode=register">
            Get moving
          </Link>
        </div>
      </header>

      <section className="hero">
        <div className="hero-visual" aria-hidden="true">
          <div className="glow-orb" />
          <div className="road-plane" />
        </div>
        <div className="hero-copy">
          <h1 className="hero-brand">
            Ride<em>Flow</em>
          </h1>
          <p className="hero-lead">
            City rides that move with the street — request, match, and ride through a live backend built for scale.
          </p>
          <div className="hero-ctas">
            <Link className="btn btn-primary" to="/auth?mode=register&role=RIDER">
              Ride now
            </Link>
            <Link className="btn btn-ghost" to="/auth?mode=register&role=DRIVER">
              Drive with us
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
