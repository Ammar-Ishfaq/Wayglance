# Wayglance hardware

Everything needed to build the device: parts, wiring, the 3D-printed enclosure, and assembly.

![Exploded view of the enclosure and parts](enclosure/preview/7_exploded.png)

## Parts

| Part | Notes |
|---|---|
| NodeMCU (ESP8266) | v2 "Amica" (~49 x 26 mm) or v3 "LoLin" (~58 x 31 mm) |
| 0.96" 128x64 OLED, I2C, 4-pin | SSD1306 or SH1106 (see the firmware env table in the [main README](../README.md#hardware)) |
| 18650 Li-ion cell + 1-cell holder | Holder about 77 x 21 x 19 mm |
| TP4056 USB-C charger board, **with protection** | The 6-pad version (B+, B-, OUT+, OUT-), with the DW01 protection chip |
| MT3608 boost converter | Set to 5.0 V before use (see below) |
| SS12D00 mini slide switch | Power on/off |
| 4x M3 x 8 mm self-tapping screws | Lid screws |
| Wire | 26 AWG for power, 28-30 AWG for the OLED |
| Clear plastic sheet, ~27 x 19 x 1 mm | Optional rain cover behind the screen window |

## Wiring

The firmware drives the OLED over I2C on **SDA = D2 (GPIO4)** and **SCL = D1 (GPIO5)**, powered from 3V3.

```
                         POWER PATH
                         ──────────

  ┌──────────────┐        ┌──────────────────┐       ┌────────┐      ┌────────────────┐
  │  18650 cell  │        │  TP4056 (USB-C)  │       │ SWITCH │      │    MT3608      │
  │  in holder   │        │  with protection │       │ SS12D00│      │  boost → 5.0 V │
  │              │        │                  │       │        │      │                │
  │          (+) ├────────┤ B+          OUT+ ├───────┤ C    1 ├──────┤ VIN+     VOUT+ ├──┐
  │              │        │                  │       │        │      │                │  │
  │          (−) ├────────┤ B−          OUT− ├───┐   └────────┘  ┌───┤ VIN−     VOUT− ├┐ │
  └──────────────┘        │                  │   │   (C = middle └─┐ │                ││ │
                          │   [USB-C port]   │   │    pin)         │ └────────────────┘│ │
                          └──────────────────┘   └─────────────────┘                   │ │
                                                        GND                            │ │
                         LOGIC                                                         │ │
                         ─────                                                         │ │
                          ┌──────────────────────────┐                                 │ │
                          │      NodeMCU (ESP8266)   │                                 │ │
                          │                      VIN ├─────────────────────────────────┼─┘ 5.0 V
                          │                       G  ├─────────────────────────────────┘   GND
                          │                          │
                          │                      3V3 ├──────────┐
                          │                       G  ├────────┐ │      ┌──────────────┐
                          │                  D2 GPIO4├──────┐ │ └──────┤ VCC          │
                          │                  D1 GPIO5├────┐ │ └────────┤ GND   OLED   │
                          │                          │    │ └──────────┤ SDA  0.96"   │
                          └──────────────────────────┘    └────────────┤ SCL  I2C     │
                                                                       └──────────────┘
```

| # | From | To | Wire |
|---|---|---|---|
| 1 | 18650 holder **+** | TP4056 **B+** | red, 26 AWG |
| 2 | 18650 holder **−** | TP4056 **B−** | black, 26 AWG |
| 3 | TP4056 **OUT+** | Switch **middle pin** | red, 26 AWG |
| 4 | Switch **outer pin** | MT3608 **VIN+** | red, 26 AWG |
| 5 | TP4056 **OUT−** | MT3608 **VIN−** | black, 26 AWG |
| 6 | MT3608 **VOUT+** | NodeMCU **VIN** | red, 26 AWG |
| 7 | MT3608 **VOUT−** | NodeMCU **G** | black, 26 AWG |
| 8 | NodeMCU **3V3** | OLED **VCC** | 28-30 AWG |
| 9 | NodeMCU **G** | OLED **GND** | 28-30 AWG |
| 10 | NodeMCU **D2** | OLED **SDA** | 28-30 AWG |
| 11 | NodeMCU **D1** | OLED **SCL** | 28-30 AWG |

### Before you power anything

1. **Set the MT3608 to 5.0 V first.** New boards often ship set to 12-28 V, which will destroy the NodeMCU. Power the MT3608 alone from the battery, measure VOUT with a multimeter, and turn the trimmer screw until it reads 5.0 V. Only then connect the NodeMCU.
2. **Use a TP4056 with protection.** The plain 4-pad version has no over-discharge cutoff and will ruin the 18650 once it runs flat.
3. **Wire the OLED by its labels, not by position.** Some modules are GND-VCC-SCL-SDA, others VCC-GND-SCL-SDA.
4. **Switch off before plugging USB into the NodeMCU** (first flash only). Later updates go over WiFi.

### How it behaves

- Plugging in USB-C always charges the battery, even with the switch off. The TP4056 LED is red while charging and turns blue/green when full.
- The switch cuts power to everything after the charger, so nothing drains the battery while it is off.
- The firmware does not read the battery level yet. A resistor divider into A0 could add that later.

## Enclosure

Files are in [`enclosure/`](enclosure/). One case and two swappable lids, held by the same four M3 screws:

| File | Use |
|---|---|
| `wayglance_case.stl` | Main body (always needed). Screen window, USB-C slot and switch slot. |
| `wayglance_lid_strap.stl` | Two loops for a 20 mm strap or velcro: wrist, forearm, handlebar, backpack strap. |
| `wayglance_lid_actioncam.stl` | 2-prong action-camera mount (M5 thumb screw): handlebar or dashboard action-cam mounts. |

Outside size: 92.8 x 64.8 x 32.4 mm (35.4 mm with the flat lid). Inner cavity: 88 x 60 x 30 mm. Seen from the screen side, the USB-C port and switch are on the right.

The case fits the 0.96" 128x64 OLED. Other panels (0.91", 1.3", 1.5") need a different window and pocket.

### Measure your parts before printing

Part sizes vary between sellers. These three decide whether the case fits:

| Measure | Must be | Why |
|---|---|---|
| 18650 holder height, with cell and mounting tape | ≤ 20.5 mm | The bottom screw posts sit above the holder's ends |
| TP4056 length, including the USB-C connector | ≤ 28 mm | It sits between the side wall and the OLED pocket |
| OLED: module top edge to top of the lit pixel area | ≈ 6.5 mm or more | The window is centred on the module. If the pixels start higher, raise `WIN_OFFSET_Y` |

If anything differs, edit the parameters at the top of [`enclosure/wayglance_case.py`](enclosure/wayglance_case.py) and regenerate the STLs with [FreeCAD](https://www.freecad.org/) (1.0 or newer). Run from the repo root:

```
freecadcmd hardware/enclosure/wayglance_case.py
```

Then check the fit. [`enclosure/wayglance_assembly.py`](enclosure/wayglance_assembly.py) places every part in the case, reports any collisions and the tightest gaps, and renders the images in [`enclosure/preview/`](enclosure/preview/). Edit the part sizes at its top to match yours:

```
freecad hardware/enclosure/wayglance_assembly.py
```

`freecadcmd` is FreeCAD's command-line version and only prints the collision check; `freecad` opens the GUI and also saves the renders. If your shell can't find them, add FreeCAD's `bin` folder to your `PATH` or type the full path. It is usually:

| OS | FreeCAD `bin` folder |
|---|---|
| Windows | `C:\Program Files\FreeCAD 1.0\bin\` (`freecadcmd.exe`, `freecad.exe`) |
| macOS | `/Applications/FreeCAD.app/Contents/Resources/bin/` |
| Linux | Already on `PATH` when installed from a package manager |

### Printing

- **Case:** front face down, **supports on**. The two bottom screw posts start in mid-air.
- **Lids:** flat, inner face down, no supports needed.
- **Material:** PETG or ASA. PLA softens in the sun. For the action-cam lid use 4+ walls and solid infill, since the prongs take the load across layer lines.
- 0.4 mm nozzle, 0.2 mm layers. Walls are 2.4 mm.

## Assembly

![Inside layout, lid removed](enclosure/preview/4_open_back_all_parts.png)

1. Flash the firmware once over USB (see the [main README](../README.md)). After that, updates go over WiFi, so the NodeMCU's USB port does not need to be reachable.
2. Set the MT3608 to 5.0 V (see above).
3. Optional: drop the clear sheet into the recess behind the screen window.
4. Press the OLED into its pocket, screen facing the window and header pins at the top.
5. Stick down the battery holder along the bottom, the TP4056 against the side wall with its USB-C in the slot, and the MT3608 on the other side of the OLED. Double-sided foam tape works.
6. Hot-glue the switch from inside so its lever sticks out through the slot.
7. Wire everything as in the table. Leave the NodeMCU's wires long enough to fold it over as the back layer.
8. Lay the NodeMCU on top, behind the OLED, and screw on the lid of your choice.

## License

Copyright (C) 2026 Ammar Ishfaq

The hardware design in this folder (enclosure CAD scripts, STL files, renders and this guide) is licensed under the [CERN Open Hardware Licence v2, Strongly Reciprocal](LICENSE) (CERN-OHL-S-2.0). You may build, modify, share and sell it, but modified designs you share, and devices you distribute, must come with the design source under the same licence.

Source location: https://github.com/Ammar-Ishfaq/Wayglance/tree/main/hardware

The app and firmware are licensed separately under GPL-3.0 (see the [main README](../README.md#license)).
