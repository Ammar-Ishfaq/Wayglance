#include <Arduino.h>
#include <ESP8266WiFi.h>
#include <ESP8266mDNS.h>
#include <ArduinoOTA.h>
#include <EEPROM.h>
#include <WiFiManager.h>
#include <WebSocketsServer.h>
#include <ArduinoJson.h>

// -------------------------------------------------------------------------------------------------
// Panel selection. Build with -DUSE_SSD1327=1 for a 128x128 4-bit greyscale panel over I2C.
// Without the flag the firmware drives the original 128x64 1-bit SSD1306 over I2C.
// -------------------------------------------------------------------------------------------------
#ifndef USE_SSD1327
#define USE_SSD1327 0
#endif

WebSocketsServer webSocket = WebSocketsServer(81);

static bool hasMap = false;
static unsigned long lastMapMs = 0;

// Fixed-size buffers instead of String: nav messages arrive every few seconds for hours, and
// repeated String allocations fragment the ESP8266's small heap. 20 chars is all a line can show.
struct NavData {
  char road[21];
  char turn[16];
  int dist_m;
  float speed_kmh;
  int heading;
  char instruction[21];
  bool valid;
};
NavData nav;

// -------------------------------------------------------------------------------------------------
// Pairing. A random 6-digit code is created on first boot and kept in flash. It is shown on the
// panel; the app must send it in its hello before frames are accepted, it protects OTA updates,
// and it forms the setup AP password, so a neighbour on the same WiFi can't drive the display.
// -------------------------------------------------------------------------------------------------
static const char *HOSTNAME = "wayglance";
static const uint8_t EEPROM_MAGIC[2] = {'W', 'G'};
static char pairCode[7];
static bool authed[WEBSOCKETS_SERVER_CLIENT_MAX];

// Brute-force guard, shared by the app pairing check and OTA: after MAX_FAILED_TRIES wrong codes
// every attempt is refused for LOCKOUT_MS. That turns guessing all 900,000 codes from hours into
// months. While locked, the WebSocket replies "locked" without checking the code and OTA is not
// serviced at all.
static const uint8_t MAX_FAILED_TRIES = 5;
static const unsigned long LOCKOUT_MS = 60000;
static uint8_t failedTries = 0;
static unsigned long lockedUntil = 0;
static bool lockedOut = false;

static bool isLockedOut() {
  if (lockedOut && (long)(millis() - lockedUntil) >= 0) lockedOut = false;
  return lockedOut;
}

static void recordFailedTry() {
  if (++failedTries < MAX_FAILED_TRIES) return;
  failedTries = 0;
  lockedOut = true;
  lockedUntil = millis() + LOCKOUT_MS;
  Serial.println("Too many wrong pairing codes, locked for 60 s");
}

static void loadPairCode() {
  EEPROM.begin(8);
  uint32_t code = 0;
  if (EEPROM.read(0) == EEPROM_MAGIC[0] && EEPROM.read(1) == EEPROM_MAGIC[1]) {
    EEPROM.get(2, code);
  }
  if (code < 100000 || code > 999999) {
    code = 100000 + ESP.random() % 900000;
    EEPROM.write(0, EEPROM_MAGIC[0]);
    EEPROM.write(1, EEPROM_MAGIC[1]);
    EEPROM.put(2, code);
    EEPROM.commit();
  }
  EEPROM.end();
  snprintf(pairCode, sizeof(pairCode), "%06lu", (unsigned long)code);
}

#if !USE_SSD1327
// ================================ 1-bit mono over I2C ================================
// Default: 0.96" 128x64 SSD1306. Build flags select the other common modules:
//   -DPANEL_SH1106=1  0.96"/1.3" 128x64 SH1106 (looks shifted/garbled on the SSD1306 driver)
//   -DPANEL_128X32=1  0.91" 128x32 SSD1306 strip
// Wiring: VCC 3V3, GND, SDA = D2 (GPIO4), SCL = D1 (GPIO5).
#include <U8g2lib.h>

#ifndef PANEL_SH1106
#define PANEL_SH1106 0
#endif
#ifndef PANEL_128X32
#define PANEL_128X32 0
#endif

#define MAP_W 128
#if PANEL_128X32
#define MAP_H 32
U8G2_SSD1306_128X32_UNIVISION_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
#elif PANEL_SH1106
#define MAP_H 64
U8G2_SH1106_128X64_NONAME_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
#else
#define MAP_H 64
U8G2_SSD1306_128X64_NONAME_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
#endif

// Text baselines for the 6x10 font: three lines spread over the panel height.
static const int ROW1 = 10;
static const int ROW2 = MAP_H == 32 ? 21 : 30;
static const int ROW3 = MAP_H == 32 ? 32 : 50;

static unsigned char mapBitmap[(MAP_W * MAP_H) / 8];

void drawTextNav() {
  u8g2.clearBuffer();
  u8g2.setFont(u8g2_font_6x10_tf);
  char spd[16];
  snprintf(spd, sizeof(spd), "%d km/h", (int)nav.speed_kmh);
  u8g2.drawStr(0, ROW1, spd);
  char hdg[16];
  snprintf(hdg, sizeof(hdg), "%d", nav.heading);
  u8g2.drawStr(90, ROW1, hdg);
  if (nav.dist_m > 0) {
    char dst[16];
    snprintf(dst, sizeof(dst), "%d m", nav.dist_m);
    u8g2.drawStr(0, ROW2, dst);
  }
  if (nav.turn[0]) u8g2.drawStr(40, ROW2, nav.turn);
  if (nav.road[0]) {
    u8g2.drawStr(0, ROW3, nav.road);
  } else if (nav.instruction[0]) {
    u8g2.drawStr(0, ROW3, nav.instruction);
  }
  u8g2.sendBuffer();
}

// One-character turn hint for the badge drawn over the map.
static const char *turnGlyph(const char *turn) {
  if (!strcmp(turn, "left") || !strcmp(turn, "slight_left")) return "<";
  if (!strcmp(turn, "right") || !strcmp(turn, "slight_right")) return ">";
  if (!strcmp(turn, "straight")) return "^";
  if (!strcmp(turn, "uturn")) return "U";
  if (!strcmp(turn, "exit")) return "X";
  if (!strcmp(turn, "arrive")) return "*";
  return "";
}

// Distance to the next turn in the bottom-left corner, so the map stays useful for navigating.
static void drawNavBadge() {
  if (!nav.valid || nav.dist_m <= 0) return;
  char label[16];
  if (nav.dist_m >= 1000) {
    snprintf(label, sizeof(label), "%s%d.%dkm", turnGlyph(nav.turn), nav.dist_m / 1000, (nav.dist_m % 1000) / 100);
  } else {
    snprintf(label, sizeof(label), "%s%dm", turnGlyph(nav.turn), nav.dist_m);
  }
  u8g2.setFont(u8g2_font_6x10_tf);
  int w = u8g2.getStrWidth(label) + 3;
  // Clear a box behind the text in the panel's off colour, then draw the text lit.
  u8g2.setDrawColor(0);
  u8g2.drawBox(0, MAP_H - 10, w, 10);
  u8g2.setDrawColor(1);
  u8g2.drawStr(1, MAP_H - 1, label);
}

void drawMap() {
  if (!hasMap) return;
  u8g2.clearBuffer();
  u8g2.drawXBM(0, 0, MAP_W, MAP_H, mapBitmap);
  drawNavBadge();
  u8g2.sendBuffer();
}

void showBoot(const char *l1, const char *l2, const char *l3) {
  u8g2.clearBuffer();
  u8g2.setFont(u8g2_font_6x10_tf);
  u8g2.drawStr(0, ROW1, l1);
  u8g2.drawStr(0, ROW2, l2);
  u8g2.drawStr(0, ROW3, l3);
  u8g2.sendBuffer();
}

#else
// ====================== 128x128 4-bit greyscale SSD1327 over I2C ======================
// U8g2 has no greyscale support in this version, so the panel is driven directly. The GRAM is
// 128x128x4bpp = 8192 bytes, two pixels per byte, high nibble = left pixel.
//
// Wiring: VCC 3V3, GND, SDA = D2 (GPIO4), SCL = D1 (GPIO5). Address 0x3C (some modules 0x3D).
// An 8 KB frame at 400 kHz takes roughly 200 ms, so ~4-5 fps is the ceiling; the app sends
// frames every few seconds, so that is never the bottleneck.
#include <Wire.h>

#define MAP_W 128
#define MAP_H 128
#define GREY_BYTES ((MAP_W * MAP_H) / 2)

static const uint8_t LCD_ADDR = 0x3C;
static const int PIN_SDA = 4;  // D2
static const int PIN_SCL = 5;  // D1
static uint8_t greyFrame[GREY_BYTES];

// SSD1327 I2C framing: each transfer starts with a control byte, 0x00 for commands and 0x40 for
// data. The ESP8266 Wire buffer is small, so the 8 KB frame is sent in chunks.
static void lcdCmd(uint8_t c) {
  Wire.beginTransmission(LCD_ADDR);
  Wire.write((uint8_t)0x00);
  Wire.write(c);
  Wire.endTransmission();
}

static void lcdData(const uint8_t *data, size_t n) {
  static const size_t CHUNK = 32;
  size_t sent = 0;
  while (sent < n) {
    size_t len = (n - sent) < CHUNK ? (n - sent) : CHUNK;
    Wire.beginTransmission(LCD_ADDR);
    Wire.write((uint8_t)0x40);
    Wire.write(data + sent, len);
    Wire.endTransmission();
    sent += len;
  }
}

static void lcdCmd2(uint8_t cmd, uint8_t a, uint8_t b) {
  lcdCmd(cmd);
  lcdCmd(a);
  lcdCmd(b);
}

static void lcdInit() {
  Wire.begin(PIN_SDA, PIN_SCL);
  Wire.setClock(400000);
  delay(10);

  lcdCmd(0xAE);              // display off
  lcdCmd2(0x15, 0x00, 0x7F); // column range
  lcdCmd2(0x75, 0x00, 0x7F); // row range
  lcdCmd(0x81); lcdCmd(0x80); // contrast
  lcdCmd(0xA0); lcdCmd(0x51); // segment remap
  lcdCmd(0xA1); lcdCmd(0x00); // start line
  lcdCmd(0xA2); lcdCmd(0x00); // display offset
  lcdCmd2(0xA4, 0xA8, 0x7F);  // normal display + multiplex 127
  lcdCmd(0xB1); lcdCmd(0xF1); // phase length
  lcdCmd(0xB3); lcdCmd(0x00); // clock
  lcdCmd(0xAB); lcdCmd(0x01);
  lcdCmd(0xB6); lcdCmd(0x0F);
  lcdCmd(0xBE); lcdCmd(0x0F);
  lcdCmd(0xBC); lcdCmd(0x08);
  lcdCmd(0xD5); lcdCmd(0x62);
  lcdCmd(0xFD); lcdCmd(0x12); // unlock
  lcdCmd(0xAF);               // display on
}

static void greyClear(uint8_t level) {
  uint8_t packed = (uint8_t)((level << 4) | level);
  memset(greyFrame, packed, GREY_BYTES);
}

static void greyPixel(int x, int y, uint8_t level) {
  if (x < 0 || y < 0 || x >= MAP_W || y >= MAP_H) return;
  int index = y * (MAP_W / 2) + (x >> 1);
  if ((x & 1) == 0) {
    greyFrame[index] = (uint8_t)((greyFrame[index] & 0x0F) | ((level & 0x0F) << 4));
  } else {
    greyFrame[index] = (uint8_t)((greyFrame[index] & 0xF0) | (level & 0x0F));
  }
}

// Minimal 3x5 digit font so the device IP can still be shown on the grey panel.
static const uint8_t DIGITS[10][5] = {
  {0x7, 0x5, 0x5, 0x5, 0x7}, {0x2, 0x6, 0x2, 0x2, 0x7}, {0x7, 0x1, 0x7, 0x4, 0x7},
  {0x7, 0x1, 0x7, 0x1, 0x7}, {0x5, 0x5, 0x7, 0x1, 0x1}, {0x7, 0x4, 0x7, 0x1, 0x7},
  {0x7, 0x4, 0x7, 0x5, 0x7}, {0x7, 0x1, 0x1, 0x1, 0x1}, {0x7, 0x5, 0x7, 0x5, 0x7},
  {0x7, 0x5, 0x7, 0x1, 0x7}
};

static void greyChar(int x, int y, char c, uint8_t level) {
  int w = 3, h = 5;
  if (c >= '0' && c <= '9') {
    const uint8_t *g = DIGITS[c - '0'];
    for (int col = 0; col < w; col++)
      for (int row = 0; row < h; row++)
        if (g[col] & (1 << row)) greyPixel(x + col, y + row, level);
  } else if (c == '.') {
    greyPixel(x + 1, y + h - 1, level);
  }
}

static void greyText(int x, int y, const char *s, uint8_t level) {
  int cx = x;
  while (*s) {
    greyChar(cx, y, *s, level);
    cx += 4;
    s++;
  }
}

static void lcdFlush() {
  lcdCmd2(0x15, 0x00, 0x7F);
  lcdCmd2(0x75, 0x00, 0x7F);
  lcdData(greyFrame, GREY_BYTES);
}

// Simple six-level dither for the text fallback (no greyscale text rendering needed).
void drawTextNav() {
  greyClear(0);
  char spd[24];
  snprintf(spd, sizeof(spd), "%d", (int)nav.speed_kmh);
  greyText(0, 0, spd, 15);
  if (nav.dist_m > 0) {
    char dst[24];
    snprintf(dst, sizeof(dst), "%d", nav.dist_m);
    greyText(0, 10, dst, 15);
  }
  if (nav.road[0]) greyText(0, 20, nav.road, 12);
  lcdFlush();
}

void drawMap() {
  if (!hasMap) return;
  lcdFlush();
}

void showBoot(const char *l1, const char *l2, const char *l3) {
  greyClear(0);
  greyText(0, 0, l1, 15);
  greyText(0, 10, l2, 12);
  greyText(0, 20, l3, 12);
  lcdFlush();
}

#endif

void webSocketEvent(uint8_t num, WStype_t type, uint8_t *payload, size_t length) {
  switch (type) {
    case WStype_DISCONNECTED:
      if (num < WEBSOCKETS_SERVER_CLIENT_MAX) authed[num] = false;
      Serial.printf("[%u] Disconnected!\n", num);
      break;
    case WStype_CONNECTED: {
      // Nothing is accepted until the client's hello carries the pairing code.
      if (num < WEBSOCKETS_SERVER_CLIENT_MAX) authed[num] = false;
      IPAddress ip = webSocket.remoteIP(num);
      Serial.printf("[%u] Connected from %d.%d.%d.%d\n", num, ip[0], ip[1], ip[2], ip[3]);
      break;
    }
    case WStype_BIN: {
      if (num >= WEBSOCKETS_SERVER_CLIENT_MAX || !authed[num]) return;
#if USE_SSD1327
      // Greyscale frame: [0]='G', [1..2]=w, [3..4]=h, [5]=bpp, [6..]=raw 4bpp bytes
      if (length >= 6 && payload[0] == 'G') {
        uint16_t w = (payload[1] << 8) | payload[2];
        uint16_t h = (payload[3] << 8) | payload[4];
        uint8_t bpp = payload[5];
        size_t expected = (size_t)w * h / 2;
        if (w == MAP_W && h == MAP_H && bpp == 4 && (length - 6) >= expected) {
          memcpy(greyFrame, payload + 6, expected);
          hasMap = true;
          lastMapMs = millis();
          drawMap();
          Serial.println("Grey map updated");
          return;
        }
      }
      if (length == GREY_BYTES) {
        memcpy(greyFrame, payload, length);
        hasMap = true;
        lastMapMs = millis();
        drawMap();
        Serial.println("Grey map updated (raw)");
        return;
      }
#else
      if (length >= 5 && payload[0] == 'M') {
        uint16_t w = (payload[1] << 8) | payload[2];
        uint16_t h = (payload[3] << 8) | payload[4];
        size_t expected = (w * h) / 8;
        if (w == MAP_W && h == MAP_H && (length - 5) >= expected) {
          memcpy(mapBitmap, payload + 5, expected);
          hasMap = true;
          lastMapMs = millis();
          drawMap();
          Serial.println("Map bitmap updated");
          return;
        }
      }
      if (length == (MAP_W * MAP_H) / 8) {
        memcpy(mapBitmap, payload, length);
        hasMap = true;
        lastMapMs = millis();
        drawMap();
        Serial.println("Map bitmap updated (raw)");
        return;
      }
#endif
      break;
    }
    case WStype_TEXT: {
      JsonDocument doc;
      DeserializationError error = deserializeJson(doc, payload, length);
      if (error) return;
      if (doc["type"] == "hello") {
        const char *key = doc["key"] | "";
        if (isLockedOut()) {
          webSocket.sendTXT(num, "{\"type\":\"ack\",\"status\":\"locked\"}");
          webSocket.disconnect(num);
        } else if (num < WEBSOCKETS_SERVER_CLIENT_MAX && strcmp(key, pairCode) == 0) {
          failedTries = 0;
          authed[num] = true;
          webSocket.sendTXT(num, "{\"type\":\"ack\",\"status\":\"ok\"}");
        } else {
          recordFailedTry();
          Serial.printf("[%u] Wrong pairing code\n", num);
          webSocket.sendTXT(num, "{\"type\":\"ack\",\"status\":\"unauthorized\"}");
          webSocket.disconnect(num);
        }
        return;
      }
      if (num >= WEBSOCKETS_SERVER_CLIENT_MAX || !authed[num]) return;
      if (doc["type"] == "nav") {
        nav.valid = true;
        strlcpy(nav.road, doc["road"] | "", sizeof(nav.road));
        strlcpy(nav.turn, doc["turn"] | "none", sizeof(nav.turn));
        nav.dist_m = doc["dist_m"] | 0;
        nav.speed_kmh = doc["speed_kmh"] | 0.0;
        nav.heading = doc["heading"] | 0;
        strlcpy(nav.instruction, doc["instruction"] | "", sizeof(nav.instruction));
        if (!hasMap || (millis() - lastMapMs > 15000)) {
          drawTextNav();
        } else {
          drawMap();  // refresh the distance badge over the current map
        }
      } else if (doc["type"] == "clear_map") {
        hasMap = false;
      }
      break;
    }
    default:
      break;
  }
}

void setup() {
  Serial.begin(115200);
  delay(100);

#if USE_SSD1327
  lcdInit();
  showBoot("Wayglance", "SSD1327", "Connecting...");
#else
  u8g2.begin();
  showBoot("Wayglance", "NodeMCU", "Connecting WiFi...");
#endif

  loadPairCode();
  char codeLine[24];
  snprintf(codeLine, sizeof(codeLine), "Code %s", pairCode);

  // The setup AP is protected too: its password is "wg" + the pairing code, shown on the panel.
  static char apPass[9];
  snprintf(apPass, sizeof(apPass), "wg%s", pairCode);
  WiFiManager wm;
  wm.setAPCallback([](WiFiManager *) {
    char passLine[24];
    snprintf(passLine, sizeof(passLine), "Pass %s", apPass);
    showBoot("WiFi: Wayglance-AP", passLine, "Open 192.168.4.1");
  });
  bool res = wm.autoConnect("Wayglance-AP", apPass);
  if (!res) {
    Serial.println("Failed to connect");
    ESP.restart();
  }

  Serial.print("IP: ");
  Serial.println(WiFi.localIP());
  Serial.printf("Pairing code: %s\n", pairCode);

  // OTA firmware updates over WiFi, protected by the pairing code. ArduinoOTA also starts mDNS
  // as wayglance.local; the extra service record lets the app find the board without an IP.
  ArduinoOTA.setHostname(HOSTNAME);
  ArduinoOTA.setPassword(pairCode);
  ArduinoOTA.onStart([]() { showBoot("Wayglance", "Updating firmware", "Keep power on"); });
  ArduinoOTA.onError([](ota_error_t error) {
    if (error == OTA_AUTH_ERROR) recordFailedTry();
  });
  ArduinoOTA.begin();
  MDNS.addService("wayglance", "tcp", 81);

  showBoot("Wayglance", WiFi.localIP().toString().c_str(), codeLine);

  webSocket.begin();
  webSocket.onEvent(webSocketEvent);
  delay(2000);
  nav.valid = false;
  hasMap = false;
}

void loop() {
  if (!isLockedOut()) ArduinoOTA.handle();
  MDNS.update();
  webSocket.loop();
  if (hasMap && (millis() - lastMapMs > 20000)) {
    hasMap = false;
    if (nav.valid) drawTextNav();
  }
  if (!hasMap && !nav.valid) {
    static unsigned long last = 0;
    if (millis() - last > 5000) {
      last = millis();
      char codeLine[24];
      snprintf(codeLine, sizeof(codeLine), "Code %s", pairCode);
      showBoot("Waiting for app", WiFi.localIP().toString().c_str(), codeLine);
    }
  }
}
