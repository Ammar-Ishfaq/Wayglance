# Wayglance Android App

Kotlin + Jetpack Compose, Clean-ish architecture (MVVM + UseCases + Repository), Hilt DI.
Plans routes on an OSMDroid map, draws a frame at the OLED's own resolution, and pushes it over
**WebSocket** to a NodeMCU, which draws it on the panel.

## Features
- **Route planning** - search a place for start and end (or use your current location as the
  start); the route is drawn on the map. **Start navigation** adds a turn banner, camera follow
  and live distance/ETA.
- **Capture box** - a cyan box on the map, sized to the panel's physical size, marks exactly what
  the OLED shows. Zooming the map changes the OLED view; while navigating the frame follows GPS.
- **Crisp 1-bit frames** - `OledFrameProducer` draws mono frames straight at 128x64 / 128x32 from
  OpenMapTiles vector tiles (`VectorTileSource` -> `Mvt` decoder -> `VectorFrameRenderer`): roads by
  class, haloed route, position ring. Falls back to the raster pipeline (headless OSMDroid render ->
  contrast stretch -> ordered/Floyd-Steinberg dither) if tiles fail or "Dither map" is on.
  Greyscale panels use the raster pipeline with 16 shades.
- **OLED tab** - decodes the exact bytes sent to the device, so it shows what the panel shows.
- **Foreground service** (`WayglanceService`) keeps sending map + nav frames while the app is in the
  background (foregroundServiceType = location).
- **Dark / light theme**, splash screen and first-run intro.
- **Commercial-safe** - OSM only, no Google Maps SDK/tiles/MediaProjection, configurable endpoints,
  visible attribution.

## Endpoints (commercial safety)
Out of the box the app points at the **public** OpenStreetMap tile server, **public** Nominatim and
the **public** OSRM demo server. These are **DEV-ONLY** and are **not licensed for production or
commercial traffic**. Before shipping, open **Settings -> Endpoints** and configure:

- a **tile URL template** from a licensed or self-hosted provider (e.g. MapTiler, Thunderforest,
  Stadia, or your own tile server) plus its required attribution,
- a **self-hosted or licensed geocoding** base URL (Nominatim-compatible),
- a **self-hosted or licensed routing** base URL (OSRM-compatible; Valhalla/GraphHopper need an
  adapter).

Vector tiles come from OpenFreeMap (`Constants.DEFAULT_VECTOR_TILEJSON_URL`), which is free, needs no
key and allows commercial use.

See [`../docs/COMMERCIAL_SAFETY.md`](../docs/COMMERCIAL_SAFETY.md).

## Setup
Commands below use `./gradlew` (macOS/Linux). On Windows use `gradlew.bat` instead.

1. Open `android-app/` in Android Studio (or run `./gradlew assembleDebug`).
2. Run on a device with location permission and internet.
3. Flash the firmware in `../firmware/` with the env for your panel and note the NodeMCU IP shown
   on the OLED/serial.
4. App -> Connect screen: tap **Find device on WiFi** (mDNS) or type the IP, enter the 6-digit
   pairing code shown on the OLED, tap **Connect** (or **Skip**). The device rejects clients
   without the right code; the service reconnects with exponential backoff (1 s up to 15 s).
5. Settings -> OLED panel: pick the panel you flashed for (128x64, 128x32 or grey 128x128).
6. Map tab: set From / To, then **Send to OLED** or **Start navigation**.

## Release build
`./gradlew :app:assembleRelease` builds with R8 code and resource shrinking. Signing comes from
`android-app/keystore.properties` (ignored by git; format documented in `app/build.gradle.kts`).
Keep the generated `app/build/outputs/mapping/release/mapping.txt` to decode crash reports.

## Tests
`./gradlew :app:testDebugUnitTest`
- `OledBitmapEncoderTest`, `OledGreyEncoderTest` - XBM / 4bpp packing matches the firmware.
- `MvtDecoderTest`, `VectorFrameRendererTest` - vector tile decoding and 1-bit rendering against
  real tiles, including overzoom and the 128x32 strip.
- `CaptureViewportTest` - the OLED shows the same ground as the on-screen box, and follows GPS
  while navigating.

## Debugging
Logcat tags: `OledFrame` (`vector frame z=... tiles=...` when the vector path is used),
`VectorTiles` (tile fetch failures -> raster fallback), `OledRender` (raster path).

## Attribution
"© OpenStreetMap contributors" is shown on the map and in Settings. See `../docs/ATTRIBUTION.md`.

## Notes
- Frame updates are throttled (`Constants.MAP_UPDATE_THROTTLE_MS`, 3 s) for ESP8266 stability.
- Mono frames are sent as raw XBM (protocol Option A: 1024 bytes for 128x64, 512 for 128x32);
  grey frames use the `'G'` header. See `../docs/protocol.md`.
