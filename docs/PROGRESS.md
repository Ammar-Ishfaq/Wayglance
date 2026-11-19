# Progress and next steps

Where the project stands on `main`, so work can be picked up later.

## Done

### App
- **UI redesign (all three steps).** The whole app uses the Wayglance design system: theme (colours, Inter + JetBrains Mono, shapes), the edge-to-edge map screen, and the restyled Onboarding, Connect, Settings and place search screens.
  - Connect: the pairing code is 6 digit boxes driven by one hidden field (numeric keyboard, paste works); errors show in a tinted box.
  - Settings: grouped cards for Appearance, Device, OLED panel, Map servers and About (with the app version).
  - Place search: the field takes focus and opens the keyboard when the sheet opens; results show the name with the address on a grey second line.
- **Map screen:** pick places on the map (search sheet "Choose on map", or long-press for the destination; names from Nominatim `/reverse`), collapsible route card, fold-away map controls, draggable OLED view tile, heading arrow while navigating.
- **Navigation:** reroutes after 6 s more than 40 m off the route (15 s cooldown), and ends with "You have arrived" within 25 m of the destination. Runs in the foreground service, so it works with the screen off.
- **No Google Play Services.** Location comes from the platform `LocationManager` (`data/location/DeviceLocation.kt`): GPS first, the network provider only until GPS has a fix. The app runs on phones without Google services and can be built for F-Droid.

### Firmware
- Pairing code protects the WebSocket, OTA updates and the setup AP.
- **Brute-force lockout:** after 5 wrong codes (app or OTA, counted together) every attempt is refused for 60 s and OTA isn't serviced. The app shows "Too many wrong codes. Wait a minute and try again".

### Hardware
- 3D-printable enclosure: one case and two lids (strap, action-cam mount), with a FreeCAD assembly check that places every part and reports collisions. See [`hardware/README.md`](../hardware/README.md) for parts, wiring, printing and assembly.
- Licensed CERN-OHL-S-2.0 ([`hardware/LICENSE`](../hardware/LICENSE)); app and firmware stay GPL-3.0.

### Repo
- Build instructions work on Windows, macOS and Linux.
- Local AI assistant notes (`.commandcode/`) are no longer tracked.

## Next
1. **Test on a real phone and board:** the redesigned screens in light and dark, location while navigating (new location code), and the pairing lockout (5 wrong codes).
2. **Measure the enclosure parts before printing:** 18650 holder height (≤ 20.5 mm), TP4056 length (≤ 28 mm), and the OLED's top edge to the top of its pixels (window may need `WIN_OFFSET_Y` raised by ~2 mm).
3. **F-Droid release:**
   - Add `fastlane/metadata/android/en-US/` (title, short and full description, changelog, screenshots from `android-app/screenshots/`).
   - Tag `v1.0.0` once the above is tested.
4. **Nice to have:** screenshots in the main README, `CONTRIBUTING.md` and issue templates, refresh `docs/design/DESIGN_BRIEF.md` (it still shows the removed OLED tab).

## Rules for UI work
- The board connects over **WiFi** (WebSocket, port 81). Never use Bluetooth wording or icons.
- OLED previews always show the real frame bitmap (`FilterQuality.None`). Never draw grey lines or labels on the frame itself.
- Keep the capture box at the panel's real physical size, centred on the map.
- Keep the attributions visible: "© OpenStreetMap contributors" on the map, and "OpenFreeMap © OpenMapTiles Data from OpenStreetMap" near OLED previews.
- Use theme tokens: `MaterialTheme` roles plus `WayglanceTheme.colors`, `MonoSmall` and `OledBezelShape`. Shared form parts (`PairingCodeField`, `SectionCard`, `SettingRow`, `FieldLabel`, `ErrorNote`) are in `ui/components/FormParts.kt`. Don't hard-code hex values in screens.
- The design reference export is kept locally only and is not committed.
- After each change, `./gradlew :app:testDebugUnitTest` and `:app:assembleDebug` must pass. Check changed screens on a device in light and dark.

## Known issues
- **Public demo servers:** the routing server sometimes fails, which shows "Could not calculate a route". Retrying usually works. Failures are logged under the `Routing` logcat tag.
- **Place names:** search results come back in the local script (e.g. Urdu). They display correctly through the system font fallback.
- **Emulator cold start:** right after a fresh emulator boot the app can hit "isn't responding" while the system is still busy. Wait for the emulator to settle; not seen on a warmed-up device.

## Accepted for now
- Search (Nominatim), routing (OSRM) and raster map tiles use the free public demo servers. The OLED vector tiles come from OpenFreeMap.
- The phone-to-board link is plain `ws://`, protected only by the pairing code (now with a lockout). Encryption is planned for later; an ESP32 is the practical route for `wss://`.

## Later
- **Panel simulator** (e.g. in Settings or from the OLED view tile), to preview panels before buying them:
  - A catalogue of panels with real resolution and size (0.91" 128x32, 0.96"/1.3"/2.42" 128x64, 1.5" 128x128 grey…).
  - A true-size view using the phone's screen density.
  - Colour presets: white, blue, and yellow/blue two-tone.
  - Visible pixel gaps, and a simulate-only mode.
  - Large colour TFTs such as a 3.5" 480x320 would need a colour renderer and an ESP32.
- **Battery level** from the board (resistor divider into A0), shown in the app.
- **Encrypting** the phone-to-board link.

## CI
GitHub Actions runs only on pushes to `main` and on pull requests into `main`. The Android job resolves dependencies with retries first, because Maven Central sometimes refuses GitHub's shared runners. The firmware job builds every panel variant.
