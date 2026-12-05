# Wayglance

![Wayglance — turn-by-turn navigation on a 0.96 inch OLED](docs/design/wayglance-banner.png)

Turn-by-turn navigation from Android shown on a tiny OLED driven by a NodeMCU (ESP8266), ESP32 later.

## Goal
A clean, watch-style mini map plus key nav info on a small OLED. The Android app plans the route, draws the map frame itself from **OpenStreetMap (OSM)** data at the panel's exact resolution, and sends it to the NodeMCU over WiFi/WebSocket. The NodeMCU never fetches map data.

## How the map gets to the OLED
1. **Pick the area** - a cyan box on the app's map is sized to the panel's real physical size (0.9" diagonal). Whatever ground is inside the box is what the OLED shows; zooming the map changes it. While navigating, the frame follows your GPS fix, even with the phone locked.
2. **Draw the frame** - for 1-bit panels the frame is drawn straight at 128x64 (or 128x32) from OpenMapTiles vector tiles: roads as lines sized by class, the route bold with a clear halo, your position as a ring. No downscaling or dithering, so it stays legible. If vector tiles can't be loaded (or "Dither map" is on in Settings) it falls back to a dithered raster tile render.
3. **Send** - every ~3 s the frame goes out as a WebSocket binary message (raw 1-bit XBM), plus a JSON nav message (turn, distance, road, speed).
4. **Display** - the firmware draws the bitmap with U8g2 and overlays a small turn + distance badge (e.g. `<150m`). With no fresh map it falls back to a text nav screen.

The **OLED view** tile on the map decodes the exact bytes that are sent, so it shows what the panel shows. Drag it anywhere on the map.

## Hardware
- **Board:** NodeMCU (ESP8266). ESP32 later for more headroom.
- **Display (I2C, SDA = D2, SCL = D1, 3V3):**

| Panel | Firmware env | App setting (Settings -> OLED panel) |
|---|---|---|
| 0.96" 128x64 SSD1306 (default) | `nodemcuv2` | 1-bit 128x64 |
| 0.96"/1.3" 128x64 SH1106 | `nodemcuv2_sh1106` | 1-bit 128x64 |
| 0.91" 128x32 SSD1306 strip | `nodemcuv2_128x32` | 1-bit 128x32 |
| 1.5" 128x128 SSD1327 greyscale | `nodemcuv2_ssd1327` | Grey 128x128 |

Not sure which panel you have? Flash the `panelfill` env: the phase that lights the whole screen identifies it. If the default build shows a shifted or noisy image, it is an SH1106.

**Building the device:** parts list, battery wiring, the 3D-printable enclosure and assembly steps are in [`hardware/README.md`](hardware/README.md).

## Architecture
- `android-app/` - Kotlin + Compose app: routing (Nominatim + OSRM), OSMDroid map with the capture box, vector-tile 1-bit renderer, foreground service, WebSocket client. See [`android-app/README.md`](android-app/README.md).
- `firmware/` - PlatformIO firmware for NodeMCU: WiFiManager, WebSocket server on port 81, U8g2 bitmap display, text fallback. Extra envs are diagnostics (`i2cscan`, `paneldiag`, `panelfill`, `mapdemo`, `mapimage`).
- `tools/` - `oled_image.py` to turn an image into a firmware test frame.
- `docs/` - [protocol](docs/protocol.md), [commercial safety](docs/COMMERCIAL_SAFETY.md), [attribution](docs/ATTRIBUTION.md).

## Quick Start
1. **Firmware:** the easiest way is the [browser flasher](https://ammar-ishfaq.github.io/Wayglance/) (desktop Chrome or Edge): plug in the board, pick your panel, click Install. To build it yourself, in `firmware/` run `pio run -e <env> -t upload` with the env for your panel (table above). PlatformIO finds the USB port itself; if it picks the wrong one, add `--upload-port <port>` (e.g. `COM3` on Windows, `/dev/ttyUSB0` on Linux, `/dev/cu.usbserial-XXXX` on macOS).
2. **WiFi setup:** on first boot the board opens the `Wayglance-AP` network. Its password (`wg` + the 6-digit pairing code) is shown on the OLED. Join it, open `192.168.4.1` and enter your WiFi details.
3. **Pairing code:** once on WiFi the OLED shows the board's IP and its pairing code (also printed on the serial monitor at 115200). The code is created once and kept across reboots.
4. **Android app:** download `wayglance.apk` from the [latest release](https://github.com/Ammar-Ishfaq/Wayglance/releases/latest) (or build it from `android-app/`), grant location permission. On the Connect screen tap **Find device on WiFi** (or type the IP), enter the pairing code, and connect. Pick your panel in Settings.
5. **Go:** plan a route on the Map tab, then **Send to OLED** or **Start navigation**. Phone and NodeMCU must be on the same WiFi, and the phone needs internet for tiles and routing.

**Firmware updates over WiFi:** the upload password is the pairing code. Use `wayglance.local`, or the board's IP if `.local` names don't resolve on your network (see `platformio.ini`):

```
# macOS / Linux
PLATFORMIO_UPLOAD_FLAGS="--auth=<pairing code>" pio run -e nodemcuv2_ota -t upload --upload-port wayglance.local

# Windows (PowerShell)
$env:PLATFORMIO_UPLOAD_FLAGS="--auth=<pairing code>"; pio run -e nodemcuv2_ota -t upload --upload-port wayglance.local
```

**Release build:** put your signing details in `android-app/keystore.properties` (format in `app/build.gradle.kts`, ignored by git), then `./gradlew :app:assembleRelease` (`gradlew.bat :app:assembleRelease` on Windows). Without it the release APK is built unsigned.

**Publishing a release:** set `versionName` in `android-app/app/build.gradle.kts`, then push a matching tag (`git tag v1.0.0 && git push origin v1.0.0`). The [release workflow](.github/workflows/release.yml) builds every firmware variant and the signed APK, publishes a GitHub Release, and deploys the browser flasher from [`web/`](web/) to GitHub Pages. It needs the repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.

## Commercial Safety
- **OSM only** - OpenStreetMap data, OSMDroid and OpenMapTiles vector tiles. No Google Maps SDK, tiles, routing or screen capture of Google Maps.
- **ODbL compliant** - see [`docs/COMMERCIAL_SAFETY.md`](docs/COMMERCIAL_SAFETY.md) and [`docs/ATTRIBUTION.md`](docs/ATTRIBUTION.md).
- **Dev endpoints** - the default raster tile, Nominatim and OSRM servers are public demo services, not for production traffic. Configure your own in Settings before shipping.

## Notes
- **Throttle** - frames are sent every ~3 s to keep the ESP8266 stable.
- **Attribution** - "© OpenStreetMap contributors" is shown in the app; vector tiles also need "OpenFreeMap © OpenMapTiles".
- **Switching boards** - moving to ESP32 is mainly a `platformio.ini` platform change.

## License
Copyright (C) 2026 Ammar Ishfaq

This project (Android app, firmware and tools) is licensed under the **GNU General Public License v3.0**. See [`LICENSE`](LICENSE).

The hardware design in [`hardware/`](hardware/) (enclosure CAD, STL files and the wiring guide) is licensed under the **CERN Open Hardware Licence v2, Strongly Reciprocal (CERN-OHL-S-2.0)**, the hardware counterpart of the GPL. See [`hardware/LICENSE`](hardware/LICENSE).

You may use, modify and redistribute it, including commercially, but any distributed copy or derivative (modified app builds, firmware binaries, forks) must be released under GPL-3.0 with its full source code. It cannot be relicensed or shipped as a closed-source product.

Map data is separate: © OpenStreetMap contributors under the ODbL, see [`docs/ATTRIBUTION.md`](docs/ATTRIBUTION.md).

## Communication
See [`docs/protocol.md`](docs/protocol.md) for the JSON + binary bitmap protocol.
