# Wayglance: Design Brief

## What Wayglance is
Wayglance puts turn-by-turn navigation on a tiny screen you can glance at: a 0.96" OLED driven by a
small WiFi board (NodeMCU). It's meant to be worn or mounted, for example on a bike, a wrist or a dashboard.

There are two parts:
- **The Android app** (the part to design). You plan a route on an OpenStreetMap map, and the app
  draws a small map for the OLED and sends it to the board over WiFi.
- **The OLED device.** A 128x64 pixel, 1-bit (on/off) screen. It shows a mini map with your route
  and a small turn arrow plus distance. Its screens are text and pixel art, not app UI.

The project is open source (GPL-3.0) and uses OpenStreetMap only. It has no Google Maps.

## Who uses it
- Makers and cyclists who build the device themselves.
- They are comfortable with some setup, like flashing a board and joining WiFi, but they want the
  app to feel like a finished product.
- The phone is usually in a pocket or on a mount once navigation starts.
- Most time in the app goes into choosing a destination and pairing the board.

## Screens in the app today
Screenshots from the current build are in [`screens/`](screens/).

1. **Splash and onboarding** (3 pages): plan a route, see it on the OLED, connect the board.
2. **Connect to device.**
   - Find the board on WiFi, or type its address.
   - Enter the 6-digit pairing code shown on the OLED.
   - Connect, or skip for now.
3. **Map** (main tab), with these elements:
   - **Route card:** where you start (your location), where you're going, and the "Set route" /
     "Navigate" and "Show on OLED" buttons.
   - **Capture box:** a cyan box at the centre of the map, drawn at the OLED's real physical size.
     Whatever is inside it is what the OLED shows, so zooming the map changes the OLED view.
   - **Map controls:** zoom in/out, reset zoom, my location.
   - **OLED view:** a live preview of the frame being sent, in the bottom-right corner.
   - **Navigation mode:** the route card is replaced by a turn banner (arrow, distance, instruction,
     remaining distance/ETA, Stop).
4. **OLED tab:** a large view of the exact 128x64 frame on the panel, connection status and a
   "Render preview now" button.
5. **Settings:**
   - Theme.
   - Device address and pairing code.
   - OLED panel type (1-bit 128x64, 1-bit 128x32, Grey 128x128).
   - Map rendering options.
   - Map server addresses.
   - Attribution.

Other states to cover:
- **Place search:** a bottom sheet with a search box and results.
- **Connection state:** Offline / Connecting / Connected, shown in the top bar.
- **Errors:** wrong pairing code, no internet, route not found.

## What we'd like from you
1. **App UI pass** for all five screens above, plus navigation mode, place search, and the empty,
   loading and error states.
   - Light and dark themes.
   - Phone portrait first.
   - It should feel calm and map-first. The map is the hero and the controls shouldn't hide it.
2. **App icon and a simple wordmark** for "Wayglance". A launcher icon is needed (adaptive icon:
   foreground plus background layers).
3. **OLED screens.** Pixel layouts for the device, each at 128x64 and 1-bit. If possible, also a
   variant for the 128x32 strip.
   - **Boot / logo.**
   - **WiFi setup:** network name `Wayglance-AP` and its password.
   - **Waiting for phone:** IP address and 6-digit pairing code.
   - **Map overlay badge:** a turn arrow plus distance, drawn on top of the live map in a corner
     (today it's `<150m` in a 6x10 font, bottom-left).
   - **Text navigation fallback**, used when no map has arrived: speed, heading, distance, turn
     and road name.
   - **Turn arrow set:** left, right, straight, slight left/right, U-turn, roundabout exit, arrive.
     Ideal sizes are 16x16 and 24x24.

## Constraints
- **Built with Jetpack Compose and Material 3.** A Material-based design is cheapest to build:
  colour roles, type scale and shape tokens map directly. Custom components are fine where they
  earn it.
- **The map is OpenStreetMap raster tiles.** We can't restyle the map itself in the app, so the UI
  colours must sit well on top of a busy, light map.
- **The capture box must stay at the panel's real size and stay centred.** It's how the user knows
  what the OLED will show.
- **OLED art is 1-bit.** Each pixel is either on or off, with no grey and no anti-aliasing, at 128x64.
  - Text is around 6x10 px per character.
  - Please send OLED artwork as 1-bit PNGs at exact pixel size, and fonts as named U8g2 fonts if you
    have a preference.
- **Attribution must stay visible.**
  - On the map: "© OpenStreetMap contributors".
  - Near the OLED preview: "OpenFreeMap © OpenMapTiles Data from OpenStreetMap".
  - Both are licence requirements.
- **Accessibility:**
  - Touch targets of 48dp or more.
  - Text contrast WCAG AA.
  - Readable with large system font sizes.
  - Usable one-handed.

## Deliverables we can use directly
- A Figma file, or similar, with screens for light and dark themes.
- Colour palette as Material 3 colour roles (primary, secondary, surface…) for light and dark.
- Type scale, if it differs from Material defaults.
- Icons as SVG (the app uses Material icons today, so substitutes are easy).
- App icon: a 512x512 PNG plus foreground/background layers as SVG.
- OLED artwork as 1-bit PNGs at exact size.
