// Temporary diagnostic: alternate SSD1306 and SH1106 drivers on the same I2C bus.
// Whichever phase shows a clean "1306" or "1106" identifies the panel controller.
// Flash with: pio run -e paneldiag -t upload --upload-port /dev/cu.usbserial-0001
#include <Arduino.h>
#include <U8g2lib.h>

U8G2_SSD1306_128X64_NONAME_F_HW_I2C panel1306(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);
U8G2_SH1106_128X64_NONAME_F_HW_I2C panel1106(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);

void setup() {
  Serial.begin(115200);
  delay(300);
  Serial.println();
  Serial.println("=== panel diagnostic: alternating drivers ===");
}

void loop() {
  Serial.println("PHASE SSD1306 -> look for a clean 1306");
  panel1306.begin();
  panel1306.clearBuffer();
  panel1306.drawFrame(0, 0, 128, 64);
  panel1306.setFont(u8g2_font_logisoso24_tn);
  panel1306.drawStr(10, 42, "1306");
  panel1306.sendBuffer();
  delay(6000);

  Serial.println("PHASE SH1106 -> look for a clean 1106");
  panel1106.begin();
  panel1106.clearBuffer();
  panel1106.drawFrame(0, 0, 128, 64);
  panel1106.setFont(u8g2_font_logisoso24_tn);
  panel1106.drawStr(10, 42, "1106");
  panel1106.sendBuffer();
  delay(6000);
}
