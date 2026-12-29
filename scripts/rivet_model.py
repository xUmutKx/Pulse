"""Rivet, the tracked robot of the desktop's assistants: our own model, made and baked here with Blender (pip install bpy).
python3 scripts/rivet_model.py <out dir> look|bake [size]      look: a picture of it; bake: rivet.bin + rivet_c.png (colour without paint), rivet_p.png (how much paint), rivet_n.png (normals), rivet_m.png (roughness, metal, light)
Units and joints are those of RobotPose (x right, y down, z to the one who looks); each part is built about its own joint."""
import bpy, bmesh, math, os, sys, struct, random
import numpy as np
from mathutils import Vector, Matrix
COAT = os.environ.get('COAT', 'sea'); OUT, WHAT = sys.argv[1], sys.argv[2]; SIZE = int(sys.argv[3]) if len(sys.argv) > 3 else 1024
bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene; S.render.engine = 'CYCLES'; S.cycles.device = 'CPU'
rnd = random.Random(7); B = lambda x, y, z: Vector((x, -z, -y))
# ---------------------------------------------------------------- materials
def material(name, base, rough, metal=0., wear=0., dirt=.5, under=(.30, .27, .24), glow=0., bumps=.12, spot=0., rusty=.75):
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
    worn = ma('MAXIMUM', chip, ramp(ma('ADD', edge, ma('MULTIPLY', ma('SUBTRACT', mid, .5), 1.9)), .55, .72)); worn = ma('MULTIPLY', ma('MINIMUM', ma('ADD', worn, ma('MAXIMUM', scr, scr2)), 1.), min(1., wear * 1.6)) if wear else ma('MULTIPLY', edge, .35)
    tone = mix(ramp(big, .32, .70), tuple(c * .80 for c in base), tuple(min(1., c * 1.12) for c in base))
    if name == 'paint': TONE.append(tone.node)
    if spot: tone = mix(ma('MULTIPLY', ramp(mid, .5, .72), spot), tone, tuple(c * .45 + .02 for c in base))
    rust = mix(ramp(fine, .4, .62), (.115, .042, .016), (.235, .095, .034)); bare = mix(ramp(ma('ADD', mid, ma('MULTIPLY', fine, .25)), .60, .74), rust if wear else under, under)
    col = mix(worn, tone, bare)
    # grime: in the corners, running down
    run = ma('MULTIPLY', ramp(noise(.8, 4., (1.6, 1.6, .10), 9.), .50, .74), .55); deep = ramp(occ, .92, .35)
    sep = N.new('ShaderNodeSeparateXYZ'); L.new(co, sep.inputs[0]); low = ma('MULTIPLY', ramp(ma('ADD', sep.outputs[2], ma('MULTIPLY', ma('SUBTRACT', mid, .5), 26.)), -14., -34.), .72)
    grime = ma('MULTIPLY', ma('MINIMUM', ma('ADD', ma('MULTIPLY', deep, .95), ma('MAXIMUM', ma('MULTIPLY', run, ramp(mid, .3, .7)), low)), 1.), dirt)
    col = mix(grime, col, (.060, .043, .028)); col = mix(ma('SUBTRACT', 1., ramp(occ, 0., .75)), col, (.004, .004, .004))
    if dirt > .3:
        runs = ma('MULTIPLY', ramp(noise(1.1, 5., (1.5, 1.5, .07), 41.), .47, .64), ramp(noise(.28, 4., None, 17.), .36, .56)); blot = ramp(ma('ADD', noise(.24, 7., None, 51.), ma('MULTIPLY', deep, .14)), .545, .64)
        ru = ma('MULTIPLY', ma('MINIMUM', ma('ADD', ma('MULTIPLY', runs, .75), ma('MULTIPLY', blot, .8)), 1.), rusty); col = mix(ru, col, mix(ramp(fine, .35, .65), (.070, .022, .008), (.30, .105, .028)))
        soot = ma('MULTIPLY', ramp(noise(.10, 5., None, 71.), .50, .72), .62 * dirt); col = mix(soot, col, (.028, .023, .019))
        sn = N.new('ShaderNodeSeparateXYZ'); L.new(ge.outputs['Normal'], sn.inputs[0]); dust = ma('MULTIPLY', ma('MULTIPLY', ramp(sn.outputs[2], .25, .95), ramp(ma('ADD', mid, ma('MULTIPLY', deep, .4)), .30, .72)), .80); col = mix(dust, col, mix(ramp(fine, .3, .7), (.20, .150, .095), (.31, .245, .165)))
        film = ma('MULTIPLY', ramp(big, .35, .75), .20); col = mix(film, col, (.24, .19, .13)); grime = ma('MINIMUM', ma('ADD', ma('ADD', grime, ma('MULTIPLY', ru, .8)), ma('ADD', ma('MULTIPLY', soot, .7), dust)), 1.)
    ro = ma('ADD', ma('MULTIPLY', ma('SUBTRACT', fine, .5), .34), rough); ro = ma('ADD', ro, ma('MULTIPLY', grime, .30)); ro = ma('ADD', ro, ma('MULTIPLY', worn, .10)); ro = ma('MINIMUM', ma('MAXIMUM', ro, .05), 1.)
    me = ma('MULTIPLY', ma('ADD', metal, ma('MULTIPLY', worn, (1. - metal) * .55)), ma('SUBTRACT', 1., ma('MULTIPLY', grime, .85)))
    dent = ma('MULTIPLY', noise(.17, 2., None, 61.), 5.5 if dirt > .6 else 0.); hgt = ma('SUBTRACT', ma('ADD', dent, ma('ADD', ma('MULTIPLY', mid, .35), ma('MULTIPLY', fine, .16))), ma('MULTIPLY', worn, .7)); bp = nd('ShaderNodeBump', Strength=bumps, Distance=.35); L.new(hgt, bp.inputs['Height']); L.new(bv.outputs[0], bp.inputs['Normal'])
    pr = N.new('ShaderNodeBsdfPrincipled'); L.new(col, pr.inputs['Base Color']); L.new(ro, pr.inputs['Roughness']); L.new(me, pr.inputs['Metallic']); L.new(bp.outputs[0], pr.inputs['Normal'])
    if glow: pr.inputs['Emission Color'].default_value = (*base, 1); pr.inputs['Emission Strength'].default_value = glow * 3
    em = N.new('ShaderNodeEmission'); cb = N.new('ShaderNodeCombineColor'); L.new(ro, cb.inputs[0]); L.new(me, cb.inputs[1]); cb.inputs[2].default_value = min(1., glow); o = N.new('ShaderNodeOutputMaterial'); im = N.new('ShaderNodeTexImage'); N.active = im
    PASS[name] = dict(real=lambda: L.new(pr.outputs[0], o.inputs[0]), c=lambda: (L.new(col, em.inputs[0]), L.new(em.outputs[0], o.inputs[0])), m=lambda: (L.new(cb.outputs[0], em.inputs[0]), L.new(em.outputs[0], o.inputs[0])), im=im); PASS[name]['real'](); M[name] = m
PASS, M, TONE = {}, {}, []
material('paint', (.050, .215, .200), .58, wear=1.0, dirt=1., bumps=.16); material('amber', (.62, .17, .012), .42, wear=.8, dirt=.9); material('cream', (.62, .56, .43), .45, wear=.7, dirt=.9)
material('dark', (.075, .074, .072), .52, .4, wear=.45, dirt=.6, under=(.36, .35, .33)); material('grey', (.185, .178, .165), .55, .35, wear=.65, dirt=1., under=(.45, .43, .40)); material('steel', (.42, .40, .37), .36, 1., dirt=.8, bumps=.08, spot=.35)
material('rubber', (.030, .028, .026), .85, dirt=.7, bumps=.30, spot=.2, rusty=0.); material('black', (.010, .010, .011), .35, dirt=0., bumps=.02); material('glass', (.006, .010, .016), .05, dirt=0., bumps=0.); material('coat', (.035, .030, .075), .10, dirt=0., bumps=0.)
material('cells', (.014, .030, .085), .22, .3, dirt=.5, bumps=.02); material('iris', (.42, .17, .035), .30, dirt=0., glow=.14, bumps=.05, spot=.5); material('red', (.9, .06, .02), .3, dirt=0., glow=.7, bumps=0.); material('green', (.35, .75, .12), .3, dirt=0., glow=.6, bumps=0.); material('orange', (.95, .42, .08), .3, dirt=0., glow=.5, bumps=0.)
def paint(c):
    for i, k in ((6, .8), (7, 1.12)): TONE[0].inputs[i].default_value = (*[v * k for v in c], 1)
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
# ---------------------------------------------------------------- 0 the case: a plain steel box, a lid, one door, one small panel
def sheet(pts, y0, y1, mat, b=.5):
    """a plate of any outline (x, z), from y0 down to y1"""
    bm = bmesh.new(); f = bm.faces.new([bm.verts.new(B(x, y1, z)) for x, z in pts]); r = bmesh.ops.extrude_face_region(bm, geom=[f]); bmesh.ops.translate(bm, vec=(0, 0, y1 - y0), verts=[v for v in r['geom'] if isinstance(v, bmesh.types.BMVert)]); bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    if b: bmesh.ops.bevel(bm, geom=bm.edges[:], offset=b, segments=3, profile=.5, affect='EDGES')
    me = bpy.data.meshes.new('p'); bm.to_mesh(me); bm.free(); smooth(me); return put(me, mat)
part(0); W, D = 18.0, 15.0
c = box(0, 14.2, 0, W, 13.8, D, 'paint', 1.1, 4)
for v in c.data.vertices: v.co.x *= 1 - .24 * max(0., min(1., (13.8 - v.co.z) / 27.6)) # narrower to the ground
box(0, 28.6, 0, W * .76 - 1.0, 1.6, D - 1.4, 'dark', .5, 3)
box(0, -1.4, 0, W + 1.3, 1.9, D + 1.3, 'grey', .8, 4); box(0, -3.6, 0, W - 1.8, .8, D - 1.8, 'paint', .6, 3); lathe((0, -4, -1), (0, -7.4, -1), [(0, 7.4), (.35, 7.0), (.6, 5.2), (1, 4.8), (1, 0)], 'dark', 40)
# the door that takes the junk in: pressed sheet with a seam round it, a bar to lift it by
box(0, 20.4, D - .05, 12.4, 6.2, .5, 'black', .3, 2); box(0, 20.4, D + .25, 11.9, 5.7, .7, 'paint', .55, 4)
box(0, 15.7, D + 1.5, 4.6, .55, .9, 'steel', .4, 3); [box(sx * 4.2, 15.7, D + .9, .5, .5, .9, 'steel', .2, 2) for sx in (-1, 1)]
# the panel
box(0, 5.9, D - .1, 15.4, 4.3, .8, 'dark', .5, 3); box(7.0, 5.9, D + .55, 6.4, 2.6, .4, 'black', .3, 2)
for i in range(7): box(2.1 + i * 1.63, 5.9, D + .95, .58, 1.9, .2, 'green' if i < 5 else 'glass', .15, 2)
lathe((-9.6, 5.9, D + .4), (-9.6, 5.9, D + 1.7), [(0, 0), (0, 2.9), (.6, 2.9), (1, 2.5), (1, 2.2), (.5, 2.1), (.5, 0)], 'grey', 32); ball(-9.6, 5.9, D + 1.05, 2.1, 'cream', 18, (1, 1, .08)); tube([(-9.6, 6.6, D + 1.32), (-8.6, 4.6, D + 1.32)], .14, 'red')
for i, m in enumerate(('red',)): lathe((-3.6 + i * 2.6, 5.9, D + .4), (-3.6 + i * 2.6, 5.9, D + 1.2), [(0, 1.9), (.8, 1.9), (.8, 1.5)], 'grey', 16); ball(-3.6 + i * 2.6, 5.9, D + .85, 1.45, m, 18, (1, 1, .6))
for sx in (-1, 1):
    lathe((sx * 17.2, 6, 3), (sx * 21, 6, 3), [(0, 5.2), (.3, 5.2), (.34, 4.2), (.95, 4.0), (1, 3.4), (1, 0)], 'dark', 32)
    box(sx * 17.4, 35.6, 0, 2.6, 2.4, 6.0, 'dark', .8, 3)
box(0, 13, -16.6, 11.4, 9.4, 2.4, 'grey', .9, 4); box(0, 12.4, -20.0, 13, 10, .45, 'steel', .25, 2)
for i in range(4):
    for j in range(3): box(-9.5 + i * 6.33, 6.0 + j * 6.5, -20.5, 3.0, 3.1, .22, 'cells', .12, 1)
box(0, 33.6, 0, 11, 4.4, 9.4, 'grey', 1.2, 4); drum((-20, 36.4, 0), (20, 36.4, 0), 2.9, 'steel', 24, .05); lathe((0, -7, -1), (0, -19, -1), [(0, 2.3), (.34, 2.3), (.36, 3.1), (.62, 3.1), (.64, 2.0), (1, 2.0)], 'grey', 24)
# ---------------------------------------------------------------- 1 the head: two camera barrels on one hinge
# the chimney of its little engine
drum((13.4, -1, -10.5), (13.4, -4.6, -10.5), 2.3, 'dark', 24); tube([(13.4, -4, -10.5), (13.4, -10, -10.5), (13.4, -14, -10.8), (14.2, -16.4, -12.6)], 1.35, 'steel', 12, 8)
part(1); lathe((0, 2.4, 0), (0, -3, 0), [(0, 0), (0, 3.4), (.7, 3.6), (1, 2.8), (1, 0)], 'grey', 28); box(0, -5.4, -1.4, 3.4, 3.2, 5.0, 'dark', 1.0, 4); drum((-7, -7.4, -2), (7, -7.4, -2), 2.3, 'steel', 22, .05)
def eye(x, r):
    """an old security camera: a long steel case with square corners, a sun roof over it, a square frame round a deep lens"""
    y = -10.2; q = lambda z: (x, y, z); L = lambda z0, z1, prof, mat, n=56: lathe(q(z0), q(z1), [((z - z0) / (z1 - z0), rr * r) for z, rr in prof], mat, n)
    box(x, y, -2.6, r * .92, r * .84, 9.4, 'paint', .7, 4); box(x, y, -12.4, r * .74, r * .66, .8, 'dark', .4, 3); drum((x, y + r * .2, -15), (x, y + r * .2, -12.6), 1.4, 'steel', 18)
    box(x, y - r * .97, -.4, r * 1.08, .5, 12.6, 'grey', .4, 3); [box(x + sx * r * 1.03, y - r * .74, -.4, .42, r * .24, 12.2, 'grey', .3, 3) for sx in (-1, 1)]
    # the frame, square, and what it holds
    for sy in (-1, 1): box(x, y + sy * r * .76, 7.4, r * .96, r * .13, 1.5, 'dark', .4, 3)
    for sx in (-1, 1): box(x + sx * r * .84, y, 7.4, r * .13, r * .84, 1.5, 'dark', .4, 3)
    box(x, y, 6.6, r * .80, r * .74, .4, 'black', .2, 2)
    L(6, 9, [(6.6, .70), (8.4, .70), (8.8, .67), (8.8, .60), (8.2, .57), (8.1, .50), (7.7, .48)], 'steel'); L(6, 9, [(7.3, .50), (7.7, .44), (8.05, .32), (8.25, .17), (8.3, 0)], 'glass', 48); L(6, 9, [(8.02, .36), (8.14, .34), (8.24, .25), (8.18, .24)], 'iris', 48)
    box(x + r * .56, y + r * .52, 7.15, .55, .55, .3, 'red', .2, 2)
eye(-10.6, 8.6); eye(9.8, 7.4); tube([(12.6, -17.6, -8), (13.0, -21, -8.4), (13.4, -24.6, -8.6)], .26, 'steel', 6)
# ---------------------------------------------------------------- 2, 3, 4 an arm: a tube, a sleeve, a flat hand with two fingers and a thumb
part(2); ball(0, 0, 0, 3.3, 'dark', 24); box(0, 7.0, 0, 2.7, 6.2, 2.7, 'paint', .8, 4); lathe((-3.1, 14.4, 0), (3.1, 14.4, 0), [(0, 0), (0, 2.1), (.08, 2.5), (.92, 2.5), (1, 2.1), (1, 0)], 'dark', 28)
part(3); drum((0, .6, 0), (0, 13, 0), 1.45, 'steel', 20, .04); box(0, 5.4, 0, 2.2, 3.4, 2.2, 'grey', .6, 3); box(0, 13.6, 0, 3.7, 1.7, 1.7, 'grey', .5, 3)
part(4); drum((0, 0, -1.2), (0, 0, 1.2), 1.0, 'steel', 16); sheet([(-.4, -1.3), (.75, -1.3), (.75, 1.3), (-.4, 1.3)], .4, 4.6, 'grey', .3); box(.05, 6.4, 0, .5, 2.6, 1.25, 'grey', .3, 3, Matrix.Rotation(-.34, 4, 'Y'))
# ---------------------------------------------------------------- 5 a track's frame, 6 the driven wheel, 7 the lids, 8 the lamp, 9 one link of the track, 10 a ground wheel
part(5)
for sx in (-1, 1):
    n = [(44, 17), (44, -17), (24, -3)]; vs = []
    for i in range(3):
        a, c, d = Vector(n[i]), Vector(n[(i + 1) % 3]), Vector(n[(i + 2) % 3]); m = (a + c + d) / 3
        for k in range(5): t = k / 4; e = a.lerp(c, .08 + t * .84); vs.append(m.lerp(e, .80 - .16 * math.sin(t * math.pi)))
    bm = bmesh.new(); f = bm.faces.new([bm.verts.new(B(sx * 3.0, v[0], v[1])) for v in vs]); r = bmesh.ops.extrude_face_region(bm, geom=[f]); bmesh.ops.translate(bm, vec=(sx * 1.3, 0, 0), verts=[v for v in r['geom'] if isinstance(v, bmesh.types.BMVert)]); bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bmesh.ops.bevel(bm, geom=[e for e in bm.edges if e.calc_face_angle(0) > .6], offset=.35, segments=2, affect='EDGES'); me = bpy.data.meshes.new('p'); bm.to_mesh(me); bm.free(); smooth(me); put(me, 'dark')
box(0, 36.4, 0, 3.4, 2.6, 4.6, 'dark', .6, 3); drum((-5.2, 36.4, 0), (5.2, 36.4, 0), 1.9, 'steel', 20)
for z in (-6, 6): drum((-4.6, 45.8, z), (4.6, 45.8, z), 3.1, 'grey', 24, .05)
def wheel(r, holes):
    lathe((-4.9, 0, 0), (4.9, 0, 0), [(0, 0), (.0, r * .30), (.05, r * .32), (.08, r * .78), (.0, r * .86), (.01, r * .97), (.05, r), (.95, r), (.99, r * .97), (1, r * .86), (.92, r * .78), (.95, r * .32), (1, r * .30), (1, 0)], 'grey', 44)
    for s in (-1, 1):
        drum((s * 4.4, 0, 0), (s * 5.7, 0, 0), r * .2, 'steel', 18)
        for i in range(holes): a = i * math.tau / holes; drum((s * 4.0, math.cos(a) * r * .55, math.sin(a) * r * .55), (s * 4.25, math.cos(a) * r * .55, math.sin(a) * r * .55), r * .15, 'black', 16)
part(6); wheel(7.4, 6)
part(7)
for x, r in ((-10.6, 8.6), (9.8, 7.4)):
    for q in (-1, 1): box(x, -10.2 + q * r * .38, 9.3, r * .78, r * .36, .3, 'grey', .2, 2)
part(8); ball(13.45, -25.2, -8.65, .95, 'orange', 14)
part(9); box(0, 0, 0, 6.2, .75, 1.75, 'rubber', .3, 3); box(0, 1.1, 0, 6.2, .75, .62, 'rubber', .3, 3); box(-6.0, .1, 0, .5, 1.2, 1.5, 'rubber', .3, 2); box(6.0, .1, 0, .5, 1.2, 1.5, 'rubber', .3, 2)
part(10); wheel(5.0, 5)
# ---------------------------------------------------------------- one object of it all: the parts stand apart, each knows its own
APART = 70.; objs = []
for n, l in PARTS.items():
    bpy.ops.object.select_all(action='DESELECT')
    for o in l: o.select_set(True)
    bpy.context.view_layer.objects.active = l[0]; bpy.ops.object.join(); o = bpy.context.object; bpy.ops.object.transform_apply(location=True, rotation=True, scale=True); a = o.data.attributes.new('part', 'INT', 'FACE'); a.data.foreach_set('value', [n] * len(o.data.polygons)); o.name = f'p{n}'; objs.append(o)
LINKS = 34; WHEELS = ((44, 17, 6.0), (44, -17, 6.0), (24, -3, 8.4))
def belt():
    """the belt as a rubber band round the wheels (forth, down), backwards along the ground"""
    p = sorted({(z + math.cos(k * math.tau / 120) * r, y + math.sin(k * math.tau / 120) * r) for y, z, r in WHEELS for k in range(120)}); cr = lambda o, a, b: (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    def half(q):
        h = []
        for c in q:
            while len(h) > 1 and cr(h[-2], h[-1], c) <= 0: h.pop()
            h.append(c)
        return h[:-1]
    return (half(p) + half(p[::-1]))
BELT = belt(); LEN = [math.dist(BELT[i], BELT[(i + 1) % len(BELT)]) for i in range(len(BELT))]
def way(f):
    """down, forth, tip"""
    q = f % 1 * sum(LEN)
    for i, l in enumerate(LEN):
        if q <= l: a, c = BELT[i], BELT[(i + 1) % len(BELT)]; dz, dy = (c[0] - a[0]) / l, (c[1] - a[1]) / l; return a[1] + dy * q, a[0] + dz * q, math.atan2(dy, -dz)
        q -= l
    return way(0)
if WHAT in ('look', 'still'):
    paint({'sea': (.050, .215, .200), 'dark': (.012, .012, .014), 'cream': (.52, .46, .34)}[COAT])
    if COAT == 'dark':
        for n in M:
            q = M[n].node_tree; b = next(x for x in q.nodes if x.type == 'BSDF_PRINCIPLED'); l = b.inputs['Base Color'].links[0]; h = q.nodes.new('ShaderNodeMix'); h.data_type = 'RGBA'; h.blend_type = 'MULTIPLY'; h.inputs[0].default_value = 1; led = n in ('iris', 'green', 'red', 'orange'); h.inputs[7].default_value = (.36, .36, .38, 1)
            if led: b.inputs['Emission Color'].default_value = (1, .02, .03, 1); q.links.remove(l); b.inputs['Base Color'].default_value = (.5, .01, .015, 1)
            elif n != 'paint': q.links.new(l.from_socket, h.inputs[6]); q.links.new(h.outputs[2], b.inputs['Base Color'])
    F = lambda n, m: (lambda o: (setattr(o, 'matrix_world', m), S.collection.objects.link(o)))(bpy.data.objects.new('i', bpy.data.objects[f'p{n}'].data))
    C = Matrix(((1, 0, 0), (0, 0, -1), (0, -1, 0))).to_4x4()
    def T(x, y, z, yaw=0, pitch=0, roll=0):
        cy, sy, cp, sp, cr, sr = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch), math.cos(roll), math.sin(roll); m = Matrix(((cr, -sr, 0), (sr, cr, 0), (0, 0, 1))) @ Matrix(((1, 0, 0), (0, cp, -sp), (0, sp, cp))) @ Matrix(((cy, 0, sy), (0, 1, 0), (-sy, 0, cy))); return Matrix.Translation((x, y, z)) @ m.to_4x4()
    P = lambda n, m: F(n, C @ m @ C)
    root = T(0, 0, 0, -.42); P(0, root); h = root @ T(0, -18, -1, .2, 0, .05); P(1, h); P(8, h)
    for s in (-1, 1):
        j = root @ T(s * 25.5, 0, 0, math.pi if s < 0 else 0); P(5, j); P(6, j @ T(0, 24, -3)); [P(10, j @ T(0, 44, z)) for z in (17, -17)]
        for i in range(LINKS): y, z, a = way(i / LINKS); P(9, j @ T(0, y, z, 0, a))
        up = root @ T(s * 23.2, 6, 3, 0, .35 if s < 0 else .1, -s * (2.4 if s > 0 else .16)); P(2, up); lo = up @ T(0, 14.4, 0, 0, 1.0 if s < 0 else .3, -s * (.6 if s > 0 else 0)); P(3, lo)
        for f in range(3): q = -1 if f == 2 else 1; P(4, lo @ T(q * 2.6, 15.6, 0 if f == 2 else (f - .5) * 2.9, math.pi if f == 2 else 0, 0, -q * .35))
    for o in objs: o.hide_render = True
    if WHAT == 'look': bpy.ops.mesh.primitive_plane_add(size=900, location=(0, 0, -50.8)); fl = bpy.data.materials.new('f'); fl.use_nodes = True; fl.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value = (.25, .28, .33, 1); fl.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value = .5; bpy.context.object.data.materials.append(fl)
    def area(loc, size, power, col): l = bpy.data.lights.new('l', 'AREA'); l.energy = power; l.size = size; l.color = col; o = bpy.data.objects.new('l', l); o.location = loc; o.rotation_euler = (-Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); S.collection.objects.link(o)
    area((-130, -150, 150), 90, 620000, (1., .95, .88)); area((170, -60, 60), 70, 200000, (.75, .85, 1.)); area((40, 160, 120), 80, 330000, (.8, .9, 1.))
    w = bpy.data.worlds.new('w'); S.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.35, .42, .52, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .35
    c = bpy.data.cameras.new('c'); o = bpy.data.objects.new('c', c); o.location = (0, -420, 45); o.rotation_euler = (Vector((0, 0, 0)) - o.location).to_track_quat('-Z', 'Y').to_euler(); c.lens = 110; S.collection.objects.link(o); S.camera = o; c.clip_end = 5000
    S.render.resolution_x = S.render.resolution_y = SIZE; S.cycles.samples = 40; S.cycles.use_denoising = True; S.view_settings.view_transform = 'AgX'; S.view_settings.look = 'AgX - Medium High Contrast'; S.render.film_transparent = WHAT == 'still'; S.render.image_settings.color_mode = 'RGBA'; S.render.filepath = f'{OUT}/{WHAT}_{COAT}.png'; bpy.ops.render.render(write_still=True); sys.exit()
for o in objs: o.location.x = APART * int(o.name[1:])
bpy.ops.object.select_all(action='DESELECT'); [o.select_set(True) for o in objs]; bpy.context.view_layer.objects.active = objs[0]; bpy.ops.object.join(); bpy.ops.object.transform_apply(location=True); o = bpy.context.object; me = o.data
bpy.ops.object.modifier_add(type='TRIANGULATE'); bpy.ops.object.modifier_apply(modifier=o.modifiers[0].name); print('tris', len(me.polygons))
if not me.uv_layers: me.uv_layers.new(name='u')
bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.smart_project(angle_limit=math.radians(62), island_margin=.0016, area_weight=.2, scale_to_bounds=False); bpy.ops.object.mode_set(mode='OBJECT')
S.cycles.samples = 24; S.render.bake.margin = 6
kept = {}
for k, kind in (('c', 'EMIT'), ('p', 'EMIT'), ('m', 'EMIT'), ('n', 'NORMAL')):
    # c: all but the paint; p: how much paint there is (what it adds to c), so that it can be any colour
    paint((0, 0, 0) if k == 'c' else (.85, .85, .85)); img = bpy.data.images.new(k, SIZE, SIZE, float_buffer=k in 'cp'); img.colorspace_settings.name = 'Non-Color'
    for q in PASS.values(): q['im'].image = img; q['real' if k == 'n' else 'c' if k == 'p' else k]()
    if k == 'n': S.render.bake.normal_space = 'OBJECT'; bpy.ops.object.bake(type='NORMAL', normal_space='OBJECT')
    else: bpy.ops.object.bake(type='EMIT')
    if k in 'cp':
        v = np.zeros(SIZE * SIZE * 4, 'f'); img.pixels.foreach_get(v); v = v.reshape(-1, 4); kept[k] = v.copy(); v[:, 3] = 1
        v[:, :3] = np.where(v[:, :3] <= .0031308, v[:, :3] * 12.92, 1.055 * np.maximum(v[:, :3], 1e-6) ** (1 / 2.4) - .055) if k == 'c' else np.clip((kept['p'][:, :3] - kept['c'][:, :3]) / .952, 0, 1)
        out = bpy.data.images.new(k + 'o', SIZE, SIZE); out.colorspace_settings.name = 'Non-Color'; out.pixels.foreach_set(np.clip(v, 0, 1).ravel()); out.update(); img = out
    img.filepath_raw = f'{OUT}/rivet_{k}.png'; img.file_format = 'PNG'; img.save(); print('baked', k, flush=True)
# places as 16 bit whole numbers (1/256 of a unit), uv as 0..65535, one index list for each part
part_of = np.zeros(len(me.polygons), int); me.attributes['part'].data.foreach_get('value', part_of); vi = np.zeros(len(me.loops), int); me.loops.foreach_get('vertex_index', vi); co = np.zeros(len(me.vertices) * 3); me.vertices.foreach_get('co', co); co = co.reshape(-1, 3); uv = np.zeros(len(me.loops) * 2); me.uv_layers[0].data.foreach_get('uv', uv); uv = uv.reshape(-1, 2)
out = bytearray(b'RVT1' + struct.pack('<i', len(PARTS)))
for n in sorted(PARTS):
    L = (np.nonzero(part_of == n)[0][:, None] * 3 + np.arange(3)).ravel(); p = co[vi[L]].copy(); p[:, 0] -= APART * n; q = np.stack([p[:, 0], -p[:, 2], -p[:, 1]], 1); rows = np.concatenate([np.round(q * 256).astype(int), np.round(uv[L] * 65535).astype(int)], 1); u, ix = np.unique(rows, axis=0, return_inverse=True); ix = ix.ravel(); assert len(u) < 65536 and abs(u[:, :3]).max() < 32768
    out += struct.pack('<iii', n, len(u), len(ix)) + np.concatenate([u[:, :3].astype('<i2').view('<u2'), u[:, 3:].astype('<u2')], 1).tobytes() + ix.astype('<u2').tobytes(); print(n, len(u), len(ix) // 3)
open(OUT + '/rivet.bin', 'wb').write(out)
