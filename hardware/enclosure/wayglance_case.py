"""Wayglance enclosure: case + two swappable lids, exported as STL.

Run with FreeCAD's command-line tool (from the repo root):
  freecadcmd hardware/enclosure/wayglance_case.py
See hardware/README.md if freecadcmd isn't on PATH.

Coordinates: X = width, Y = height, Z = depth. The case's front face (OLED window) is at Z = 0,
so the case prints front-face down. Lids print flat, inner face down.

Fits:
  - NodeMCU v2 Amica (~49 x 26) or v3 LoLin (~58 x 31). Firmware updates go over WiFi (OTA),
    so the NodeMCU's USB port does not need a hole: flash once over USB before closing the case.
  - 0.96" 128x64 OLED module (~27.3 x 27.8), header pins at the top.
  - One 18650 in a 1-cell holder (~77 x 21 x 19), TP4056 USB-C charger, MT3608 boost, mini slide switch.
All sizes are parameters below; measure your parts and adjust if needed.
"""
import os
import FreeCAD as App
import Part
import MeshPart

V = App.Vector
OUT = os.path.dirname(os.path.abspath(__file__))

# ---- Parameters (mm) ------------------------------------------------------------------------
WALL = 2.4            # side walls
FRONT = 2.4           # front wall (OLED window side)
CW, CH, CD = 88.0, 60.0, 30.0   # inner cavity width, height, depth
CORNER_R = 4.0        # outer corner radius

POST = 7.0            # screw post size (square)
POST_HOLE_D = 2.5     # pilot hole for M3 self-tapping screws (or melt-in insert ~4.0)
POST_HOLE_DEPTH = 10.0
BOTTOM_POST_START = 20.5   # bottom posts start above the 18650 holder (19 mm tall)

OLED_W, OLED_H = 27.3, 27.8     # OLED module PCB
OLED_CLEAR = 0.3                # clearance each side in the pocket
OLED_RIM_T, OLED_RIM_H = 1.2, 3.0
WIN_W, WIN_H = 25.0, 15.0       # viewing window through the front wall
WIN_OFFSET_Y = 0.0              # + moves window up relative to the module centre
SHEET_W, SHEET_H, SHEET_T = 27.4, 19.0, 1.0   # recess for a clear plastic sheet (rain)

USB_W, USB_H = 12.0, 6.5        # TP4056 USB-C hole (left wall), rounded slot
USB_Y = 38.5                    # cavity Y of hole centre (TP4056 at front-left, left of OLED)
USB_Z = 3.5                     # cavity Z of hole centre (board taped flat to front wall)

SW_W, SW_H = 9.0, 4.2           # mini slide switch (SS12D00) actuator hole, left wall
SW_Y, SW_Z = 13.0, 25.0         # above the battery holder, clear of the bottom post

LID_T = 3.0
LID_HOLE_D = 3.4
LID_CB_D, LID_CB_DEPTH = 6.2, 1.6   # counterbore for M3 screw heads

STRAP_W, STRAP_T = 22.0, 3.5    # strap tunnel (fits 20 mm straps / velcro)
BRIDGE_TOP = 3.0
BRIDGE_LEN = 14.0

PRONG_T, PRONG_GAP = 3.0, 3.3   # action-cam 2-prong mount
PRONG_W = 15.0
PRONG_HOLE_D = 5.3              # M5 thumb screw
PRONG_HOLE_Z = 10.0             # hole centre above the base block
PRONG_BASE = (22.0, 22.0, 2.0)

OW, OH, OD = CW + 2 * WALL, CH + 2 * WALL, FRONT + CD


def box(x, y, z, w, h, d):
    return Part.makeBox(w, h, d, V(x, y, z))


def rounded_plate(w, h, d, r, z=0.0):
    b = box(0, 0, z, w, h, d)
    edges = [e for e in b.Edges if abs(e.Vertexes[0].Point.z - e.Vertexes[1].Point.z) > 1e-6]
    return b.makeFillet(r, edges)


def slot_x(cy, cz, w, h, x0, length):
    """Rounded slot through a wall along X; w along Y, h along Z."""
    r = h / 2.0
    core = box(x0, cy - (w / 2 - r), cz - r, length, w - 2 * r, h)
    c1 = Part.makeCylinder(r, length, V(x0, cy - (w / 2 - r), cz), V(1, 0, 0))
    c2 = Part.makeCylinder(r, length, V(x0, cy + (w / 2 - r), cz), V(1, 0, 0))
    return core.fuse([c1, c2])


def post_centres():
    a = POST / 2.0
    return [
        (WALL + a, WALL + a, "bottom"),
        (WALL + CW - a, WALL + a, "bottom"),
        (WALL + a, WALL + CH - a, "top"),
        (WALL + CW - a, WALL + CH - a, "top"),
    ]


def make_case():
    shell = rounded_plate(OW, OH, OD, CORNER_R)
    shell = shell.cut(box(WALL, WALL, FRONT, CW, CH, CD + 1))

    # Screw posts. Top ones run full depth; bottom ones start above the battery holder.
    for (cx, cy, kind) in post_centres():
        z0 = FRONT if kind == "top" else FRONT + BOTTOM_POST_START
        p = box(cx - POST / 2, cy - POST / 2, z0, POST, POST, OD - z0)
        p = p.cut(Part.makeCylinder(POST_HOLE_D / 2, POST_HOLE_DEPTH + 1,
                                    V(cx, cy, OD - POST_HOLE_DEPTH), V(0, 0, 1)))
        shell = shell.fuse(p)

    # OLED pocket (rim on the inside of the front wall), top-centre.
    pw, ph = OLED_W + 2 * OLED_CLEAR, OLED_H + 2 * OLED_CLEAR
    mcx = WALL + CW / 2
    mcy = WALL + CH - ph / 2           # pocket touches the top wall
    rim_outer = box(mcx - pw / 2 - OLED_RIM_T, mcy - ph / 2 - OLED_RIM_T, FRONT,
                    pw + 2 * OLED_RIM_T, ph + OLED_RIM_T, OLED_RIM_H)
    rim_inner = box(mcx - pw / 2, mcy - ph / 2, FRONT - 0.01, pw, ph + 1, OLED_RIM_H + 1)
    shell = shell.fuse(rim_outer.cut(rim_inner))

    # Window through the front wall, and the clear-sheet recess from the inside.
    wy = mcy + WIN_OFFSET_Y
    shell = shell.cut(box(mcx - WIN_W / 2, wy - WIN_H / 2, -1, WIN_W, WIN_H, FRONT + 2))
    shell = shell.cut(box(mcx - SHEET_W / 2, wy - SHEET_H / 2, FRONT - SHEET_T,
                          SHEET_W, SHEET_H, SHEET_T + 0.01))

    # Left wall: USB-C charging slot and switch slot.
    shell = shell.cut(slot_x(WALL + USB_Y, FRONT + USB_Z, USB_W, USB_H, -1, WALL + 2))
    shell = shell.cut(box(-1, WALL + SW_Y - SW_W / 2, FRONT + SW_Z - SW_H / 2,
                          WALL + 2, SW_W, SW_H))
    return shell


def make_lid_base():
    lid = rounded_plate(OW, OH, LID_T, CORNER_R)
    for (cx, cy, _) in post_centres():
        lid = lid.cut(Part.makeCylinder(LID_HOLE_D / 2, LID_T + 2, V(cx, cy, -1), V(0, 0, 1)))
        lid = lid.cut(Part.makeCylinder(LID_CB_D / 2, LID_CB_DEPTH + 1,
                                        V(cx, cy, LID_T - LID_CB_DEPTH), V(0, 0, 1)))
    return lid


def make_lid_strap():
    lid = make_lid_base()
    bw = STRAP_W + 6.0
    for cx in (OW * 0.27, OW * 0.73):
        b = box(cx - bw / 2, OH / 2 - BRIDGE_LEN / 2, LID_T, bw, BRIDGE_LEN, STRAP_T + BRIDGE_TOP)
        b = b.cut(box(cx - STRAP_W / 2, OH / 2 - BRIDGE_LEN / 2 - 1, LID_T - 0.01,
                      STRAP_W, BRIDGE_LEN + 2, STRAP_T))
        lid = lid.fuse(b)
    return lid


def make_lid_actioncam():
    lid = make_lid_base()
    bx, by, bz = PRONG_BASE
    lid = lid.fuse(box(OW / 2 - bx / 2, OH / 2 - by / 2, LID_T, bx, by, bz))
    z_base = LID_T + bz
    hz = z_base + PRONG_HOLE_Z
    for sign in (-1, 1):
        xc = OW / 2 + sign * (PRONG_GAP / 2 + PRONG_T / 2)
        x0 = xc - PRONG_T / 2
        plate = box(x0, OH / 2 - PRONG_W / 2, z_base - 0.01, PRONG_T, PRONG_W, hz - z_base + 0.01)
        plate = plate.fuse(Part.makeCylinder(PRONG_W / 2, PRONG_T, V(x0, OH / 2, hz), V(1, 0, 0)))
        plate = plate.cut(Part.makeCylinder(PRONG_HOLE_D / 2, PRONG_T + 2,
                                            V(x0 - 1, OH / 2, hz), V(1, 0, 0)))
        lid = lid.fuse(plate)
    return lid


def export(shape, name):
    shape = shape.removeSplitter()
    assert shape.isValid(), name + " is not a valid solid"
    mesh = MeshPart.meshFromShape(Shape=shape, LinearDeflection=0.02, AngularDeflection=0.15)
    path = os.path.join(OUT, name)
    mesh.write(path)
    bb = shape.BoundBox
    print("%-28s %6.1f x %5.1f x %5.1f mm  vol %7.1f cm3  facets %d"
          % (name, bb.XLength, bb.YLength, bb.ZLength, shape.Volume / 1000.0, mesh.CountFacets))


export(make_case(), "wayglance_case.stl")
export(make_lid_strap(), "wayglance_lid_strap.stl")
export(make_lid_actioncam(), "wayglance_lid_actioncam.stl")
