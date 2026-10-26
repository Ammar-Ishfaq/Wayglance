# Map Watch Android App

Kotlin + Jetpack Compose UI, Clean Architecture (MVVM + UseCases + Repository), Hilt DI. Uses OSMDroid to render OpenStreetMap, generates a 1-bit 128x64 bitmap, and sends it over WebSocket to NodeMCU.

## Features
- OSM map rendering (OSMDroid) - no Google Maps
- Crop to 128x64, downscale, Floyd–Steinberg (or simple) dithering to 1-bit
- WebSocket client to NodeMCU (ws://IP:81) with binary bitmap frames
- Foreground service for navigation mode
- Connection screen, preview screen, settings
- Commercial-safe (OSM/ODbL, attribution required)

## Setup
1. Open `android-app/` in Android Studio (Giraffe+)
2. Add dependencies via `libs.versions.toml`
3. Run on device with location permissions
4. Enter NodeMCU IP on Connection screen and connect
5. Start navigation/preview - app will send bitmaps

## Attribution
Display "© OpenStreetMap contributors" in-app (About/Settings). See `../docs/ATTRIBUTION.md`.

## Notes
- Keep bitmap updates throttled (3-5s) for NodeMCU stability
- Use raw binary frames when possible (faster than base64)
