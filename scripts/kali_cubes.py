"""The blue blocks behind Kali's Plasma desktop (extras/linux/kali_9*.webp): our own scene, modelled and rendered here with Blender.
pip install bpy; python3 scripts/kali_cubes.py out.png 1920 1200 96"""
import bpy, math, random, sys
from mathutils import Vector
out, W, H, N = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4])
bpy.ops.wm.read_factory_settings(use_empty=True)
S = bpy.context.scene; S.render.engine = 'CYCLES'; S.cycles.device = 'CPU'; S.cycles.samples = N; S.cycles.use_denoising = True
S.cycles.max_bounces = 8; S.cycles.caustics_refractive = False; S.cycles.caustics_reflective = False
S.render.resolution_x, S.render.resolution_y = W, H; S.render.filepath = out; S.view_settings.view_transform = 'AgX'; S.view_settings.look = 'AgX - Medium High Contrast'
def mat(name, base, rough, metal=0., coat=0., trans=0., glow=None, power=0.):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (*base, 1); b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal
    b.inputs['Coat Weight'].default_value = coat; b.inputs['Coat Roughness'].default_value = .08; b.inputs['Transmission Weight'].default_value = trans
    if glow: b.inputs['Emission Color'].default_value = (*glow, 1); b.inputs['Emission Strength'].default_value = power
    return m
def satin(name, base):
    m = mat(name, base, .34, .0, .35); t = m.node_tree; n = t.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = 260
    p = t.nodes.new('ShaderNodeBump'); p.inputs['Strength'].default_value = .05; t.links.new(n.outputs[0], p.inputs['Height']); t.links.new(p.outputs[0], t.nodes['Principled BSDF'].inputs['Normal']); return m
BLUES = [satin('a', (.035, .13, .62)), satin('b', (.055, .20, .80)), satin('c', (.02, .075, .40)), satin('d', (.10, .27, .86)), satin('e', (.014, .045, .22))]
BLACK = mat('black', (.004, .005, .008), .05, .0, 1.); GLASS = mat('glass', (.90, .95, 1.), .03, 0, 0, 1.); LAMP = mat('lamp', (0, 0, 0), .5, glow=(.10, .38, 1.), power=5.)
bpy.ops.mesh.primitive_cube_add(size=1); src = bpy.context.object; b = src.modifiers.new('b', 'BEVEL'); b.width = .085; b.segments = 7
bpy.ops.object.convert(target='MESH'); bpy.ops.object.shade_smooth(); base = src.data; src.hide_render = True
rnd = random.Random(41)
def block(x, y, z, s, m, tilt=(0, 0, 0)):
    d = MESH.setdefault(m.name, None)
    if d is None: d = base.copy(); d.materials.clear(); d.materials.append(m); MESH[m.name] = d
    o = bpy.data.objects.new('q', d); o.location = (x, y, z); o.scale = s; o.rotation_euler = tilt; S.collection.objects.link(o)
MESH = {}
for i in range(-13, 14):
    for j in range(-13, 16):
        r = rnd.random(); h = rnd.choice([0, 0, 0, .10, .22, .38, -.16]) + rnd.uniform(-.03, .03)
        if r < .16: block(i, j, -.62 + h * .3, (.93, .93, 1.), BLACK); continue
        if r < .195: block(i, j, -.62, (.93, .93, 1.), BLACK); block(i, j, .42 + h, (.92, .92, .62), GLASS, (0, 0, rnd.uniform(-.05, .05))); continue
        block(i, j, h, (.95, .95, 1.), rnd.choices(BLUES, [5, 5, 4, 2, 2])[0], (rnd.uniform(-.012, .012), rnd.uniform(-.012, .012), 0))
# light from below, through the gaps
bpy.ops.mesh.primitive_plane_add(size=60, location=(0, 0, -.9)); bpy.context.object.data.materials.append(LAMP)
def area(loc, size, power, col, aim=(0, 0, 0)):
    l = bpy.data.lights.new('l', 'AREA'); l.energy = power; l.size = size; l.color = col; o = bpy.data.objects.new('l', l); o.location = loc
    o.rotation_euler = (Vector(aim) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); S.collection.objects.link(o)
area((-7, 8, 9), 5, 1500, (.80, .89, 1.)); area((9, 5, 6), 3, 520, (.45, .65, 1.)); area((2, -9, 7), 6, 420, (.35, .55, 1.))
w = bpy.data.worlds.new('w'); S.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.03, .06, .14, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .7
c = bpy.data.cameras.new('c'); o = bpy.data.objects.new('c', c); S.collection.objects.link(o); S.camera = o; tall = H > W
o.location = (-2.6, -5.6, 7.4 if not tall else 9.); aim = Vector((.5, .9, 0)); q = (aim - o.location).to_track_quat('-Z', 'Y').to_euler(); q.rotate_axis('Z', math.radians(-17)); o.rotation_euler = q
c.lens = 40 if not tall else 36; c.dof.use_dof = True; c.dof.focus_distance = (aim - o.location).length; c.dof.aperture_fstop = 1.1
bpy.ops.render.render(write_still=True)
