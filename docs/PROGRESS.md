# Progress and next steps

Where the work on `feat/oled-crisp-vector-map` stands, so it can be picked up later.

## UI redesign (paused after step 2)
The app is being restyled to the new Wayglance design system in three steps. Each step is one commit.

| Step | Scope | Status |
|---|---|---|
| 1. Theme | Colours (light/dark), Inter + JetBrains Mono type scale, shapes, brand extras (`WayglanceTheme.colors`), status bar icons follow the app theme | Done |
| 2. Map screen | Edge-to-edge map, route card with WiFi status pill, origin/destination rows, round map controls, capture box brackets and panel tag, bezelled OLED tile, navigation banner, dark map tiles | Done |
| 3. Other screens | Onboarding, Connect, Settings, place search sheet | **Next** |

### Step 3 scope
- **Onboarding:** brand mark and Skip at the top; 3 pages; page dots; Next / Get started.
- **Connect:**
  - Keep the current behaviour: find the board on WiFi, host and port, Connect, Skip.
  - The 6-digit pairing code becomes 6 digit boxes driven by one hidden field (numeric keyboard, paste works).
  - Style the error state to match.
- **Settings:** grouped cards for Appearance, Device, OLED panel, Map servers and About. Keep every existing setting.
- **Place search sheet:**
  - The search field should get focus and open the keyboard when the sheet opens. Today it doesn't.
  - Result cards show the name, with the address on a grey second line.

### Rules for the redesign
- It's a visual pass only. Don't change behaviour, networking or the OLED frame pipeline.
- The board connects over **WiFi** (WebSocket, port 81). Never use Bluetooth wording or icons.
- OLED previews always show the real frame bitmap (`FilterQuality.None`). Never draw grey lines or labels on the frame itself.
- Keep the capture box at the panel's real physical size, centred on the map.
- Keep the attributions visible: "© OpenStreetMap contributors" on the map, and "OpenFreeMap © OpenMapTiles Data from OpenStreetMap" near OLED previews.
- Use theme tokens: `MaterialTheme` roles plus `WayglanceTheme.colors`, `MonoSmall` and `OledBezelShape`. Don't hard-code hex values in screens.
- The design reference export is kept locally only and is not committed.
- After each step, `./gradlew :app:testDebugUnitTest` and `:app:assembleDebug` must pass. Check the changed screens on an emulator in light and dark.

## Map screen changes after step 2
- The OLED tab was removed: the draggable OLED view tile on the map shows the same frame.
- Pick a destination (or origin) on the map: "Choose on map" in the search sheet drops a pin at the map centre; or long-press the map to set the destination. The name is filled in by Nominatim `/reverse`.
- The route card collapses to one line (origin → destination · distance · time) with an animated chevron.
- Map controls fold away behind a toggle in the bottom-right corner; the OLED view tile starts bottom-left.
- Markers: blue dot for you (a heading arrow while navigating), green dot for the start, red flag for the destination.
- New launcher icon: the OLED module with a turn arrow and route, WiFi waves and capture corners.

## Known issues
- **Public demo servers:** the routing server sometimes fails, which shows "Could not calculate a route". Retrying usually works. Failures are logged under the `Routing` logcat tag.
- **Place names:** search results come back in the local script (e.g. Urdu). They display correctly through the system font fallback.
- **Hardware:** first tested on a real NodeMCU with a 0.96" SSD1306 (default `nodemcuv2` build); the app connects over WiFi.

## Accepted for now
- Search (Nominatim), routing (OSRM) and raster map tiles use the free public demo servers. The OLED vector tiles come from OpenFreeMap.
- The phone-to-board link is plain `ws://`, protected only by the pairing code. Encryption is planned for later; an ESP32 is the practical route for `wss://`.

## Later
- **Panel simulator** (e.g. in Settings or from the OLED view tile), to preview panels before buying them:
  - A catalogue of panels with real resolution and size (0.91" 128x32, 0.96"/1.3"/2.42" 128x64, 1.5" 128x128 grey…).
  - A true-size view using the phone's screen density.
  - Colour presets: white, blue, and yellow/blue two-tone.
  - Visible pixel gaps, and a simulate-only mode.
  - Large colour TFTs such as a 3.5" 480x320 would need a colour renderer and an ESP32.
- **Encrypting** the phone-to-board link.

## CI
GitHub Actions runs only on pushes to `main` and on pull requests into `main`. The Android job resolves dependencies with retries first, because Maven Central sometimes refuses GitHub's shared runners.
