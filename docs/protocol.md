# Communication Protocol (Android <-> NodeMCU/ESP32)

Transport: WebSocket over WiFi on port 81. NodeMCU-first implementation. 

**Map Source:** Android app renders from OpenStreetMap via OSMDroid. Device never fetches map tiles.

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
Send as WebSocket binary frame. Android renders OSM (OSMDroid) cropped to OLED size, dithers to 1-bit, sends bitmap.

> **Implementation note:** the Android app currently sends **Option A** (raw 1024-byte XBM for 128×64).

### Option A: Raw 1-bit XBM bytes (efficient)
Send exactly `(128*64)/8 = 1024` bytes for 128x64.

> Byte layout: LSB-first, row-major. Pixel (x, y) sets bit `x % 8` of byte `y*16 + x/8`,
> where bit value 1 = pixel on. This is exactly what `u8g2.drawXBM(0,0,128,64,...)` expects.

### Option B: Header + raw bytes (more flexible)
```
[0] = 'M' (0x4D)
[1..2] = width big-endian
[3..4] = height big-endian
[5 .. 5+size-1] = raw 1-bit XBM bytes
```

## Control Messages
- From app to device: `{"type":"hello","device":"android","ver":1}`
- From device to app: `{"type":"ack","status":"ok"}` 
- To clear map and show text: `{"type":"clear_map"}`
- Keepalive via WebSocket ping/pong

## Notes
- **Android renders from OSM** - All rendering/dithering happens in-app. No tile proxying on device.
- **Throttle** - Send on turn change/junction or every 3-5s on ESP8266.
- **Display** - 128x64 SSD1306/SH1106 recommended.
- **Commercial safe** - No Google Maps data in this protocol.

