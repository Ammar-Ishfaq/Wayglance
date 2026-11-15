// Temporary diagnostic: draws a sample map on the panel with no Android app, WiFi or WebSocket
// involved, so the render quality can be judged on the real hardware.
//
// Every supported 128x64 controller is tried in turn, so the phase that shows a crisp map also
// identifies the fitted panel. Each controller is drawn twice from the *same* map geometry:
//
//   SCHEMATIC - linework drawn straight at panel resolution. No downscale, no dithering.
//   DITHERED  - the geometry is averaged down and 1-bit dithered, which is what the Android app
//               sends today.
//
// Same streets, same route, so the two renderings can be compared directly.
//
// Flash with:
//   pio run -e mapdemo -t upload --upload-port /dev/cu.usbserial-0001
// then open the serial monitor at 115200. The panel shows ~6 s per phase.

#include <Arduino.h>
#include <U8g2lib.h>

static const int W = 128;

// ---------------------------------------------------------------------------------------------
// The sample scene, in "scene space" of 128x64. Both renderings read this same geometry, so a
// difference on the panel is a difference in rendering and nothing else.
// ---------------------------------------------------------------------------------------------
static const int PAPER_G = 235;
static const int PARK_G = 215;
static const int POND_G = 200;

struct Seg {
  float x0, y0, x1, y1;
  float halfW;
  uint8_t gray;  // 0 = darkest, 255 = paper
};

// Roads, keyed by class. The class drives both the grey level (dithered phase) and the stroke
// width (schematic phase), so the street hierarchy survives in either rendering.
static const Seg ROADS[] = {
    // arterial
    {0, 42, 128, 42, 2.0f, 80},
    // diagonal highway
    {0, 58, 52, 14, 1.6f, 92},
    // secondaries
    {34, 14, 34, 64, 1.2f, 120},
    {88, 14, 88, 64, 1.2f, 120},
    {0, 18, 128, 18, 1.2f, 120},
    // residential streets
    {0, 26, 128, 26, 0.6f, 155},
    {66, 54, 128, 54, 0.6f, 155},
    {55, 18, 55, 64, 0.6f, 155},
    {70, 18, 70, 64, 0.6f, 155},
};

// The route, deliberately the darkest element so it dominates either rendering.
static const Seg ROUTE[] = {
    {34, 60, 34, 42, 1.8f, 20},
    {34, 42, 88, 42, 1.8f, 20},
    {88, 42, 88, 22, 1.8f, 20},
};

static bool inPark(float x, float y) {
  return x >= 36.0f && x <= 58.0f && y >= 46.0f && y <= 62.0f;
}

static bool inPond(float x, float y) {
  const float dx = x - 104.0f;
  const float dy = y - 53.0f;
  return dx * dx + dy * dy <= 8.0f * 8.0f;
}

/** Squared distance from a point to a segment, so no sqrt is needed in the inner loop. */
static float segDist2(float px, float py, float x0, float y0, float x1, float y1) {
  const float dx = x1 - x0;
  const float dy = y1 - y0;
  const float len2 = dx * dx + dy * dy;
  float t = len2 > 0.0f ? ((px - x0) * dx + (py - y0) * dy) / len2 : 0.0f;
  if (t < 0.0f) t = 0.0f;
  if (t > 1.0f) t = 1.0f;
  const float ex = px - (x0 + t * dx);
  const float ey = py - (y0 + t * dy);
  return ex * ex + ey * ey;
}

static inline bool covers(const Seg &s, float x, float y) {
  return segDist2(x, y, s.x0, s.y0, s.x1, s.y1) <= s.halfW * s.halfW;
}

static bool isRoad(float x, float y) {
  for (const Seg &s : ROADS) {
    if (covers(s, x, y)) return true;
  }
  return false;
}

// ---------------------------------------------------------------------------------------------
// 8x8 Bayer matrix, values 0..63.
// ---------------------------------------------------------------------------------------------
static const uint8_t BAYER8[8][8] = {
    {0, 32, 8, 40, 2, 34, 10, 42},
    {48, 16, 56, 24, 50, 18, 58, 26},
    {12, 44, 4, 36, 14, 46, 6, 38},
    {60, 28, 52, 20, 62, 30, 54, 22},
    {3, 35, 11, 43, 1, 33, 9, 41},
    {51, 19, 59, 27, 49, 17, 57, 25},
    {15, 47, 7, 39, 13, 45, 5, 37},
    {63, 31, 55, 23, 61, 29, 53, 21},
};

/** U8g2 takes unsigned coordinates, so anything off-panel must be skipped, not passed through. */
static inline bool onPanel(int x, int y, uint8_t h) {
  return x >= 0 && x < W && y >= 0 && y < (int)h;
}

/** Draws a line of the given half-thickness (a square brush, which is plenty at this size). */
static void thickLine(U8G2 &u, int x0, int y0, int x1, int y1, int halfT, uint8_t h) {
  for (int oy = -halfT; oy <= halfT; ++oy) {
    for (int ox = -halfT; ox <= halfT; ++ox) {
      const int ax = x0 + ox, ay = y0 + oy, bx = x1 + ox, by = y1 + oy;
      if (!onPanel(ax, ay, h) || !onPanel(bx, by, h)) continue;
      u.drawLine(ax, ay, bx, by);
    }
  }
}

// ---------------------------------------------------------------------------------------------
// SCHEMATIC: every feature drawn at the panel's own resolution. No averaging, no dithering, so
// a residential street stays a clean 1 px line and the route stays the boldest thing on screen.
// ---------------------------------------------------------------------------------------------
static void drawSchematic(U8G2 &u, uint8_t offsetY, uint8_t h, bool withHeader) {
  u.clearBuffer();

  int lit = 0;
  for (int y = 0; y < h; ++y) {
    for (int x = 0; x < W; ++x) {
      // Sample the scene at the pixel centre. The route is left out here: it is stroked below
      // with a casing so it reads clearly over the streets it follows.
      if (isRoad(x + 0.5f, y + offsetY + 0.5f)) {
        u.drawPixel(x, y);
        lit++;
      }
    }
  }

  // Route: a black casing first, then the bright line on top.
  u.setDrawColor(0);
  for (const Seg &s : ROUTE) {
    thickLine(u, (int)s.x0, (int)s.y0 - offsetY, (int)s.x1, (int)s.y1 - offsetY, 2, h);
  }
  u.setDrawColor(1);
  for (const Seg &s : ROUTE) {
    thickLine(u, (int)s.x0, (int)s.y0 - offsetY, (int)s.x1, (int)s.y1 - offsetY, 1, h);
    lit += 3;
  }

  // Destination pin and current position.
  if (onPanel(88, 22 - offsetY, h)) u.drawDisc(88, 22 - offsetY, 2);
  if (onPanel(34, 60 - offsetY, h)) u.drawDisc(34, 60 - offsetY, 2);
  if (onPanel(34, 59 - offsetY, h)) u.drawPixel(34, 59 - offsetY);

  if (withHeader) {
    u.setDrawColor(0);
    u.drawBox(0, 0, W, 13);
    u.setDrawColor(1);
    u.setFont(u8g2_font_6x10_tf);
    u.drawStr(3, 10, "200 m   Turn right");
  }

  u.setDrawColor(1);
  u.sendBuffer();
  Serial.printf("  schematic lit ratio %.3f\n", (float)lit / (float)(W * h));
}

// ---------------------------------------------------------------------------------------------
// DITHERED: reproduces today's app pipeline. A detailed scene is rasterised at higher resolution,
// averaged down to the panel, inverted for the dark OLED, then 1-bit dithered. Thin streets
// average away and everything left becomes a dot pattern.
//
// The high-resolution scene is generated two rows at a time rather than stored whole: a full
// 2x buffer would be 32 KB, which does not leave room for the U8g2 framebuffers on an ESP8266.
// ---------------------------------------------------------------------------------------------
static const int HR_W = W * 2;
static uint8_t rowBuf[2][HR_W];

/** Paints a segment into rowBuf, skipping it entirely when this row does not intersect it. */
static void paintSegRows(const Seg &s, int py) {
  const float pad = s.halfW + 1.0f;
  const float minY = (s.y0 < s.y1 ? s.y0 : s.y1) - pad;
  const float maxY = (s.y0 > s.y1 ? s.y0 : s.y1) + pad;
  if (py < minY || py > maxY) return;

  int minX = (int)((s.x0 < s.x1 ? s.x0 : s.x1) - pad);
  int maxX = (int)((s.x0 > s.x1 ? s.x0 : s.x1) + pad);
  if (minX < 0) minX = 0;
  if (maxX > HR_W - 1) maxX = HR_W - 1;

  for (int r = 0; r < 2; ++r) {
    const float sy = py + (r + 0.5f) / 2.0f;
    for (int x = minX; x <= maxX; ++x) {
      const float sx = (x + 0.5f) / 2.0f;
      if (covers(s, sx, sy) && s.gray < rowBuf[r][x]) rowBuf[r][x] = s.gray;
    }
  }
}

/** Fills rowBuf with two high-resolution scene rows for panel row `py` (already offset). */
static void buildRows(int py) {
  for (int r = 0; r < 2; ++r) {
    const float sy = py + (r + 0.5f) / 2.0f;
    for (int x = 0; x < HR_W; ++x) {
      const float sx = (x + 0.5f) / 2.0f;
      int g = PAPER_G;
      if (inPark(sx, sy)) g = PARK_G;
      if (inPond(sx, sy)) g = POND_G;
      rowBuf[r][x] = (uint8_t)g;
    }
  }

  for (const Seg &s : ROADS) paintSegRows(s, py);
  for (const Seg &s : ROUTE) paintSegRows(s, py);
}

static void drawDithered(U8G2 &u, uint8_t offsetY, uint8_t h) {
  u.clearBuffer();

  int lit = 0;
  for (int y = 0; y < h; ++y) {
    buildRows((int)offsetY + y);
    for (int x = 0; x < W; ++x) {
      const int acc = rowBuf[0][x * 2] + rowBuf[0][x * 2 + 1]
                    + rowBuf[1][x * 2] + rowBuf[1][x * 2 + 1];
      const int ink = 255 - acc / 4;  // invert for the dark OLED
      const int threshold = ((int)BAYER8[y & 7][x & 7] * 255) / 64;
      if (ink > threshold) {
        u.drawPixel(x, y);
        lit++;
      }
    }
    yield();
  }

  u.sendBuffer();
  Serial.printf("  dithered lit ratio %.3f\n", (float)lit / (float)(W * h));
}

// ---------------------------------------------------------------------------------------------
// Drivers. One per controller the project supports, so the phase that draws correctly also
// identifies the fitted panel.
// ---------------------------------------------------------------------------------------------
U8G2_SSD1306_128X64_NONAME_F_HW_I2C d1306(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
U8G2_SH1106_128X64_NONAME_F_HW_I2C d1106(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
U8G2_SSD1309_128X64_NONAME0_F_HW_I2C d1309(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
U8G2_SSD1306_128X32_UNIVISION_F_HW_I2C d1306x32(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);

struct Panel {
  const char *name;
  U8G2 *dev;
  uint8_t h;
  uint8_t offsetY;  // scene rows shown, so the 128x32 panel still gets a sensible crop
  bool header;
};

static Panel PANELS[] = {
    {"SSD1306 128x64", &d1306, 64, 0, true},
    {"SH1106 128x64", &d1106, 64, 0, true},
    {"SSD1309 128x64", &d1309, 64, 0, true},
    {"SSD1306 128x32", &d1306x32, 32, 26, false},
};

static const unsigned long HOLD_MS = 6000;
static const int PANEL_COUNT = (int)(sizeof(PANELS) / sizeof(PANELS[0]));

/** delay() that keeps the hardware watchdog fed, so a long hold cannot reset the board. */
static void hold(unsigned long ms) {
  const unsigned long end = millis() + ms;
  while (millis() < end) {
    ESP.wdtFeed();
    delay(50);
  }
}

void setup() {
  Serial.begin(115200);
  delay(300);
  // The dithered pass is float-heavy over the whole panel; give it headroom rather than
  // resetting mid-phase the way the default 3.2 s soft watchdog does.
  ESP.wdtDisable();
  Serial.println();
  Serial.println("=== Wayglance map demo ===");
  Serial.println("Same sample map, two renderings, every supported controller.");
  Serial.println("The phase that shows a crisp map is your panel.");
  Serial.println();
}

void loop() {
  for (int p = 0; p < PANEL_COUNT; ++p) {
    Panel &panel = PANELS[p];

    panel.dev->begin();
    panel.dev->setContrast(255);

    Serial.printf("--- %s | SCHEMATIC ---\n", panel.name);
    Serial.println("    roads stroked at panel resolution, no dithering");
    drawSchematic(*panel.dev, panel.offsetY, panel.h, panel.header);
    hold(HOLD_MS);

    Serial.printf("--- %s | DITHERED ---\n", panel.name);
    Serial.println("    what the app sends today: downscale + 1-bit dither");
    drawDithered(*panel.dev, panel.offsetY, panel.h);
    hold(HOLD_MS);

    Serial.printf("    blanking %s\n", panel.name);
    panel.dev->clearBuffer();
    panel.dev->sendBuffer();
    Serial.println("    blanked");
    delay(400);
  }
  Serial.println("=== cycle complete, repeating ===");
}
