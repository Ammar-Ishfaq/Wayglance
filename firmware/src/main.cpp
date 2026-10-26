#include <Arduino.h>
#include <ESP8266WiFi.h>
#include <WiFiManager.h>
#include <WebSocketsServer.h>
#include <ArduinoJson.h>
#include <U8g2lib.h>

// Adjust for your display: try U8G2_SSD1306_128X64_NONAME_F_SW_I2C or SH1106
// For most I2C OLEDs on NodeMCU, HW_I2C with default pins (D1/D2 or SDA/SCL) works
U8G2_SSD1306_128X64_NONAME_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);

WebSocketsServer webSocket = WebSocketsServer(81);

// Bitmap buffer for 128x64 1-bit XBM
#define MAP_W 128
#define MAP_H 64
static unsigned char mapBitmap[(MAP_W * MAP_H) / 8];
static bool hasMap = false;
static unsigned long lastMapMs = 0;

// Nav fallback data
struct NavData {
  String road;
  String turn;
  int dist_m;
  float speed_kmh;
  int heading;
  String instruction;
  bool valid;
};
NavData nav;

void drawTextNav() {
  u8g2.clearBuffer();
  u8g2.setFont(u8g2_font_6x10_tf);
  
  // Speed
  char spd[16];
  snprintf(spd, sizeof(spd), "%d km/h", (int)nav.speed_kmh);
  u8g2.drawStr(0, 10, spd);
  
  // Heading
  char hdg[16];
  snprintf(hdg, sizeof(hdg), "%d°", nav.heading);
  u8g2.drawStr(90, 10, hdg);
  
  // Turn / Distance
  if (nav.dist_m > 0) {
    char dst[16];
    snprintf(dst, sizeof(dst), "%d m", nav.dist_m);
    u8g2.drawStr(0, 30, dst);
  }
  if (nav.turn.length() > 0) {
    u8g2.drawStr(40, 30, nav.turn.c_str());
  }
  
  // Road/Instruction
  if (nav.road.length() > 0) {
    String r = nav.road;
    if (r.length() > 20) r = r.substring(0, 20);
    u8g2.drawStr(0, 50, r.c_str());
  } else if (nav.instruction.length() > 0) {
    String ins = nav.instruction;
    if (ins.length() > 20) ins = ins.substring(0, 20);
    u8g2.drawStr(0, 50, ins.c_str());
  }
  
  u8g2.sendBuffer();
}

void drawMap() {
  if (!hasMap) return;
  u8g2.clearBuffer();
  // drawXBM(x,y,w,h,bitmap)
  u8g2.drawXBM(0, 0, MAP_W, MAP_H, mapBitmap);
  u8g2.sendBuffer();
}

void webSocketEvent(uint8_t num, WStype_t type, uint8_t * payload, size_t length) {
  switch(type) {
    case WStype_DISCONNECTED:
      Serial.printf("[%u] Disconnected!\n", num);
      break;
    case WStype_CONNECTED: {
      IPAddress ip = webSocket.remoteIP(num);
      Serial.printf("[%u] Connected from %d.%d.%d.%d\n", num, ip[0], ip[1], ip[2], ip[3]);
      webSocket.sendTXT(num, "{\"type\":\"ack\",\"status\":\"ok\"}");
      break;
    }
    case WStype_BIN: {
      // Expect binary frame: [0]=type('M' or 0x4D), [1..2]=width, [3..4]=height, [5...] = raw XBM bytes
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
      // Alternative: raw bytes only
      if (length == (MAP_W * MAP_H) / 8) {
        memcpy(mapBitmap, payload, length);
        hasMap = true;
        lastMapMs = millis();
        drawMap();
        Serial.println("Map bitmap updated (raw)");
        return;
      }
      break;
    }
    case WStype_TEXT: {
      Serial.printf("[%u] Text: %s\n", num, payload);
      JsonDocument doc;
      DeserializationError error = deserializeJson(doc, payload, length);
      if (error) {
        Serial.print("JSON parse failed: ");
        Serial.println(error.c_str());
        return;
      }
      if (doc["type"] == "nav") {
        nav.valid = true;
        nav.road = doc["road"] | "";
        nav.turn = doc["turn"] | "none";
        nav.dist_m = doc["dist_m"] | 0;
        nav.speed_kmh = doc["speed_kmh"] | 0.0;
        nav.heading = doc["heading"] | 0;
        nav.instruction = doc["instruction"] | "";
        // If no recent map, show text nav
        if (!hasMap || (millis() - lastMapMs > 15000)) {
          drawTextNav();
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
  u8g2.begin();
  u8g2.clearBuffer();
  u8g2.setFont(u8g2_font_6x10_tf);
  u8g2.drawStr(0, 10, "Map Watch");
  u8g2.drawStr(0, 30, "NodeMCU");
  u8g2.drawStr(0, 50, "Connecting WiFi...");
  u8g2.sendBuffer();
  
  WiFiManager wm;
  // wm.resetSettings(); // uncomment to reset
  bool res = wm.autoConnect("MapWatch-AP");
  if(!res) {
    Serial.println("Failed to connect");
    ESP.restart();
  }
  
  Serial.println("WiFi connected");
  Serial.print("IP: ");
  Serial.println(WiFi.localIP());
  
  u8g2.clearBuffer();
  u8g2.drawStr(0, 10, "Map Watch");
  u8g2.drawStr(0, 30, WiFi.localIP().toString().c_str());
  u8g2.drawStr(0, 50, "WS:81");
  u8g2.sendBuffer();
  
  webSocket.begin();
  webSocket.onEvent(webSocketEvent);
  delay(2000);
  nav.valid = false;
  hasMap = false;
}

void loop() {
  webSocket.loop();
  // If no map for a while and we have nav data, fallback to text
  if (hasMap && (millis() - lastMapMs > 20000)) {
    hasMap = false;
    if (nav.valid) drawTextNav();
  }
  if (!hasMap && nav.valid && (millis() % 5000 < 100)) {
    // refresh text nav occasionally
    drawTextNav();
  }
  if (!hasMap && !nav.valid) {
    static unsigned long last = 0;
    if (millis() - last > 5000) {
      last = millis();
      u8g2.clearBuffer();
      u8g2.setFont(u8g2_font_6x10_tf);
      u8g2.drawStr(0, 10, "Map Watch");
      u8g2.drawStr(0, 30, "Waiting for app...");
      u8g2.drawStr(0, 50, WiFi.localIP().toString().c_str());
      u8g2.sendBuffer();
    }
  }
}
