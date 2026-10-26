# Commercial Safety

## Overview
Map Watch is designed for commercial use with OpenStreetMap (OSM). Avoid Google Maps entirely.

## Key Rules
- **Use OSM data only**: Use OSMDroid for map rendering. Do not use Google Maps SDK, Google Static Maps, or capture Google Maps UI.
- **Attribution**: Follow ODbL. You must credit "© OpenStreetMap contributors". See `docs/ATTRIBUTION.md`.
- **Routing**: Use self-hosted OSRM/Valhalla/GraphHopper or OSM-based commercial providers with valid licenses. Do not use Google Directions API.
- **Dependencies**: Use permissively licensed libraries (MIT/Apache/BSD). Review licenses before adding deps.
- **MediaProjection**: Do not capture Google Maps via MediaProjection for distribution - this is likely against Google ToS.
- **Branding**: Don't brand as "Google Maps" or imply Google affiliation.

## ODbL Notes (summary)
ODbL allows commercial use, but if you distribute OSM data or derivative databases, you must share-alike and attribute. Rendering maps in-app is generally fine if you follow attribution; consult a lawyer for your specific use case.

## Checklist
- [ ] Attribution visible in app
- [ ] No Google Maps code/deps
- [ ] Routing uses OSM-based source
- [ ] All third-party deps license-reviewed
