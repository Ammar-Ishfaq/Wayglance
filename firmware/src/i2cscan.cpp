// Temporary diagnostic: scan the I2C bus on the OLED pins and report what is present.
// Flash with: pio run -e i2cscan -t upload --upload-port /dev/cu.usbserial-0001
#include <Arduino.h>
#include <Wire.h>

static const int PIN_SDA = 4;  // D2
static const int PIN_SCL = 5;  // D1

void setup() {
  Serial.begin(115200);
  delay(400);
  Wire.begin(PIN_SDA, PIN_SCL);
  Wire.setClock(100000);
  Serial.println();
  Serial.println("=== Wayglance I2C scan ===");
  Serial.println("SDA=D2 (GPIO4)  SCL=D1 (GPIO5)  100kHz");
}

void loop() {
  int found = 0;
  for (uint8_t addr = 1; addr < 127; addr++) {
    Wire.beginTransmission(addr);
    if (Wire.endTransmission() == 0) {
      Serial.printf("FOUND 0x%02X\n", addr);
      found++;
    }
  }
  Serial.printf("scan done: %d device(s)\n", found);
  Serial.println("--");
  delay(3000);
}
