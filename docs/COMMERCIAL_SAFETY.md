# Commercial Safety

## Overview
Wayglance is designed for commercial use with OpenStreetMap (OSM). Avoid Google Maps entirely.

## Key Rules
- **Use OSM data only**: Use OSMDroid for map rendering. Do not use Google Maps SDK, Google Static Maps, or capture Google Maps UI.
- **Attribution**: Follow ODbL. You must credit "© OpenStreetMap contributors". See `docs/ATTRIBUTION.md`.
- **Routing**: Use self-hosted OSRM/Valhalla/GraphHopper or OSM-based commercial providers with valid licenses. Do not use Google Directions API.
- **Dependencies**: The project is GPL-3.0, so every dependency must be GPL-3.0 compatible (MIT, BSD, Apache-2.0, LGPL, GPL-3.0 are fine; GPL-2.0-only and proprietary are not). Review licenses before adding deps.
- **MediaProjection**: Do not capture Google Maps via MediaProjection for distribution - this is likely against Google ToS.
- **Branding**: Don't brand as "Google Maps" or imply Google affiliation.

## ODbL Notes (summary)
ODbL allows commercial use, but if you distribute OSM data or derivative databases, you must share-alike and attribute. Rendering maps in-app is generally fine if you follow attribution; consult a lawyer for your specific use case.

## Endpoints (must be replaced before shipping)
The app ships with **DEV-ONLY** defaults pointing at public servers. None of these are licensed for
production or commercial traffic:
- Tiles: `https://tile.openstreetmap.org/{z}/{x}/{y}.png` — OSM tile usage policy forbids heavy/commercial use.
- Geocoding: `https://nominatim.openstreetmap.org` — usage policy forbids heavy/commercial use.
- Routing: `https://router.project-osrm.org` — a demo server, not for production.

The OLED vector tiles come from OpenFreeMap (`https://tiles.openfreemap.org/planet`), which is free,
keyless and allows commercial use with attribution. For high volume, self-host the same
OpenMapTiles data and point `Constants.DEFAULT_VECTOR_TILEJSON_URL` at it.

Configure a compliant replacement in the app (Settings → Endpoints): a licensed tile provider
(MapTiler, Thunderforest, Stadia, …) or your own tile server; a self-hosted Nominatim; and a
self-hosted OSRM (or Valhalla/GraphHopper with an adapter).

## Checklist
- [x] Attribution visible in app (map + Settings)
- [x] No Google Maps code/deps
- [x] Routing uses an OSM-based source (configurable, OSRM-compatible)
- [x] Third-party deps license-reviewed (OSMDroid/OkHttp/Gson/Hilt/Compose — Apache-2.0/MIT; firmware U8g2/ArduinoJson/WebSockets/WiFiManager — BSD/MIT/LGPL), all GPL-3.0 compatible
- [ ] Public dev endpoints replaced with self-hosted / licensed endpoints before release
