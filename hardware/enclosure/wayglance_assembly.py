"""Wayglance assembly preview: the exported STLs + stand-in blocks for every part.

Does NOT regenerate the enclosure; it loads the existing STLs. Run with the FreeCAD GUI
(from the repo root) to get coloured renders and an .FCStd you can rotate:
  /Applications/FreeCAD.app/Contents/Resources/bin/freecad hardware/enclosure/wayglance_assembly.py
With freecadcmd it only runs the collision check.

Part sizes are typical values (same ones the case was designed around). Measure yours and edit.
Coordinates match the case: X width, Y height (top = OLED side), Z depth (front face at Z = 0).
"""
import os
import FreeCAD as App
import Part
import Mesh

V = App.Vector
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "preview")
os.makedirs(OUT, exist_ok=True)

W, F = 2.4, 2.4                 # wall, front wall
IX0, IY0, IZ0 = W, W, F         # cavity origin
LID_Z = 32.4                    # case back face = lid inner face


def box(x, y, z, w, h, d):
    return Part.makeBox(w, h, d, V(x, y, z))


def cyl(r, length, base, axis):
    return Part.makeCylinder(r, length, base, axis)


# ---- Components: name -> (shape, colour) ---------------------------------------------------
P = {}

# 0.96" OLED module 27.3 x 27.8, in the pocket (top centre), glass against the front wall.
ox0, oy0 = 46.4 - 27.3 / 2, 62.1 - 27.8
P["OLED glass"] = (box(46.4 - 26.7 / 2, 62.1 - 4.3 - 19.3, IZ0, 26.7, 19.3, 1.5), (0.05, 0.05, 0.08))
P["OLED pixels"] = (box(46.4 - 21.7 / 2, 62.1 - 4.3 - 1.6 - 10.9, IZ0 - 0.05, 21.7, 10.9, 0.1),
                    (0.3, 0.85, 1.0))
P["OLED PCB"] = (box(ox0, oy0, IZ0 + 1.5, 27.3, 27.8, 1.6), (0.1, 0.3, 0.75))
P["OLED header"] = (box(46.4 - 5.1, 62.1 - 2.6, IZ0 + 3.1, 10.2, 2.5, 8.5), (0.15, 0.15, 0.15))

# 18650 holder 77 x 21 x 19, bottom strip, centred, on the front wall.
hx0 = 46.4 - 77 / 2
holder = box(hx0, IY0, IZ0, 77, 21, 19).cut(box(hx0 + 1.5, IY0 + 1.5, IZ0 + 1.5, 74, 18, 18))
P["18650 holder"] = (holder, (0.12, 0.12, 0.12))
P["18650 cell"] = (cyl(9.25, 65, V(46.4 - 32.5, IY0 + 10.5, IZ0 + 1.5 + 9.25), V(1, 0, 0)),
                   (0.1, 0.6, 0.25))

# TP4056 USB-C board 28 x 17 (worst case), front-left, USB-C facing the left wall.
ty = IY0 + 38.5
P["TP4056 PCB"] = (box(IX0, ty - 8.5, IZ0 + 0.3, 28, 17, 1.6), (0.1, 0.3, 0.75))
P["TP4056 USB-C"] = (box(IX0, ty - 4.5, IZ0 + 1.9, 7.4, 9.0, 3.2), (0.75, 0.75, 0.78))

# MT3608 boost 37 x 17, right of the OLED, running vertically.
mx0, my0 = 62.5, 24.0
P["MT3608 PCB"] = (box(mx0, my0, IZ0, 17, 37, 1.6), (0.1, 0.3, 0.75))
P["MT3608 trimpot"] = (box(mx0 + 2, my0 + 24, IZ0 + 1.6, 9.5, 9.5, 5), (0.15, 0.35, 0.9))

# SS12D00 slide switch, left wall, actuator out through the slot.
sy, sz = IY0 + 13.0, IZ0 + 25.0
P["Switch body"] = (box(IX0, sy - 4.3, sz - 1.8, 3.6, 8.6, 3.6), (0.15, 0.15, 0.15))
P["Switch lever"] = (box(IX0 - 1.8, sy - 0.75, sz - 0.75, 1.8, 1.5, 1.5), (0.9, 0.9, 0.9))

# NodeMCU v3 LoLin 58 x 31, back layer, components + headers towards the lid.
nx0, ny0, nz = 46.4 - 29, 26.0, 15.0
P["NodeMCU PCB"] = (box(nx0, ny0, nz, 58, 31, 1.6), (0.1, 0.1, 0.12))
P["NodeMCU ESP12"] = (box(nx0 + 41, ny0 + 7.5, nz + 1.6, 16, 16, 3.2), (0.75, 0.75, 0.78))
P["NodeMCU headers"] = (box(nx0 + 8, ny0, nz + 1.6, 38, 2.5, 8.5).fuse(
    box(nx0 + 8, ny0 + 28.5, nz + 1.6, 38, 2.5, 8.5)), (0.15, 0.15, 0.15))


# ---- Load the existing STLs -------------------------------------------------------------------
def load_mesh(name):
    m = Mesh.Mesh(os.path.join(HERE, name))
    return m


def mesh_to_solid(m):
    s = Part.Shape()
    s.makeShapeFromMesh(m.Topology, 0.05)
    return Part.makeSolid(s).removeSplitter()


case_mesh = load_mesh("wayglance_case.stl")
lid_mesh = load_mesh("wayglance_lid_strap.stl")
cam_mesh = load_mesh("wayglance_lid_actioncam.stl")

# ---- Collision check: every part vs the case, and parts vs each other -------------------------
case_solid = mesh_to_solid(case_mesh)
lid_solid = mesh_to_solid(lid_mesh)
lid_solid.translate(V(0, 0, LID_Z))
print("\nCollision check (overlap volume, mm3; 0 = clear):")
problems = 0
names = list(P)
for n in names:
    s = P[n][0]
    for other, oshape in (("case", case_solid), ("lid", lid_solid)):
        if n == "Switch lever" and other == "case":
            continue  # meant to sit in the wall slot; checked separately below
        v = s.common(oshape).Volume
        if v > 0.01:
            problems += 1
            print("  CLASH  %-16s x %-5s %.2f" % (n, other, v))
for i, a in enumerate(names):
    for b in names[i + 1:]:
        if a.split()[0] == b.split()[0]:
            continue
        if {a, b} == {"18650 holder", "18650 cell"}:
            continue
        v = P[a][0].common(P[b][0]).Volume
        if v > 0.01:
            problems += 1
            print("  CLASH  %-16s x %-16s %.2f" % (a, b, v))
lever_hit = P["Switch lever"][0].common(case_solid).Volume
print("  switch lever inside slot, touching case: %.2f" % lever_hit)
print("  %s" % ("ALL CLEAR" if problems == 0 else "%d clash(es)" % problems))


def gap(a, b):
    return a.distToShape(b)[0]


print("\nTightest gaps (mm):")
for a, b in (("18650 holder", None), ("TP4056 PCB", "OLED PCB"), ("MT3608 PCB", "OLED PCB"),
             ("NodeMCU headers", None), ("NodeMCU PCB", "OLED header"), ("NodeMCU PCB", "18650 holder")):
    sa = P[a][0]
    if b is None:
        if a == "18650 holder":
            posts = box(W, W, F + 20.5, 7, 7, 9.5).fuse(box(W + 88 - 7, W, F + 20.5, 7, 7, 9.5))
            print("  %-16s -> bottom screw posts : %.2f" % (a, gap(sa, posts)))
        else:
            print("  %-16s -> lid                : %.2f" % (a, gap(sa, lid_solid)))
    else:
        print("  %-16s -> %-18s: %.2f" % (a, b, gap(sa, P[b][0])))

# ---- GUI: coloured document + renders ---------------------------------------------------------
if App.GuiUp:
    import FreeCADGui as Gui
    doc = App.newDocument("WayglanceAssembly")

    def add_mesh(m, label, colour, transp, z=0.0, x=0.0):
        mm = m.copy()
        mm.translate(x, 0, z)
        o = doc.addObject("Mesh::Feature", label)
        o.Mesh = mm
        o.ViewObject.ShapeColor = colour
        o.ViewObject.Transparency = transp
        return o

    def add_parts(dz=0.0, dx=0.0, suffix=""):
        objs = []
        for n, (s, c) in P.items():
            sh = s.copy()
            sh.translate(V(dx, 0, dz))
            o = doc.addObject("Part::Feature", (n + suffix).replace(" ", "_"))
            o.Shape = sh
            o.ViewObject.ShapeColor = c
            objs.append(o)
        return objs

    ORANGE, GREY = (0.95, 0.55, 0.15), (0.6, 0.6, 0.65)
    case = add_mesh(case_mesh, "Case", ORANGE, 70)
    lid = add_mesh(lid_mesh, "Lid_strap", ORANGE, 70, z=LID_Z)
    parts = add_parts()
    nodemcu = [o for o in parts if o.Name.startswith("NodeMCU")]

    # Exploded set (hidden until its shot): case, front-layer parts, NodeMCU, lid, pulled apart in Z.
    ex_case = add_mesh(case_mesh, "Case_exploded", ORANGE, 0)
    ex_parts = add_parts(dz=45, suffix="_exploded")
    for o in ex_parts:
        if o.Name.startswith("NodeMCU"):
            o.Placement.Base = V(0, 0, 80)
    ex_lid = add_mesh(lid_mesh, "Lid_exploded", ORANGE, 0, z=LID_Z + 95)
    exploded = [ex_case, ex_lid] + ex_parts
    doc.recompute()
    view = Gui.ActiveDocument.ActiveView
    view.setCameraType("Orthographic")

    def look(cam_pos, up=(0, 1, 0)):
        """Camera placed in direction cam_pos from the model, Y up."""
        z = V(*cam_pos).normalize()
        x = V(*up).cross(z).normalize()
        y = z.cross(x)
        m = App.Matrix(x.x, y.x, z.x, 0, x.y, y.y, z.y, 0, x.z, y.z, z.z, 0, 0, 0, 0, 1)
        view.setCameraOrientation(App.Rotation(m).Q)

    def show(objs_on, case_t=0, lid_on=True, hide=()):
        for o in doc.Objects:
            o.ViewObject.Visibility = False
        for o in objs_on:
            o.ViewObject.Visibility = o not in hide
        case.ViewObject.Transparency = case_t
        lid.ViewObject.Visibility = lid_on and lid in objs_on

    def shot(name, cam_pos, *show_args, **show_kw):
        show(*show_args, **show_kw)
        Gui.Selection.clearSelection()
        look(cam_pos)
        view.fitAll()
        view.saveImage(os.path.join(OUT, name), 1600, 1100, "White")

    assembled = [case, lid] + parts
    shot("1_front_screen_side.png", (0.15, 0.2, -1), assembled)
    shot("2_front_3quarter.png", (-0.8, 0.5, -1.1), assembled)
    shot("3_xray_3quarter.png", (-0.8, 0.6, 1.2), assembled, case_t=75)
    shot("4_open_back_all_parts.png", (-0.15, 0.2, 1), assembled, lid_on=False)
    shot("5_open_back_front_layer.png", (-0.15, 0.2, 1), assembled, lid_on=False, hide=nodemcu)
    shot("6_side_usb_switch.png", (-1, 0.2, 0.25), assembled)
    shot("7_exploded.png", (-1.3, 0.8, 0.9), exploded)

    show(assembled, case_t=70)
    doc.saveAs(os.path.join(OUT, "wayglance_assembly.FCStd"))
    print("\nSaved renders + FCStd to", OUT)
    if os.environ.get("WAYGLANCE_QUIT"):
        App.closeDocument(doc.Name)
        Gui.getMainWindow().close()
