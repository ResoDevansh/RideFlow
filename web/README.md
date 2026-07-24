# RideFlow Web UI

React + Vite frontend for the RideFlow ride-hailing backend.

## Run

Backend must be reachable at `http://localhost:8080` (Docker Compose or local Maven services).

```bash
npm install
npm run dev
```

App: http://localhost:5173  
API calls are proxied to the gateway via Vite (`/api` → `:8080`).

## Flows

- **Landing** — brand-first hero
- **Auth** — register/login as RIDER or DRIVER (creates profile on register)
- **Rider** — fare estimate, request ride, live status polling, payment + notifications
- **Driver** — go online / GPS, accept → arrive → start → complete

## Design

Asphalt-night palette (graphite + teal accent + signal amber), Syne + Public Sans typography, motion on hero road plane and trip route.
