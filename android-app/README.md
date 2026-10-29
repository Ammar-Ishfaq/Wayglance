# Wayglance Android App

Kotlin + Jetpack Compose, Clean-ish architecture (MVVM + UseCases + Repository), Hilt DI.
Renders OpenStreetMap via OSMDroid, dithers the map to a **128×64 1-bit** frame, and pushes it
over **WebSocket** to a NodeMCU, which draws it on an SSD1306/SH1106 OLED.

## Features
- **Dark / light theme** with an in-app **System / Light / Dark** toggle (persisted).
- **Start + end selection** — search a place for either endpoint, or use your current location as
  the start; the route is drawn on the on-screen OSM map.
- **OLED preview pipeline** — a headless OSMDroid render → luminance → auto-levels → optional
  invert → Floyd–Steinberg dither → LSB-first XBM packing → WebSocket binary frame.
- **Foreground service** keeps sending map + nav frames while the app is in the background
  (foregroundServiceType = location).
- **Commercial-safe** — OSM only, no Google Maps SDK/tiles/MediaProjection, configurable endpoints,
  visible attribution.

## Endpoints (commercial safety)
Out of the box the app points at the **public** OpenStreetMap tile server, **public** Nominatim and
the **public** OSRM demo server. These are **DEV-ONLY** and are **not licensed for production or
commercial traffic**. Before shipping, open **Settings → Endpoints** and configure:

- a **tile URL template** from a licensed or self-hosted provider (e.g. MapTiler, Thunderforest,
  Stadia, or your own tile server) plus its required attribution,
- a **self-hosted or licensed geocoding** base URL (Nominatim-compatible),
- a **self-hosted or licensed routing** base URL (OSRM-compatible; Valhalla/GraphHopper need an
  adapter).

See [`../docs/COMMERCIAL_SAFETY.md`](../docs/COMMERCIAL_SAFETY.md).

## Setup
1. Open `android-app/` in Android Studio (or run `./gradlew assembleDebug`).
2. Run on a device with location permission.
3. Flash the firmware in `../firmware/`, note the NodeMCU IP shown on the OLED/serial.
4. App → Connect screen: enter the IP, tap **Connect** (or **Skip**).
5. Map tab: set From / To, then **Send to OLED** (starts the foreground service and streams the
   map preview + nav text to the device).

## Tests
`./gradlew :app:testDebugUnitTest` — `OledBitmapEncoderTest` proves the 1-bit XBM packing matches
what U8g2 `drawXBM` expects (size 1024, LSB-first, invert behaviour).

## Attribution
"© OpenStreetMap contributors" is shown on the map and in Settings. See `../docs/ATTRIBUTION.md`.

## Notes
- Bitmap updates are throttled (`Constants.MAP_UPDATE_THROTTLE_MS`, 3 s) for ESP8266 stability.
- Frames are sent as raw 1024-byte XBM (protocol Option A); the firmware also accepts Option B.
