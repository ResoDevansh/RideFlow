# Recording the RideFlow demo (GIF / video)

A 60–90 second screen recording is the highest-ROI "proof it works" asset for a resume —
it shows the live rider ↔ driver flow, the aggregated Swagger UI, and a distributed trace,
without the cost/fragility of hosting the full 10-service stack.

> A generated starter GIF already ships at `docs/images/demo.gif` (embedded in the README).
> Use the steps below to replace it with a smoother, narrated screen recording when you want.

## Tool

Use **[ScreenToGif](https://www.screentogif.com/)** (Windows, free, open-source). It records
a region of the screen and exports directly to an optimized `.gif` or `.mp4`.

- Alternative video: Windows **Xbox Game Bar** (`Win + G`) → records `.mp4`.
- Keep the final GIF **under ~10 MB** so GitHub renders it inline in the README.

### Recommended settings
- **Region**: ~1280×720 (crop the browser window; hide bookmarks bar).
- **FPS**: 15 (plenty for UI; keeps file small).
- **Length**: 60–90s. Trim dead air after recording.
- Export GIF with ScreenToGif's built-in optimizer, or export `.mp4` for a video.

## Before you record

1. Backend stack up: `docker compose -f docker-compose.yml -f docker-compose.services.yml up -d`
2. Web UI up: `cd web && npm run dev`  → http://localhost:5173
3. Run the prep script to clear stale driver state (avoids a leftover "in progress" trip):

   ```powershell
   ./scripts/demo-prep.ps1
   ```

4. Open **two browser windows** side by side (or use one normal + one Incognito window so the
   two logins don't share `localStorage`):
   - **Window A** = Rider
   - **Window B** = Driver

## Shot list (~80s)

| # | Time | Window | Action to show |
|---|------|--------|----------------|
| 1 | 0:00 | A | Landing page (http://localhost:5173) — brand hero. Click **Get started**. |
| 2 | 0:06 | A | Auth page: select **Rider**, register (e.g. `rider1@demo.io`). Lands on rider dashboard. |
| 3 | 0:14 | B | Auth page: select **Driver**, register (e.g. `driver1@demo.io`). Lands on driver dashboard. |
| 4 | 0:22 | B | Driver: click **Go online** → green "You are online and visible to matching." banner. |
| 5 | 0:28 | A | Rider: keep Bengaluru default coords, click **Estimate fare** → fare shows. |
| 6 | 0:34 | A | Rider: click **Request ride** → status flips to `REQUESTED` → `MATCHED` (live polling). |
| 7 | 0:42 | B | Driver: "Active assignment" appears → click **Accept** → **Arrived** → **Start trip**. |
| 8 | 0:56 | A | Rider window updates live at each step (`ACCEPTED` → `ARRIVED` → `IN_PROGRESS`) + notifications. |
| 9 | 1:04 | B | Driver: click **Complete**. |
| 10 | 1:08 | A | Rider: trip `COMPLETED`, **payment** + notification appear. |
| 11 | 1:14 | — | New tab → **Swagger UI** (http://localhost:8080/swagger-ui.html). Pick `trip-service` from the dropdown; expand `POST /api/trips`. |
| 12 | 1:22 | — | New tab → **Jaeger** (http://localhost:16686). Open a recent `POST /api/trips` trace showing gateway → trip-service → pricing-service. |

Tip: rehearse once without recording so step 6→7 timing feels snappy. The polling interval is
~2.5s, so pause a beat after each driver action to let the rider window catch up on camera.

## After recording

1. Save the file as `docs/images/demo.gif` (or `docs/images/demo.mp4`).
2. It's already referenced in the README's **Demo** section — once the file exists it renders automatically.
3. If the GIF is too large, re-export at 12 FPS or trim to the rider↔driver flow only (steps 1–10).
