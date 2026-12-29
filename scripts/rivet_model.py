"""Rivet, the tracked robot of the desktop's assistants: our own model, made and baked here with Blender (pip install bpy).
python3 scripts/rivet_model.py <out dir> look|bake [size]      look: a picture of it; bake: rivet.bin + rivet_c.png (colour), rivet_n.png (normals), rivet_m.png (roughness, metal, light)
Units and joints are those of RobotPose (x right, y down, z to the one who looks); each part is built about its own joint."""
import bpy, bmesh, math, sys, struct, random
import numpy as np
from mathutils import Vector, Matrix
OUT, WHAT = sys.argv[1], sys.argv[2]; SIZE = int(sys.argv[3]) if len(sys.argv) > 3 else 1024
bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene; S.render.engine = 'CYCLES'; S.cycles.device = 'CPU'
rnd = random.Random(7); B = lambda x, y, z: Vector((x, -z, -y))
# ---------------------------------------------------------------- materials
def material(name, base, rough, metal=0., wear=0., dirt=.5, under=(.30, .27, .24), glow=0., bumps=.12, spot=0.):
    m = bpy.data.materials.new(name); m.use_nodes = True; t = m.node_tree; N = t.nodes; L = t.links; N.clear()
    def nd(k, **i):
        n = N.new(k)
        for a, v in i.items(): n.inputs[a.replace('_', ' ')].default_value = v
        return n
    def ma(op, a, b=None, c=None):
        n = N.new('ShaderNodeMath'); n.operation = op
        for i, v in enumerate((a, b, c)):
            if v is None: continue
            if isinstance(v, (int, float)): n.inputs[i].default_value = v
            else: L.new(v, n.inputs[i])
        return n.outputs[0]
    def ramp(v, a, b): n = N.new('ShaderNodeMapRange'); n.interpolation_type = 'SMOOTHSTEP'; L.new(v, n.inputs[0]); n.inputs[1].default_value = a; n.inputs[2].default_value = b; return n.outputs[0]
    def mix(f, a, b):
        n = N.new('ShaderNodeMix'); n.data_type = 'RGBA'
        if isinstance(f, (int, float)): n.inputs[0].default_value = f
        else: L.new(f, n.inputs[0])
        for i, v in ((6, a), (7, b)):
            if isinstance(v, tuple): n.inputs[i].default_value = (*v, 1)
            else: L.new(v, n.inputs[i])
        return n.outputs[2]
    co = N.new('ShaderNodeTexCoord').outputs['Object']
    def noise(scale, detail=6., stretch=None, seed=0.):
        n = nd('ShaderNodeTexNoise', Scale=scale, Detail=detail, Roughness=.62); mp = N.new('ShaderNodeMapping'); mp.inputs['Location'].default_value = (seed, seed * 2, seed * 3)
        if stretch: mp.inputs['Scale'].default_value = stretch
        L.new(co, mp.inputs[0]); L.new(mp.outputs[0], n.inputs['Vector']); return n.outputs[0]
    # edges: where a rounded normal leaves the true one
    bv = nd('ShaderNodeBevel', Radius=.75); bv.samples = 8; ge = N.new('ShaderNodeNewGeometry'); dt = N.new('ShaderNodeVectorMath'); dt.operation = 'DOT_PRODUCT'; L.new(bv.outputs[0], dt.inputs[0]); L.new(ge.outputs['Normal'], dt.inputs[1]); edge = ramp(ma('SUBTRACT', 1., dt.outputs['Value']), .02, .22)
    ao = nd('ShaderNodeAmbientOcclusion', Distance=5.); ao.samples = 16; occ = ao.outputs['AO']
    big, mid, fine = noise(.13, 5., None, 3.), noise(.55, 8., None, 11.), noise(3.2, 6., None, 5.)
    scr = ramp(noise(1.5, 3., (.16, 1., 3.2), 21.), .665, .69); scr2 = ramp(noise(1.7, 3., (2.6, 1., .12), 33.), .675, .70)
    chip = ramp(ma('ADD', ma('MULTIPLY', mid, .75), ma('MULTIPLY', fine, .32)), .665 - wear * .06, .69 - wear * .05)
    worn = ma('MAXIMUM', chip, ramp(ma('ADD', edge, ma('MULTIPLY', ma('SUBTRACT', mid, .5), 1.9)), .55, .72)); worn = ma('MULTIPLY', ma('MINIMUM', ma('ADD', worn, ma('MULTIPLY', ma('MAXIMUM', scr, scr2), .75)), 1.), min(1., wear * 1.6)) if wear else ma('MULTIPLY', edge, .35)
    tone = mix(ramp(big, .32, .70), tuple(c * .80 for c in base), tuple(min(1., c * 1.12) for c in base))
    if spot: tone = mix(ma('MULTIPLY', ramp(mid, .5, .72), spot), tone, tuple(c * .45 + .02 for c in base))
    rust = mix(ramp(fine, .4, .62), (.115, .042, .016), (.235, .095, .034)); bare = mix(ramp(ma('ADD', mid, ma('MULTIPLY', fine, .25)), .60, .74), rust if wear else under, under)
    col = mix(worn, tone, bare)
    # grime: in the corners, running down
    run = ma('MULTIPLY', ramp(noise(.8, 4., (1.6, 1.6, .10), 9.), .50, .74), .55); deep = ramp(occ, .92, .35); grime = ma('MULTIPLY', ma('MINIMUM', ma('ADD', ma('MULTIPLY', deep, .95), ma('MULTIPLY', run, ramp(mid, .3, .7))), 1.), dirt)
    col = mix(grime, col, (.030, .023, .017)); col = mix(ma('SUBTRACT', 1., ramp(occ, 0., .75)), col, (.004, .004, .004))
    ro = ma('ADD', ma('MULTIPLY', ma('SUBTRACT', fine, .5), .34), rough); ro = ma('ADD', ro, ma('MULTIPLY', grime, .30)); ro = ma('ADD', ro, ma('MULTIPLY', worn, .10)); ro = ma('MINIMUM', ma('MAXIMUM', ro, .05), 1.)
    me = ma('MULTIPLY', ma('ADD', metal, ma('MULTIPLY', worn, (1. - metal) * .55)), ma('SUBTRACT', 1., ma('MULTIPLY', grime, .85)))
    hgt = ma('SUBTRACT', ma('ADD', ma('MULTIPLY', mid, .35), ma('MULTIPLY', fine, .16)), ma('MULTIPLY', worn, .55)); bp = nd('ShaderNodeBump', Strength=bumps, Distance=.35); L.new(hgt, bp.inputs['Height']); L.new(bv.outputs[0], bp.inputs['Normal'])
    pr = N.new('ShaderNodeBsdfPrincipled'); L.new(col, pr.inputs['Base Color']); L.new(ro, pr.inputs['Roughness']); L.new(me, pr.inputs['Metallic']); L.new(bp.outputs[0], pr.inputs['Normal'])
    if glow: pr.inputs['Emission Color'].default_value = (*base, 1); pr.inputs['Emission Strength'].default_value = glow * 3
    em = N.new('ShaderNodeEmission'); cb = N.new('ShaderNodeCombineColor'); L.new(ro, cb.inputs[0]); L.new(me, cb.inputs[1]); cb.inputs[2].default_value = min(1., glow); o = N.new('ShaderNodeOutputMaterial'); im = N.new('ShaderNodeTexImage'); N.active = im
    PASS[name] = dict(real=lambda: L.new(pr.outputs[0], o.inputs[0]), c=lambda: (L.new(col, em.inputs[0]), L.new(em.outputs[0], o.inputs[0])), m=lambda: (L.new(cb.outputs[0], em.inputs[0]), L.new(em.outputs[0], o.inputs[0])), im=im); PASS[name]['real'](); M[name] = m
PASS, M = {}, {}
material('yellow', (.80, .36, .018), .40, wear=.62, dirt=.85); material('amber', (.62, .17, .012), .42, wear=.8, dirt=.9); material('cream', (.62, .56, .43), .45, wear=.7, dirt=.9)
material('dark', (.055, .058, .062), .46, .55, wear=.35, dirt=.6, under=(.36, .35, .33)); material('grey', (.20, .205, .205), .42, .75, wear=.3, dirt=.7, under=(.45, .43, .40)); material('steel', (.56, .55, .53), .27, 1., dirt=.55, bumps=.08, spot=.35)
material('rubber', (.026, .025, .024), .80, dirt=.35, bumps=.30, spot=.2); material('black', (.010, .010, .011), .35, dirt=0., bumps=.02); material('glass', (.006, .010, .016), .05, dirt=0., bumps=0.); material('coat', (.035, .030, .075), .10, dirt=0., bumps=0.)
material('cells', (.014, .030, .085), .16, .3, dirt=.3, bumps=.02); material('blue', (.10, .55, 1.), .3, dirt=0., glow=.75, bumps=0.); material('red', (.9, .06, .02), .3, dirt=0., glow=.7, bumps=0.); material('green', (.08, .8, .25), .3, dirt=0., glow=.7, bumps=0.); material('orange', (1., .28, .03), .3, dirt=0., glow=.8, bumps=0.)
# ---------------------------------------------------------------- shapes
PARTS = {}; CUR = None
def put(me, mat, mx=None):
    o = bpy.data.objects.new('o', me); me.materials.clear(); me.materials.append(M[mat]); S.collection.objects.link(o)
    if mx: o.matrix_world = mx
    PARTS[CUR].append(o); return o
def smooth(me, a=.6):
    for p in me.polygons: p.use_smooth = True
def box(x, y, z, w, h, d, mat, b=.6, seg=3, rot=None):
    bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1.); bmesh.ops.scale(bm, vec=(w * 2, d * 2, h * 2), verts=bm.verts); bmesh.ops.bevel(bm, geom=bm.edges[:] + bm.verts[:], offset=min(b, w * .95, h * .95, d * .95), segments=seg, profile=.5, affect='EDGES'); me = bpy.data.meshes.new('b'); bm.to_mesh(me); bm.free(); smooth(me)
    mx = Matrix.Translation(B(x, y, z)); return put(me, mat, mx @ rot if rot else mx)
def lathe(a, b, prof, mat, n=32):
    """prof: how far along (units), radius"""
    a, b = B(*a), B(*b); w = (b - a); l = w.length; w.normalize(); q = w.to_track_quat('Z', 'Y').to_matrix().to_4x4(); vs, fs = [], []
    for t, r in prof:
        for j in range(n): an = 2 * math.pi * j / n; vs.append((math.cos(an) * r, math.sin(an) * r, t * l))
    for i in range(len(prof) - 1):
        for j in range(n): k = (j + 1) % n; fs.append((i * n + j, i * n + k, (i + 1) * n + k, (i + 1) * n + j))
    me = bpy.data.meshes.new('l'); me.from_pydata(vs, [], fs); me.validate(); bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4); bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    for e in bm.edges:
        if len(e.link_faces) == 2 and e.calc_face_angle(0) > .62: e.smooth = False
    for f in bm.faces: f.smooth = True
    bm.to_mesh(me); bm.free(); return put(me, mat, Matrix.Translation(a) @ q)
def drum(a, b, r, mat, n=28, c=.10): return lathe(a, b, [(0, 0), (0, r * (1 - c)), (c * .5, r * (1 - c * .3)), (c, r), (1 - c, r), (1 - c * .5, r * (1 - c * .3)), (1, r * (1 - c)), (1, 0)], mat, n)
def ball(x, y, z, r, mat, n=16, sq=(1, 1, 1)):
    bm = bmesh.new(); bmesh.ops.create_uvsphere(bm, u_segments=n, v_segments=n * 2 // 3, radius=r); me = bpy.data.meshes.new('s'); bm.to_mesh(me); bm.free(); smooth(me); return put(me, mat, Matrix.Translation(B(x, y, z)) @ Matrix.Diagonal((sq[0], sq[2], sq[1], 1)))
def tube(pts, r, mat, n=8, res=5):
    c = bpy.data.curves.new('c', 'CURVE'); c.dimensions = '3D'; c.bevel_depth = r; c.bevel_resolution = n // 4; c.resolution_u = res; c.use_fill_caps = True; s = c.splines.new('NURBS'); s.points.add(len(pts) - 1); s.use_endpoint_u = True; s.order_u = min(4, len(pts))
    for i, p in enumerate(pts): v = B(*p[:3]); s.points[i].co = (*v, 1); s.points[i].radius = p[3] if len(p) > 3 else 1.
    o = bpy.data.objects.new('t', c); S.collection.objects.link(o); bpy.context.view_layer.update(); me = bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(o); smooth(me); return put(me, mat)
def bolt(x, y, z, d, r=.75, mat='steel'):
    """a hexagonal head that looks along d"""
    v = Vector(d).normalized(); e = (x + v[0] * r * .8, y + v[1] * r * .8, z + v[2] * r * .8); lathe((x, y, z), e, [(0, 0), (0, r * 1.35), (.35, r * 1.35), (.36, r), (.85, r), (1, r * .8), (1, 0)], mat, 6 if r > .6 else 5)
def part(n): global CUR; CUR = n; PARTS[n] = []
# ---------------------------------------------------------------- 0 the case
part(0); W, D = 18.2, 14.6
# a square case: a lower and an upper shell with a cream band between, plates on every side, corner irons, a heavy frame round the front
box(0, 4.6, 0, W, 8.4, D, 'yellow', 1.7, 5); box(0, 21.4, 0, W, 7.6, D, 'yellow', 1.7, 5); box(0, 13.2, 0, W + .25, 1.9, D + .25, 'cream', .5, 3); box(0, 13.2, 0, W - .8, 4, D - .8, 'black', .5, 2)
for sx in (-1, 1):
    for sz in (-1, 1):
        for y in (-1.6, 26.8): box(sx * (W - 2.0), y, sz * (D - 2.0), 2.6, 2.6, 2.6, 'dark', .9, 4); bolt(sx * (W - 2.2), y, sz * (D + .55), (0, 0, sz), .7); bolt(sx * (W + .55), y, sz * (D - 2.2), (sx, 0, 0), .7)
    for y in (18.6, 24.6): box(sx * W, y, 0, .5, 1.6, 8.6, 'amber', .35, 3); [bolt(sx * (W + .4), y, z, (sx, 0, 0), .45) for z in (-7, 7)]
    box(sx * W, 21.6, 0, .35, .5, 9.6, 'black', .2, 2)
box(0, -4.6, 0, W - 2.4, 1.1, D - 2.0, 'dark', .8, 4); lathe((0, -5.2, -1), (0, -9.4, -1), [(0, 9.2), (.2, 9.2), (.25, 8.2), (.6, 6.6), (1, 5.4), (1, 0)], 'grey', 40)
for i in range(8): a = i * math.tau / 8 + .2; bolt(math.sin(a) * 8.6, -5.6, math.cos(a) * 8.6 - 1, (0, -1, 0), .5)
for sx in (-1, 1): box(sx * 12.8, -5.9, 5.4, 2.2, .5, 4.4, 'steel', .4, 3); tube([(sx * 12.8, -5.6, -9), (sx * 12.8, -8.6, -9), (sx * 12.8, -8.6, -2), (sx * 12.8, -5.6, -2)], .6, 'steel', 8, 6)
# the front: a tool drawer below, the instruments above
box(0, 21.6, D + .2, 14.6, 5.0, .9, 'yellow', .7, 4); box(0, 21.6, D - .1, 15.3, 5.7, .7, 'black', .5, 2); drum((-7.4, 21.4, D + 2.6), (7.4, 21.4, D + 2.6), .85, 'steel', 16, .04)
for sx in (-1, 1): box(sx * 7.4, 21.4, D + 1.5, .8, 1.2, 1.4, 'dark', .4, 3); [bolt(sx * 13.2, 21.6 + q * 3.7, D + 1.05, (0, 0, 1), .5) for q in (-1, 1)]
for i in range(5): box(-9.6 + i * 4.8, 25.6, D + 1.1, .9, 1.0, .2, 'black', .15, 1, Matrix.Rotation(.5, 4, 'Y'))
box(0, 5.0, D + .2, 14.8, 6.0, 1.3, 'dark', .9, 4); box(0, 5.0, D + 1.4, 13.6, 4.9, .5, 'grey', .4, 3)
F = D + 1.8
for sx in (-1, 1):
    for sy in (-1, 1): bolt(sx * 12.5, 5.0 + sy * 3.9, F, (0, 0, 1), .5)
lathe((-7.4, 4.8, F), (-7.4, 4.8, F + 2.4), [(0, 0), (0, 4.4), (.55, 4.4), (.75, 4.1), (1, 3.8), (1, 3.2), (.62, 3.1), (.62, 0)], 'steel', 36); ball(-7.4, 4.8, F + 1.35, 3.1, 'cream', 20, (1, 1, .08)); tube([(-7.4, 4.8, F + 1.8), (-5.6, 3.0, F + 1.8)], .18, 'red'); ball(-7.4, 4.8, F + 1.75, .45, 'black', 10)
for i in range(9): a = -2.2 + i * .55; tube([(-7.4 + math.sin(a) * 2.2, 4.8 - math.cos(a) * 2.2, F + 1.65), (-7.4 + math.sin(a) * 2.7, 4.8 - math.cos(a) * 2.7, F + 1.65)], .12, 'black', 4)
for i in range(4): box(4.6, 1.8 + i * 1.7, F, 6.4, .5, .4, 'black', .3, 2); box(4.6, 1.45 + i * 1.7, F + .5, 6.5, .3, .4, 'grey', .15, 2, Matrix.Rotation(.5, 4, 'X'))
for i, m in enumerate(('green', 'orange', 'red')): lathe((1.4 + i * 3.2, 8.7, F), (1.4 + i * 3.2, 8.7, F + 1.2), [(0, 1.05), (.7, 1.0), (.7, .75)], 'steel', 14); ball(1.4 + i * 3.2, 8.7, F + .7, .75, m, 12)
for sx in (-1, 1):
    lathe((sx * 17.4, 5, 0), (sx * 20.9, 5, 0), [(0, 6.2), (.3, 6.2), (.36, 5.0), (.86, 4.8), (1, 4.0), (1, 0)], 'dark', 32)
    for i in range(6): a = i * math.tau / 6; bolt(sx * 18.4, 5 + math.sin(a) * 5.6, math.cos(a) * 5.6, (sx, 0, 0), .5)
    tube([(sx * 7, -4.4, -8), (sx * 9.5, -9, -9), (sx * 5.6, -13, -6), (sx * 2.6, -15, -3)], .72, 'rubber', 8, 6); drum((sx * 7, -6.6, -8), (sx * 7, -4.4, -8), 1.25, 'steel', 12); tube([(sx * 18, -1, 9), (sx * 19.6, 1, 10.4), (sx * 19.8, 8, 10.6), (sx * 18, 11, 9.4)], .5, 'rubber', 8, 6)
# the pack on its back with the folded panel and a pipe
box(0, 11, -17.0, 11, 9.8, 3.6, 'grey', 1.3, 4); box(0, 10, -22.6, 12.6, 10.6, .5, 'steel', .3, 2, Matrix.Rotation(.12, 4, 'X'))
for i in range(4):
    for j in range(3): box(-9.2 + i * 6.13, 3.2 + j * 6.8, -23.6 + (j - 1) * -.8 - .0, 2.85, 3.2, .3, 'cells', .15, 1, Matrix.Rotation(.12, 4, 'X'))
tube([(14.6, 22, -14), (14.8, 14, -17), (14.8, 2, -17), (14.8, -8, -17), (16, -10, -17.6)], 1.25, 'steel', 12, 6)
box(0, 30.4, 0, 14.4, 1.8, 11, 'dark', .9, 4); box(0, 32.4, 0, 11, 1.6, 9.6, 'black', .5, 2); box(0, 34.6, 0, 9.4, 3.4, 9.4, 'grey', 1.5, 4); drum((-19.4, 37, 0), (19.4, 37, 0), 3.7, 'steel', 28, .06)
for sx in (-1, 1): lathe((sx * 10, 37, 0), (sx * 18.6, 37, 0), [(0, 4.4), (.0, 5.4), (.3, 5.4), (.36, 4.7), (.8, 4.7), (.86, 5.6), (1, 5.6), (1, 0)], 'dark', 28); [bolt(sx * 8.2, 34.6, z, (sx * .2, 0, 1 if z > 0 else -1), .7) for z in (-9.4, 9.4)]
lathe((0, -8.6, -1), (0, -19, -1), [(0, 3.2)] + [v for i in range(7) for v in ((.03 + i * .138, 2.7), (.055 + i * .138, 3.9), (.10 + i * .138, 3.9), (.125 + i * .138, 2.7))] + [(1, 3.)], 'rubber', 24)
# ---------------------------------------------------------------- 1 the head, about the top of the neck
part(1); lathe((0, 2.2, 0), (0, -3.4, 0), [(0, 0), (0, 4.2), (.5, 4.4), (.6, 3.4), (1, 3.4), (1, 0)], 'steel', 24); box(0, -6.4, -1, 5.2, 3.6, 6, 'dark', 1.4, 4); box(0, -11.2, -2, 3.2, 4.4, 7.4, 'yellow', 1.4, 4); drum((-8, -6.2, -3), (8, -6.2, -3), 1.7, 'steel', 18)
for sx in (-1, 1): tube([(sx * 2.6, .5, -4), (sx * 6.4, -5.4, -7)], .62, 'steel'); tube([(sx * 3.4, -.8, -4.6), (sx * 5.2, -3.6, -6)], 1.1, 'dark')
bolt(0, -10.8, 5.4, (0, 0, 1), .8)
def eye(x, r):
    y = -10.2; q = lambda z: (x, y, z); L = lambda z0, z1, prof, mat, n=44: lathe(q(z0), q(z1), [((z - z0) / (z1 - z0), rr * r) for z, rr in prof], mat, n)
    L(-12, 13, [(-12, 0), (-12, .52), (-11.4, .62), (-9, .66), (-8.8, .80), (-3.4, .86), (-3.2, .99), (-2.6, 1.02), (2.8, 1.02), (3.2, 1.0)], 'grey'); L(3.2, 6.2, [(3.2, 1.0), (3.2, 1.07), (3.6, 1.10), (5.8, 1.10), (6.2, 1.07), (6.2, 1.0)], 'yellow'); L(6.2, 14, [(6.2, 1.01), (12.6, 1.05), (13.4, 1.04), (13.8, .99), (13.4, .92), (12.2, .895)], 'dark')
    # inside: threads, the ring of the lens, its coated glass, the blades behind
    L(4, 12.4, [(12.2, .90)] + [(12.2 - i * .55 - k * .27, .88 - .012 * i - .035 * k) for i in range(6) for k in (0, 1)] + [(8.6, .76)], 'black'); L(7, 9.6, [(8.8, .80), (9.4, .76), (9.3, .70), (8.4, .67)], 'steel'); L(3, 9.4, [(8.5, .68), (8.75, .60), (9.0, .46), (9.18, .28), (9.25, .10), (9.26, 0)], 'glass', 40)
    L(3, 11, [(9.20, .375), (9.32, .375), (9.30, .345), (9.22, .345)], 'blue', 40)
    for i in range(10): a = i * math.tau / 10 + .3; bolt(x + math.sin(a) * r * .925, y - math.cos(a) * r * .925, 13.2, (0, 0, 1), .38)
    for i in range(4): a = i * math.tau / 4 + .78; bolt(x + math.sin(a) * r * 1.0, y - math.cos(a) * r * 1.0, .2, (math.sin(a), -math.cos(a), 0), .6)
    for i in range(12): a = i * math.tau / 12; box(x + math.sin(a) * r * .845, y - math.cos(a) * r * .845, -6.1, .5, .5, 2.2, 'black', .2, 1)
    # a brow over it
    n = 9; vs, fs = [], []
    for i in range(n + 1):
        a = -1.05 + 2.1 * i / n
        for rr, z in ((1.08, 2), (1.10, 16.4), (1.16, 16.4), (1.15, 2)): vs.append(B(x + math.sin(a) * r * rr, y - math.cos(a) * r * rr, z - (abs(a) ** 2) * 1.8 * (z > 5)))
    for i in range(n):
        for k in range(4): fs.append((i * 4 + k, i * 4 + (k + 1) % 4, i * 4 + 4 + (k + 1) % 4, i * 4 + 4 + k))
    fs += [(0, 1, 2, 3), (n * 4 + 3, n * 4 + 2, n * 4 + 1, n * 4)]; me = bpy.data.meshes.new('w'); me.from_pydata([tuple(v) for v in vs], [], fs); put(me, 'yellow')
eye(-10.8, 9.4); eye(10.2, 8.0); tube([(13.6, -17.6, -5), (15.4, -23, -6), (16.6, -29, -6.4)], .34, 'steel', 6); drum((13.4, -16.6, -5), (14, -19.4, -5.2), 1.1, 'dark', 12); tube([(-9, -4, -11), (-4, -1, -13), (2, -4, -11), (9, -4.6, -11)], .6, 'rubber', 8, 6)
# ---------------------------------------------------------------- 2, 3, 4 an arm
part(2); ball(0, 0, 0, 4.1, 'dark', 24); drum((-4.9, 0, 0), (4.9, 0, 0), 2.1, 'steel', 18); drum((0, 1, 0), (0, 14, 0), 1.9, 'steel', 18); box(0, 6.8, 0, 3.1, 4.4, 3.1, 'yellow', 1.0, 4); box(0, 6.8, 3.0, 1.9, 2.9, .5, 'dark', .3, 2); bolt(0, 4.8, 3.4, (0, 0, 1), .5); bolt(0, 8.8, 3.4, (0, 0, 1), .5)
drum((-3.7, 14.4, 0), (3.7, 14.4, 0), 2.7, 'dark', 22); bolt(3.7, 14.4, 0, (1, 0, 0), 1.0); bolt(-3.7, 14.4, 0, (-1, 0, 0), 1.0); tube([(-2.2, 2, -2.8), (-2.6, 7, -4.6), (-1.6, 13, -3.2)], .5, 'rubber', 8, 6)
part(3)
for s in (-1, 1): drum((s * 1.5, 0, 0), (s * 1.5, 11, 0), .85, 'steel', 14, .05); box(s * 2.0, 0, 0, .6, 2.0, 2.0, 'grey', .5, 3)
box(0, 7, 0, 3.2, 3.2, 2.9, 'amber', .9, 4); [box(0, 5.2 + i * 1.8, 2.8, 2.2, .35, .35, 'black', .15, 1) for i in range(3)]; drum((0, 10.4, 0), (0, 13.2, 0), 3.4, 'dark', 26); lathe((0, 11.2, 0), (0, 12.4, 0), [(0, 3.4), (0, 3.7), (1, 3.7), (1, 3.4)], 'steel', 26); box(0, 14.6, 0, 4.2, 1.5, 2.8, 'grey', .7, 3)
tube([(1.2, 1, -2.2), (2.6, 6, -4.2), (1.4, 12, -3)], .42, 'rubber', 8, 6)
part(4); drum((0, 0, -1.4), (0, 0, 1.4), 1.25, 'steel', 14); box(.95, 2.1, 0, .72, 2.1, 1.1, 'grey', .4, 3, Matrix.Rotation(.42, 4, 'Y')); drum((1.75, 4.1, -1.15), (1.75, 4.1, 1.15), .95, 'steel', 12); box(1.15, 6.3, 0, .62, 2.4, 1.0, 'grey', .35, 3, Matrix.Rotation(-.30, 4, 'Y')); box(.25, 7.2, 0, .42, 1.6, .9, 'rubber', .25, 2, Matrix.Rotation(-.36, 4, 'Y'))
# ---------------------------------------------------------------- 5 a track's frame, 6 a wheel, 7 the lids, 8 the lamp, 9 one link of the track
part(5); box(0, 39, 0, 4.4, 4.2, 15.6, 'dark', 1.2, 4); box(4.7, 38.6, 0, .7, 2.9, 9.4, 'yellow', .5, 3); [bolt(5.4, 38.6 + sy * 1.7, z, (1, 0, 0), .5) for sy in (-1, 1) for z in (-8, 0, 8)]; box(5.6, 38.6, 0, .3, .6, 5, 'black', .2, 1)
for z in (-9, 0, 9): drum((-5.6, 45.9, z), (5.6, 45.9, z), 2.5, 'steel', 20); box(4.9, 43.2, z, .5, 2.4, .9, 'grey', .3, 2)
for z in (-6, 6): drum((-4.8, 32.0, z), (4.8, 32.0, z), 1.7, 'steel', 16)
part(6); lathe((-5.3, 0, 0), (5.3, 0, 0), [(0, 0), (.02, 2.8), (.06, 2.8), (.07, 6.4), (.0, 7.0), (.01, 8.1), (.12, 8.3), (.88, 8.3), (.99, 8.1), (1, 7.0), (.93, 6.4), (.94, 2.8), (.98, 2.8), (1, 0)], 'grey', 40)
for s in (-1, 1):
    lathe((s * 4.4, 0, 0), (s * 6.7, 0, 0), [(0, 2.8), (.5, 2.7), (.8, 2.1), (1, 1.6), (1, 0)], 'steel', 20)
    for i in range(6): a = i * math.tau / 6; drum((s * 4.35, math.cos(a) * 4.7, math.sin(a) * 4.7), (s * 4.75, math.cos(a) * 4.7, math.sin(a) * 4.7), 1.15, 'black', 14); bolt(s * 4.5, math.cos(a + .52) * 5.4, math.sin(a + .52) * 5.4, (s, 0, 0), .45)
part(7)
for x, r in ((-10.8, 9.4), (10.2, 8.0)):
    for s in (-1, 1): box(x, -10.2 + s * r * .43, 11.4, r * .80, r * .42, .35, 'dark', .25, 2); box(x, -10.2 + s * r * .06, 11.8, r * .74, .3, .3, 'steel', .15, 1)
part(8); ball(16.7, -30, -6.5, 1.5, 'orange', 16); lathe((16.6, -28, -6.4), (16.6, -29.4, -6.4), [(0, .6), (.4, 1.3), (1, 1.4)], 'steel', 12)
part(9); box(0, 0, 0, 6.3, 1.0, 2.05, 'rubber', .4, 3); box(-3.2, 1.35, 0, 2.7, .75, .75, 'rubber', .35, 3); box(3.2, 1.35, 0, 2.7, .75, .75, 'rubber', .35, 3); box(0, -1.2, 0, 1.2, .6, 1.0, 'dark', .3, 2); drum((-6.5, 0, 2.2), (6.5, 0, 2.2), .55, 'steel', 8)
# ---------------------------------------------------------------- one object of it all: the parts stand apart, each knows its own
APART = 70.; objs = []
for n, l in PARTS.items():
    bpy.ops.object.select_all(action='DESELECT')
    for o in l: o.select_set(True)
    bpy.context.view_layer.objects.active = l[0]; bpy.ops.object.join(); o = bpy.context.object; bpy.ops.object.transform_apply(location=True, rotation=True, scale=True); a = o.data.attributes.new('part', 'INT', 'FACE'); a.data.foreach_set('value', [n] * len(o.data.polygons)); o.name = f'p{n}'; objs.append(o)
if WHAT in ('look', 'still'):
    F = lambda n, m: (lambda o: (setattr(o, 'matrix_world', m), S.collection.objects.link(o)))(bpy.data.objects.new('i', bpy.data.objects[f'p{n}'].data))
    C = Matrix(((1, 0, 0), (0, 0, -1), (0, -1, 0))).to_4x4()
    def T(x, y, z, yaw=0, pitch=0, roll=0):
        cy, sy, cp, sp, cr, sr = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch), math.cos(roll), math.sin(roll); m = Matrix(((cr, -sr, 0), (sr, cr, 0), (0, 0, 1))) @ Matrix(((1, 0, 0), (0, cp, -sp), (0, sp, cp))) @ Matrix(((cy, 0, sy), (0, 1, 0), (-sy, 0, cy))); return Matrix.Translation((x, y, z)) @ m.to_4x4()
    P = lambda n, m: F(n, C @ m @ C)
    root = T(0, 0, 0, -.42); P(0, root); h = root @ T(0, -18, -1, .2, 0, .05); P(1, h); P(8, h)
    for s in (-1, 1):
        j = root @ T(s * 25.5, 0, 0, math.pi if s < 0 else 0); P(5, j)
        for z in (-17, 17): P(6, j @ T(0, 39, z))
        r = 9.6; al = 68 + 2 * math.pi * r; n = 26
        for i in range(n):
            q = i / n * al
            if q < 34: y, z, a = 39 + r, 17 - q, 0
            elif q < 34 + math.pi * r: b = (q - 34) / r; y, z, a = 39 + math.cos(b) * r, -17 - math.sin(b) * r, -b
            elif q < 68 + math.pi * r: y, z, a = 39 - r, -17 + q - 34 - math.pi * r, math.pi
            else: b = (q - 68 - math.pi * r) / r; y, z, a = 39 - math.cos(b) * r, 17 + math.sin(b) * r, math.pi - b
            P(9, j @ T(0, y, z, 0, a))
        up = root @ T(s * 23.6, 5, 0, 0, .1, -s * (2.4 if s > 0 else .16)); P(2, up); lo = up @ T(0, 14.4, 0, 0, .5, -s * (.6 if s > 0 else 0)); P(3, lo)
        for f in range(3): q = -1 if f == 2 else 1; P(4, lo @ T(q * 2.6, 15.6, 0 if f == 2 else (f - .5) * 3.2, math.pi if f == 2 else 0, 0, -q * .35))
    for o in objs: o.hide_render = True
    if WHAT == 'look': bpy.ops.mesh.primitive_plane_add(size=900, location=(0, 0, -50.8)); fl = bpy.data.materials.new('f'); fl.use_nodes = True; fl.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value = (.25, .28, .33, 1); fl.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value = .5; bpy.context.object.data.materials.append(fl)
    def area(loc, size, power, col): l = bpy.data.lights.new('l', 'AREA'); l.energy = power; l.size = size; l.color = col; o = bpy.data.objects.new('l', l); o.location = loc; o.rotation_euler = (-Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); S.collection.objects.link(o)
    area((-130, -150, 150), 90, 620000, (1., .95, .88)); area((170, -60, 60), 70, 200000, (.75, .85, 1.)); area((40, 160, 120), 80, 330000, (.8, .9, 1.))
    w = bpy.data.worlds.new('w'); S.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.35, .42, .52, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .35
    c = bpy.data.cameras.new('c'); o = bpy.data.objects.new('c', c); o.location = (0, -420, 45); o.rotation_euler = (Vector((0, 0, 0)) - o.location).to_track_quat('-Z', 'Y').to_euler(); c.lens = 110; S.collection.objects.link(o); S.camera = o; c.clip_end = 5000
    S.render.resolution_x = S.render.resolution_y = SIZE; S.cycles.samples = 40; S.cycles.use_denoising = True; S.view_settings.view_transform = 'AgX'; S.view_settings.look = 'AgX - Medium High Contrast'; S.render.film_transparent = WHAT == 'still'; S.render.image_settings.color_mode = 'RGBA'; S.render.filepath = f'{OUT}/{WHAT}.png'; bpy.ops.render.render(write_still=True); sys.exit()
for o in objs: o.location.x = APART * int(o.name[1:])
bpy.ops.object.select_all(action='DESELECT'); [o.select_set(True) for o in objs]; bpy.context.view_layer.objects.active = objs[0]; bpy.ops.object.join(); bpy.ops.object.transform_apply(location=True); o = bpy.context.object; me = o.data
bpy.ops.object.modifier_add(type='TRIANGULATE'); bpy.ops.object.modifier_apply(modifier=o.modifiers[0].name); print('tris', len(me.polygons))
if not me.uv_layers: me.uv_layers.new(name='u')
bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.smart_project(angle_limit=math.radians(62), island_margin=.0016, area_weight=.2, scale_to_bounds=False); bpy.ops.object.mode_set(mode='OBJECT')
S.cycles.samples = 24; S.render.bake.margin = 6
for k, kind in (('c', 'EMIT'), ('m', 'EMIT'), ('n', 'NORMAL')):
    img = bpy.data.images.new(k, SIZE, SIZE, float_buffer=False); img.colorspace_settings.name = 'sRGB' if k == 'c' else 'Non-Color'
    for q in PASS.values(): q['im'].image = img; q['real' if k == 'n' else k]()
    if k == 'n': S.render.bake.normal_space = 'OBJECT'; bpy.ops.object.bake(type='NORMAL', normal_space='OBJECT')
    else: bpy.ops.object.bake(type='EMIT')
    img.filepath_raw = f'{OUT}/rivet_{k}.png'; img.file_format = 'PNG'; img.save(); print('baked', k, flush=True)
# places as 16 bit whole numbers (1/256 of a unit), uv as 0..65535, one index list for each part
part_of = np.zeros(len(me.polygons), int); me.attributes['part'].data.foreach_get('value', part_of); vi = np.zeros(len(me.loops), int); me.loops.foreach_get('vertex_index', vi); co = np.zeros(len(me.vertices) * 3); me.vertices.foreach_get('co', co); co = co.reshape(-1, 3); uv = np.zeros(len(me.loops) * 2); me.uv_layers[0].data.foreach_get('uv', uv); uv = uv.reshape(-1, 2)
out = bytearray(b'RVT1' + struct.pack('<i', len(PARTS)))
for n in sorted(PARTS):
    L = (np.nonzero(part_of == n)[0][:, None] * 3 + np.arange(3)).ravel(); p = co[vi[L]].copy(); p[:, 0] -= APART * n; q = np.stack([p[:, 0], -p[:, 2], -p[:, 1]], 1); rows = np.concatenate([np.round(q * 256).astype(int), np.round(uv[L] * 65535).astype(int)], 1); u, ix = np.unique(rows, axis=0, return_inverse=True); ix = ix.ravel(); assert len(u) < 65536 and abs(u[:, :3]).max() < 32768
    out += struct.pack('<iii', n, len(u), len(ix)) + np.concatenate([u[:, :3].astype('<i2').view('<u2'), u[:, 3:].astype('<u2')], 1).tobytes() + ix.astype('<u2').tobytes(); print(n, len(u), len(ix) // 3)
open(OUT + '/rivet.bin', 'wb').write(out)
