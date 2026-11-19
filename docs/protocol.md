# Communication Protocol (Android <-> NodeMCU/ESP32)

Transport: WebSocket over WiFi on port 81. NodeMCU-first implementation. 

**Map Source:** Android app draws the frame from OpenStreetMap data (OpenMapTiles vector tiles, with an OSMDroid raster fallback). Device never fetches map tiles.

## 1) Text Nav (JSON)
Sent as WebSocket text frames for fallback/simple UI.

```json
{
  "type": "nav",
  "road": "Main St",
  "turn": "left|right|straight|slight_left|slight_right|uturn|exit|arrive|none",
  "dist_m": 150,
  "dist_text": "150 m",
  "speed_kmh": 52.0,
  "heading": 87,
  "eta_min": 12,
  "next_road": "Next Ave",
  "instruction": "Turn left onto Main St",
  "weather": {
    "temp_c": 24.0,
    "cond": "clear|cloud|rain|fog|snow"
  },
  "compass": "NE",
  "ts": 1729954708
}
```

## 2) Map Bitmap (Binary) - Recommended for "preview" look
Send as WebSocket binary frame. Android draws the map at the panel's exact size as 1-bit and sends the bitmap.

> **Implementation note:** the Android app currently sends **Option A** (raw 1024-byte XBM for 128×64,
> 512 bytes for the 0.91" 128×32 panel). The frame is drawn directly at panel resolution from
> OpenMapTiles vector tiles (roads + route + position), falling back to a dithered raster tile render
> when vector tiles are unavailable or "Dither map" is on.

### Option A: Raw 1-bit XBM bytes (efficient)
Send exactly `(width*height)/8` bytes: 1024 for 128x64, 512 for the 0.91" 128x32.

> Byte layout: LSB-first, row-major. Pixel (x, y) sets bit `x % 8` of byte `y*16 + x/8`,
> where bit value 1 = pixel on. This is exactly what `u8g2.drawXBM(0,0,128,64,...)` expects.

### Option B: Header + raw bytes (more flexible)
```
[0] = 'M' (0x4D)
[1..2] = width big-endian
[3..4] = height big-endian
[5 .. 5+size-1] = raw 1-bit XBM bytes
```

## 3) Greyscale Frame (Binary) - 128x128, 4 bits per pixel
For a 4-bit greyscale panel (SSD1327). 16 real shades, so **no dithering is needed** and the whole
map is shown faithfully.

```
[0] = 'G' (0x47)
[1..2] = width big-endian  (128 => 0x00 0x80)
[3..4] = height big-endian (128 => 0x00 0x80)
[5]    = bits per pixel (4)
[6 .. ] = width*height/2 raw 4bpp bytes (8192 for 128x128)
```

Byte layout matches the SSD1327 GRAM: row-major, two pixels per byte, **high nibble = left (even x)**
pixel, values 0..15. Raw 8192-byte payloads without the header are also accepted.

The panel setting in the app (Settings → OLED panel) selects between this and the 1-bit frame.

## Pairing and Control Messages
The device creates a random 6-digit pairing code on first boot (kept in flash) and shows it on the
panel. Until a client's `hello` carries that code, the device ignores its frames and nav messages.

- App to device, first message after connecting: `{"type":"hello","device":"android","ver":2,"key":"123456"}`
- Device to app, code accepted: `{"type":"ack","status":"ok"}`
- Device to app, wrong code: `{"type":"ack","status":"unauthorized"}`, then the device closes the socket
- Device to app, locked out: `{"type":"ack","status":"locked"}`, then the device closes the socket. After
  5 wrong codes (from the app or OTA, counted together) every attempt is refused for 60 s without
  checking the code, and OTA is not serviced during that time.
- To clear map and show text: `{"type":"clear_map"}`
- Keepalive via WebSocket ping/pong

## Discovery and Updates
- The device announces itself over mDNS as `wayglance.local` with a `_wayglance._tcp` service on
  port 81. The app's **Find device on WiFi** button browses for it.
- Firmware can be updated over WiFi (ArduinoOTA, hostname `wayglance`); the OTA password is the
  pairing code.
- The first-boot setup network `Wayglance-AP` uses the password `wg` + pairing code, shown on the
  panel while setup is open.

## Security Notes
The link is plain `ws://` on the local network (an ESP8266 can't reasonably terminate TLS), so the
pairing code is what stops other devices on the same WiFi from driving the display. It is a LAN
convenience lock, not strong authentication: use a trusted WiFi network.

## Notes
- **Android renders from OSM** - All rendering/dithering happens in-app. No tile proxying on device.
- **Throttle** - Send on turn change/junction or every 3-5s on ESP8266.
- **Display** - 1-bit 128x64 SSD1306/SH1106 and 128x32 SSD1306 (crisp vector linework), or
  128x128 4-bit greyscale SSD1327 (I2C, address 0x3C). The firmware build env must match the panel.
- **Nav badge** - while a map is shown, the 1-bit firmware overlays the turn + distance from the
  latest `nav` message in the bottom-left corner.
- **Frame cost** - An 8192-byte grey frame over 400 kHz I2C takes ~200 ms, so ~4-5 fps is the
  panel limit; the app sends every few seconds.
- **Commercial safe** - No Google Maps data in this protocol.

