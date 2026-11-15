// Temporary diagnostic: fill the whole panel white with several drivers in turn.
// Whichever phase lights the display identifies the controller/size. Labels are avoided so the
// test also works on a 128x32 panel where text placed low would be off-screen.
// Flash with: pio run -e panelfill -t upload --upload-port /dev/cu.usbserial-0001
#include <Arduino.h>
#include <U8g2lib.h>

U8G2_SSD1306_128X64_NONAME_F_HW_I2C o1306x64(U8G2_R0, U8X8_PIN_NONE);
U8G2_SH1106_128X64_NONAME_F_HW_I2C o1106x64(U8G2_R0, U8X8_PIN_NONE);
U8G2_SSD1309_128X64_NONAME0_F_HW_I2C o1309x64(U8G2_R0, U8X8_PIN_NONE);
U8G2_SSD1306_128X32_UNIVISION_F_HW_I2C o1306x32(U8G2_R0, U8X8_PIN_NONE);

void setup() {
  Serial.begin(115200);
  delay(300);
  Serial.println();
  Serial.println("=== panel fill diagnostic ===");
}

static void hold(const char *name, unsigned long ms) {
  Serial.printf("PHASE %s: screen should be fully white\n", name);
  delay(ms);
}

void loop() {
  // 1) SSD1306 128x64, full white
  o1306x64.begin();
  o1306x64.setContrast(255);
  o1306x64.clearBuffer();
  o1306x64.drawBox(0, 0, 128, 64);
  o1306x64.sendBuffer();
  hold("SSD1306 128x64", 5000);

  // 2) SH1106 128x64, full white
  o1106x64.begin();
  o1106x64.setContrast(255);
  o1106x64.clearBuffer();
  o1106x64.drawBox(0, 0, 128, 64);
  o1106x64.sendBuffer();
  hold("SH1106 128x64", 5000);

  // 3) SSD1309 128x64, full white
  o1309x64.begin();
  o1309x64.setContrast(255);
  o1309x64.clearBuffer();
  o1309x64.drawBox(0, 0, 128, 64);
  o1309x64.sendBuffer();
  hold("SSD1309 128x64", 5000);

  // 4) SSD1306 128x32, full white (in case the panel is the short one)
  o1306x32.begin();
  o1306x32.setContrast(255);
  o1306x32.clearBuffer();
  o1306x32.drawBox(0, 0, 128, 32);
  o1306x32.sendBuffer();
  hold("SSD1306 128x32", 5000);
}
