# Map Watch

Turn-by-turn navigation data from Android displayed on a tiny OLED (NodeMCU first, ESP32 later). 

## Goal
Display a clean mini map preview (Samsung watch style) + key nav info on a small OLED. The Android app renders its own map from **OpenStreetMap (OSM)**, downscales/dithers to 1-bit, and sends a bitmap to the NodeMCU over WiFi/WebSocket. 

## Commercial Safety
- **OSM Only** - We use OpenStreetMap data and OSMDroid. No Google Maps SDK, tiles, or MediaProjection of Google Maps. 
- **ODbL Compliant** - Follow ODbL requirements. See [`docs/COMMERCIAL_SAFETY.md`](docs/COMMERCIAL_SAFETY.md) and [`docs/ATTRIBUTION.md`](docs/ATTRIBUTION.md)
- **Permissively licensed deps** - Firmware libraries are MIT/BSD. Android deps will be chosen with commercial use in mind. 

## Hardware
- **Board (current):** NodeMCU (ESP8266) - test with what you have first
- **Board (future):** ESP32 Dev Board - smoother updates, easier to expand
- **Display:** 1.3" 128x64 OLED (SSD1306 or SH1106, I2C) recommended. 0.91" 128x32 works only for text/nav, not ideal for full map preview.

## Architecture
- `android-app/` - Kotlin Android app (foreground service, location/routing, OSMDroid map render, dither to 1-bit, WebSocket client). Renders OSM maps locally.
- `firmware/` - PlatformIO firmware for NodeMCU (WiFiManager, WebSocket server on port 81, bitmap display with U8g2, text fallback)
- `docs/` - Protocol, commercial safety, and attribution

## Quick Start
1. **Firmware**: Open `firmware/` in PlatformIO, build and upload to NodeMCU. On first boot it creates `MapWatch-AP` - connect and set WiFi.
2. **Find IP**: Check serial monitor or OLED after connection (shows IP + `WS:81`).
3. **Android App**: Install the custom app, grant location permissions, connect to `ws://<NODEMCU_IP>:81`. The app will render OSM via OSMDroid, generate the 128x64 bitmap, and send it.
4. **Display**: Map preview takes priority when bitmap received; falls back to turn/road/distance/speed if none.

## License
Copyright (C) 2026 Ammar Ishfaq

This project (Android app, firmware and tools) is licensed under the **GNU General Public License v3.0**. See [`LICENSE`](LICENSE).

You may use, modify and redistribute it, including commercially, but any distributed copy or derivative (modified app builds, firmware binaries, forks) must be released under GPL-3.0 with its full source code. It cannot be relicensed or shipped as a closed-source product.

Map data is separate: © OpenStreetMap contributors under the ODbL, see [`docs/ATTRIBUTION.md`](docs/ATTRIBUTION.md).

## Communication
See [`docs/protocol.md`](docs/protocol.md) for JSON + binary bitmap protocol.

## Notes
- **Android renders the map** - All map rendering is done in the Android app from OSM data via OSMDroid. The NodeMCU never fetches map tiles.
- **Throttle updates** - Send on turn change/junction or every ~3-5s to keep ESP8266 stable.
- **Attribution required** - OSM requires attribution. We must display "© OpenStreetMap contributors" in the app (and follow ODbL if redistributing data). See `docs/ATTRIBUTION.md`. 
- **Routing** - Can use OSRM/GraphHopper self-hosted or an OSM-based commercial provider. Do not use Google routing.
- **Switching boards** - Firmware is structured to be portable; moving to ESP32 mainly means changing platform in `platformio.ini` and you get more headroom. 
