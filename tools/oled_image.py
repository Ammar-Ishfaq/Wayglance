#!/usr/bin/env python3
"""
Turn a screenshot or any image into a 1-bit OLED frame, and optionally embed it in a firmware
sketch so it can be flashed to the panel.

The intended use is a map screenshot taken on the phone. The OLED shows only a small window of
it, so the tool cuts exactly the panel-sized window out of the centre and throws the rest away.
No scaling, no resampling: the panel gets native pixels, so road edges survive the conversion.
Feeding a whole screenshot through a downscale is what turns a map into dithered mush.

Usage
  python oled_image.py shot.png                     # cut 128x64 from the centre, threshold
  python oled_image.py shot.png --offset-y 0.06     # shift the window (e.g. to skip a status bar)
  python oled_image.py shot.png --mode bayer        # ordered dither instead of threshold
  python oled_image.py shot.png --polarity light    # black on white panel
  python oled_image.py shot.png --panel grey128x128 # 4-bit greyscale instead of 1-bit

Outputs (next to the input, or --out-dir):
  <name>_oled.png      what the panel will show, upscaled 6x for inspection
  <name>_preview.png   the source with the crop box drawn on it
  mapimage.cpp         firmware sketch with the frame baked in (--sketch to rename)
"""

import argparse
import math
import os
import sys

try:
    from PIL import Image, ImageDraw
except ImportError:
    sys.exit("Pillow is required:  pip3 install --user pillow")

# 8x8 Bayer matrix, values 0..63.
BAYER8 = [
    [0, 32, 8, 40, 2, 34, 10, 42],
    [48, 16, 56, 24, 50, 18, 58, 26],
    [12, 44, 4, 36, 14, 46, 6, 38],
    [60, 28, 52, 20, 62, 30, 54, 22],
    [3, 35, 11, 43, 1, 33, 9, 41],
    [51, 19, 59, 27, 49, 17, 57, 25],
    [15, 47, 7, 39, 13, 45, 5, 37],
    [63, 31, 55, 23, 61, 29, 53, 21],
]

PANELS = {
    "mono128x64": (128, 64, False),
    "grey128x128": (128, 128, True),
}


def luminance(img):
    return img.convert("L")


def centre_crop(img, width, height, offset_x, offset_y):
    """Cuts exactly width x height pixels out of the image, 1:1, centred by default.

    No resampling. The panel gets native pixels, so every road edge in the crop survives the
    conversion intact. This is the whole point: scaling a screenshot down to 128x64 averages
    thin features into the background and there is nothing left to threshold.

    The source is a high-DPI phone screenshot, so this window covers a small geographic area.
    Zoom the map out in the app if you want a wider view -- that is the zoom control, not this.
    """
    src_w, src_h = img.size
    if width > src_w or height > src_h:
        sys.exit(f"crop {width}x{height} is larger than the image ({src_w}x{src_h})")

    left = (src_w - width) / 2 + offset_x * src_w
    top = (src_h - height) / 2 + offset_y * src_h
    left = max(0, min(left, src_w - width))
    top = max(0, min(top, src_h - height))
    return img.crop((int(left), int(top), int(left) + width, int(top) + height))


def stretch(hist, pixels, low_pct=0.02, high_pct=0.98):
    """Percentile contrast stretch, so a screenshot that is all mid-tones still separates.

    Both ends are found by accumulating upwards, so `high` really is the upper percentile. The
    earlier downward scan returned the lower percentile for both, which collapsed the range.
    """
    total = sum(hist)
    if total == 0:
        return pixels

    low_target = total * low_pct
    high_target = total * high_pct

    acc = 0
    low = 0
    for i in range(256):
        acc += hist[i]
        if acc >= low_target:
            low = i
            break

    acc = 0
    high = 255
    for i in range(256):
        acc += hist[i]
        if acc >= high_target:
            high = i
            break

    # A flat frame has nothing to separate: fall back to the real range before giving up.
    if high <= low:
        low = next((i for i in range(256) if hist[i] > 0), 0)
        high = next((i for i in range(255, -1, -1) if hist[i] > 0), 255)
    if high <= low:
        return pixels

    scale = 255.0 / (high - low)
    return [max(0.0, min(255.0, (v - low) * scale)) for v in pixels]


def to_mono(lum_img, mode, threshold, polarity):
    """Returns a list of rows of bools, True meaning 'lit pixel'. Takes the crop at native size."""
    width, height = lum_img.size
    pixels = list(lum_img.getdata())

    hist = [0] * 256
    for v in pixels:
        hist[v] += 1
    pixels = stretch(hist, pixels)

    rows = []
    for y in range(height):
        row = []
        for x in range(width):
            v = pixels[y * width + x]
            if mode == "bayer":
                t = (BAYER8[y % 8][x % 8] + 0.5) * 255 / 64
            else:
                t = threshold
            # "dark" polarity: dark source ink lights the panel (what a map screenshot wants).
            lit = v < t if polarity == "dark" else v >= t
            row.append(lit)
        rows.append(row)
    return rows


def pack_xbm(rows, width, height):
    """LSB-first, row-major -- exactly what u8g2.drawXBM expects."""
    out = bytearray((width * height) // 8)
    for y in range(height):
        for x in range(width):
            if rows[y][x]:
                idx = y * width + x
                out[idx // 8] |= 1 << (x % 8)
    return bytes(out)


def to_grey(lum_img, pol):
    """4-bit greyscale, two pixels per byte, high nibble = left pixel (SSD1327 GRAM)."""
    width, height = lum_img.size
    pixels = list(lum_img.getdata())
    hist = [0] * 256
    for v in pixels:
        hist[v] += 1
    pixels = stretch(hist, pixels)

    out = bytearray(width * height // 2)
    for y in range(height):
        for x in range(0, width, 2):
            def q(v):
                level = int(round(max(0, min(255, v)) / 255 * 15))
                # On a grey panel we want the map's own light/dark, just inverted for OLED if asked.
                return 15 - level if pol == "dark" else level
            a = q(pixels[y * width + x])
            b = q(pixels[y * width + x + 1])
            out[y * (width // 2) + x // 2] = (a << 4) | b
    return bytes(out)


def write_sketch(path, name, mode, width, height, payload):
    """Emits a self-contained sketch that blits the frame to the panel."""
    # 16 bytes per line, each value followed by a comma so the initialiser stays valid.
    items = [f"0x{b:02X}," for b in payload]
    wrapped = "\n".join("  " + " ".join(items[i:i + 16])
                        for i in range(0, len(items), 16))

    if mode == "grey128x128":
        driver = '#include <Wire.h>'
        body = f"""
// SSD1327 128x128 4-bit greyscale, raw GRAM write. Wiring: SDA=D2(GPIO4), SCL=D1(GPIO5), 0x3C.
static const uint8_t FRAME[{len(payload)}] = {{
{wrapped}
}};
static const uint8_t LCD = 0x3C;
static void cmd(uint8_t c) {{ Wire.beginTransmission(LCD); Wire.write((uint8_t)0x00); Wire.write(c); Wire.endTransmission(); }}
static void data(const uint8_t *d, size_t n) {{
  size_t s = 0;
  while (s < n) {{
    size_t len = (n - s) < 32 ? (n - s) : 32;
    Wire.beginTransmission(LCD); Wire.write((uint8_t)0x40); Wire.write(d + s, len); Wire.endTransmission();
    s += len;
  }}
}}
void setup() {{
  Serial.begin(115200); delay(300);
  Wire.begin(4, 5); Wire.setClock(400000); delay(10);
  cmd(0xAE); cmd(0x15); cmd(0x00); cmd(0x7F); cmd(0x75); cmd(0x00); cmd(0x7F);
  cmd(0x81); cmd(0x80); cmd(0xA0); cmd(0x51); cmd(0xA1); cmd(0x00); cmd(0xA2); cmd(0x00);
  cmd(0xA4); cmd(0xA8); cmd(0x7F); cmd(0xB1); cmd(0xF1); cmd(0xB3); cmd(0x00);
  cmd(0xAB); cmd(0x01); cmd(0xB6); cmd(0x0F); cmd(0xBE); cmd(0x0F); cmd(0xBC); cmd(0x08);
  cmd(0xD5); cmd(0x62); cmd(0xFD); cmd(0x12); cmd(0xAF);
  data(FRAME, sizeof(FRAME));
  Serial.println("{name}: {width}x{height} grey frame sent");
}}
void loop() {{ delay(10000); data(FRAME, sizeof(FRAME)); }}
"""
    else:
        driver = '#include <U8g2lib.h>'
        body = f"""
// 1-bit frame, LSB-first row-major: u8g2.drawXBM(0, 0, {width}, {height}, FRAME).
static const uint8_t FRAME[{len(payload)}] = {{
{wrapped}
}};
void setup() {{
  Serial.begin(115200); delay(300);
  u8g2.begin();
  u8g2.setContrast(255);
  u8g2.clearBuffer();
  u8g2.drawXBM(0, 0, {width}, {height}, FRAME);
  u8g2.sendBuffer();
  Serial.println("{name}: {width}x{height} 1-bit frame drawn");
}}
void loop() {{ delay(10000); }}
"""

    globals_ = (
        "U8G2_SSD1306_128X64_NONAME_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ U8X8_PIN_NONE);"
        if mode == "mono128x64" else ""
    )

    open(path, "w").write(f"""// GENERATED by oled_image.py -- do not edit by hand.
// Source: {name}
// {width}x{height} {mode} frame, {len(payload)} bytes.
#include <Arduino.h>
{driver}

{globals_}
{body}""")


def lit_ratio(rows):
    total = sum(len(r) for r in rows)
    lit = sum(1 for r in rows for v in r if v)
    return lit / total if total else 0.0


def main():
    ap = argparse.ArgumentParser(description="Crop an image to an OLED panel and build a frame.")
    ap.add_argument("image", help="source screenshot / map image")
    ap.add_argument("--panel", default="mono128x64", choices=sorted(PANELS))
    ap.add_argument("--mode", default="threshold", choices=["threshold", "bayer"])
    ap.add_argument("--threshold", type=int, default=128)
    ap.add_argument("--polarity", default="dark", choices=["dark", "light"],
                    help="dark: dark source ink lights the panel (default, for map screenshots)")
    ap.add_argument("--offset-x", type=float, default=0.0, help="shift crop, fraction of width")
    ap.add_argument("--offset-y", type=float, default=0.0, help="shift crop, fraction of height")
    ap.add_argument("--out-dir", default=None)
    ap.add_argument("--sketch", default="mapimage.cpp")
    args = ap.parse_args()

    width, height, is_grey = PANELS[args.panel]
    src = Image.open(args.image).convert("RGB")

    # Native pixels only: crop the window the panel needs, never resample.
    crop = centre_crop(src, width, height, args.offset_x, args.offset_y)
    lum = luminance(crop)

    out_dir = args.out_dir or os.path.dirname(os.path.abspath(args.image))
    base = os.path.splitext(os.path.basename(args.image))[0]

    # Mark the crop on the source so the framing can be checked at a glance.
    marked = src.copy()
    d = ImageDraw.Draw(marked)
    x0 = (src.width - width) / 2 + args.offset_x * src.width
    y0 = (src.height - height) / 2 + args.offset_y * src.height
    x0 = max(0, min(x0, src.width - width))
    y0 = max(0, min(y0, src.height - height))
    d.rectangle([x0, y0, x0 + width, y0 + height],
                outline=(255, 0, 128), width=max(2, src.width // 200))
    marked.save(os.path.join(out_dir, f"{base}_preview.png"))

    if is_grey:
        payload = to_grey(lum, args.polarity)
        shown = lum
    else:
        rows = to_mono(lum, args.mode, args.threshold, args.polarity)
        payload = pack_xbm(rows, width, height)
        shown = Image.new("RGB", (width, height))
        for y, row in enumerate(rows):
            for x, lit in enumerate(row):
                shown.putpixel((x, y), (187, 221, 255) if lit else (5, 7, 10))

    shown.resize((width * 6, height * 6), Image.NEAREST).save(
        os.path.join(out_dir, f"{base}_oled.png"))

    sketch_path = os.path.join(out_dir, args.sketch)
    write_sketch(sketch_path, base, args.panel, width, height, payload)

    print(f"crop      {int(crop.width)}x{int(crop.height)} px from {src.width}x{src.height}")
    print(f"frame     {width}x{height} {args.panel}, {len(payload)} bytes")
    if not is_grey:
        print(f"lit ratio {lit_ratio(rows):.3f}")
    print(f"wrote     {base}_oled.png, {base}_preview.png, {args.sketch}")


if __name__ == "__main__":
    main()
