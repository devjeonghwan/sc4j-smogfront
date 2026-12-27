# Renders the ground tile sheets of a tileset with Blender's EEVEE, with the view, the lights and the look of the sprites (render/render_sprites.py
# with --engine eevee --look graphic): orthographic from 55 degrees above the ground, the key light from the front left, crevices darkened by an
# ambient occlusion node, a faint rim on outlines and more contrast; without the screen space ray tracing of the sprites, which would differ from
# tile to tile. The picture is stretched vertically (--stretch 1 of the sprites), so that a
# map cell of 2 m shows as a square of 64 pixels.
# Each sheet holds one ground type: a block of two by two tiles per corner case and variant (fields.py), the cases along and the variants down.
# The ground is a mesh with a vertex per field sample; where the type is not, its surface is a holdout, transparent in the picture but hiding
# what lies behind it. A sunken type adds the liquid as a plane below the ground.
# Usage: blender --background --factory-startup --disable-autoexec --python render_terrain.py -- --out <dir> <fields.npz> ...
import bpy, sys, os, math
import numpy as np
from mathutils import Vector

args = sys.argv[sys.argv.index('--') + 1:]
OUT = os.path.abspath(args[args.index('--out') + 1]); del args[args.index('--out'):args.index('--out') + 2]

ELEVATION = math.radians(55.0)
STRETCH = 1.0 / math.sin(ELEVATION)
PPM = 32                       # pixels per metre across, as the sheets of the sprites (render/scale.py)
CELL = 2.0                     # metres a tile
KEY = (0.36, 0.30, -0.88)
KEY_STRENGTH = 1.45
OCCLUSION = 0.3               # metres the crevice darkening reaches; half that of the sprites, so that it stays within the borders of a tile


def setup_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = 'BLENDER_EEVEE'
    eevee = scene.eevee
    eevee.taa_render_samples = 32
    eevee.use_shadows = True; eevee.shadow_ray_count = 2; eevee.shadow_step_count = 8
    # no screen space ray tracing and light bounces: they reach across the borders of the tiles and differ from block to block
    eevee.use_raytracing = False; eevee.use_fast_gi = False
    scene.render.filter_size = 1.2
    scene.render.film_transparent = True
    scene.render.image_settings.file_format = 'PNG'; scene.render.image_settings.color_mode = 'RGBA'
    scene.render.image_settings.color_depth = '8'; scene.render.image_settings.compression = 30
    scene.render.resolution_percentage = 100
    scene.render.pixel_aspect_x = STRETCH; scene.render.pixel_aspect_y = 1.0
    scene.view_settings.view_transform = 'Standard'
    scene.view_settings.look = 'Medium High Contrast'
    world = bpy.data.worlds.new('world'); scene.world = world
    if world.node_tree is None: world.use_nodes = True
    nodes, links = world.node_tree.nodes, world.node_tree.links
    nodes.clear()
    coordinate = nodes.new('ShaderNodeTexCoord'); split = nodes.new('ShaderNodeSeparateXYZ'); below = nodes.new('ShaderNodeMath'); below.operation = 'LESS_THAN'; below.inputs[1].default_value = 0.0
    sky = nodes.new('ShaderNodeBackground'); sky.inputs[0].default_value = (0.80, 0.78, 0.76, 1.0); sky.inputs[1].default_value = 0.55
    ground = nodes.new('ShaderNodeBackground'); ground.inputs[0].default_value = (0.30, 0.26, 0.22, 1.0); ground.inputs[1].default_value = 0.30
    mix = nodes.new('ShaderNodeMixShader'); output = nodes.new('ShaderNodeOutputWorld')
    links.new(coordinate.outputs['Generated'], split.inputs[0]); links.new(split.outputs[2], below.inputs[0]); links.new(below.outputs[0], mix.inputs[0])
    links.new(sky.outputs[0], mix.inputs[1]); links.new(ground.outputs[0], mix.inputs[2]); links.new(mix.outputs[0], output.inputs[0])
    return scene


def add_sun(name, direction, strength, angle, color):
    data = bpy.data.lights.new(name, 'SUN'); data.energy = strength; data.angle = math.radians(angle); data.color = color
    data.use_shadow_jitter = True; data.shadow_jitter_overblur = 10.0
    sun = bpy.data.objects.new(name, data); bpy.context.scene.collection.objects.link(sun)
    sun.rotation_mode = 'QUATERNION'; sun.rotation_quaternion = Vector(direction).normalized().to_track_quat('-Z', 'Y')
    return sun


def add_lights():
    # the lights of the sprites with the graphic look: the key from the front left, a cool fill, a rim from behind
    add_sun("key", KEY, KEY_STRENGTH, 12.0, (1.0, 0.97, 0.92))
    # the low fill and rim cast no shadows here, theirs would reach across the borders of the tiles; the rim from behind would mirror
    # in every ground that tilts toward the view, so it lights without a highlight
    add_sun('fill', (-0.70, 0.35, -0.45), 0.6, 40.0, (0.85, 0.92, 1.0)).data.use_shadow = False
    rim = add_sun('rim', (0.10, -0.80, -0.55), 1.0, 30.0, (1.0, 0.95, 0.88)).data
    rim.use_shadow = False; rim.specular_factor = 0.0


def add_camera(scene, width, depth, pixels_x, pixels_y):
    data = bpy.data.cameras.new('camera'); data.type = 'ORTHO'; data.sensor_fit = 'HORIZONTAL'; data.clip_start = 0.1; data.clip_end = 500.0
    data.ortho_scale = width
    camera = bpy.data.objects.new('camera', data); scene.collection.objects.link(camera); scene.camera = camera
    camera.rotation_euler = (math.radians(90.0) - ELEVATION, 0.0, 0.0)
    distance = 100.0; centre = Vector((width / 2.0, -depth / 2.0, 0.0))
    camera.location = centre - Vector((0.0, math.cos(ELEVATION), -math.sin(ELEVATION))) * distance
    scene.render.resolution_x = pixels_x; scene.render.resolution_y = pixels_y


def image(name, array, non_color):
    rows, columns = array.shape[:2]
    rgba = np.ones((rows, columns, 4), np.float32)
    if array.ndim == 2: rgba[..., 0] = array
    else: rgba[..., :array.shape[2]] = array
    picture = bpy.data.images.new(name, columns, rows, alpha=True, float_buffer=True)
    picture.pixels.foreach_set(np.ascontiguousarray(np.flipud(rgba)).reshape(-1))
    if non_color: picture.colorspace_settings.name = 'Non-Color'
    picture.alpha_mode = 'STRAIGHT'
    return picture


def grid(name, height, resolution):
    rows, columns = height.shape
    xs = (np.arange(columns, dtype=np.float32) + 0.5) / resolution * CELL; ys = -(np.arange(rows, dtype=np.float32) + 0.5) / resolution * CELL
    gx, gy = np.meshgrid(xs, ys)
    mesh = bpy.data.meshes.new(name)
    mesh.vertices.add(rows * columns); mesh.vertices.foreach_set('co', np.stack([gx, gy, height.astype(np.float32)], -1).reshape(-1))
    index = np.arange(rows * columns, dtype=np.int32).reshape(rows, columns)
    corners = np.stack([index[1:, :-1], index[1:, 1:], index[:-1, 1:], index[:-1, :-1]], -1).reshape(-1)
    count = (rows - 1) * (columns - 1)
    mesh.loops.add(count * 4); mesh.loops.foreach_set('vertex_index', corners)
    mesh.polygons.add(count); mesh.polygons.foreach_set('loop_start', np.arange(0, count * 4, 4, dtype=np.int32))
    uv = np.stack([(np.arange(columns) + 0.5) / columns + 0 * gx, 1.0 - (np.arange(rows)[:, None] + 0.5) / rows + 0 * gx], -1).reshape(-1, 2).astype(np.float32)
    layer = mesh.uv_layers.new(name='uv'); layer.data.foreach_set('uv', uv[corners].reshape(-1))
    mesh.update(calc_edges=True)
    mesh.polygons.foreach_set('use_smooth', np.ones(count, dtype=bool))
    mesh.update()
    target = bpy.data.objects.new(name, mesh); bpy.context.scene.collection.objects.link(target)
    return target


def graphic(tree, color_socket, surface):
    # the graphic look of the sprites: the colour darkened in crevices, a light rim on outlines; returns the surface with the rim
    nodes, links = tree.nodes, tree.links
    occlusion = nodes.new('ShaderNodeAmbientOcclusion'); occlusion.inputs['Distance'].default_value = OCCLUSION; occlusion.samples = 16
    deepen = nodes.new('ShaderNodeMath'); deepen.operation = 'POWER'; deepen.inputs[1].default_value = 1.8; links.new(occlusion.outputs['AO'], deepen.inputs[0])
    mix = nodes.new('ShaderNodeMix'); mix.data_type = 'RGBA'; mix.blend_type = 'MULTIPLY'; mix.inputs[0].default_value = 1.0
    links.new(color_socket, mix.inputs[6]); links.new(deepen.outputs[0], mix.inputs[7])
    edge = nodes.new('ShaderNodeLayerWeight'); edge.inputs['Blend'].default_value = 0.2
    sharpen = nodes.new('ShaderNodeMath'); sharpen.operation = 'POWER'; sharpen.inputs[1].default_value = 3.0; links.new(edge.outputs['Facing'], sharpen.inputs[0])
    scale = nodes.new('ShaderNodeMath'); scale.operation = 'MULTIPLY'; scale.inputs[1].default_value = 0.18; links.new(sharpen.outputs[0], scale.inputs[0])
    glow = nodes.new('ShaderNodeEmission'); glow.inputs['Color'].default_value = (0.85, 0.92, 1.0, 1.0); links.new(scale.outputs[0], glow.inputs['Strength'])
    add = nodes.new('ShaderNodeAddShader'); links.new(surface, add.inputs[0]); links.new(glow.outputs[0], add.inputs[1])
    return mix.outputs[2], add.outputs[0]


def ground_material(name, color, rough):
    material = bpy.data.materials.new(name); material.use_nodes = True; tree = material.node_tree; nodes, links = tree.nodes, tree.links
    nodes.clear()
    albedo = nodes.new('ShaderNodeTexImage'); albedo.image = color; albedo.interpolation = 'Linear'; albedo.extension = 'EXTEND'
    surface = nodes.new('ShaderNodeTexImage'); surface.image = rough; surface.interpolation = 'Linear'; surface.extension = 'EXTEND'
    split = nodes.new('ShaderNodeSeparateColor'); links.new(surface.outputs['Color'], split.inputs[0])
    bsdf = nodes.new('ShaderNodeBsdfPrincipled')
    links.new(split.outputs[0], bsdf.inputs['Roughness']); links.new(split.outputs[1], bsdf.inputs['Metallic'])
    darkened, lit = graphic(tree, albedo.outputs['Color'], bsdf.outputs[0])
    links.new(darkened, bsdf.inputs['Base Color'])
    hole = nodes.new('ShaderNodeHoldout'); mix = nodes.new('ShaderNodeMixShader')
    links.new(albedo.outputs['Alpha'], mix.inputs[0]); links.new(hole.outputs[0], mix.inputs[1]); links.new(lit, mix.inputs[2])
    out = nodes.new('ShaderNodeOutputMaterial'); links.new(mix.outputs[0], out.inputs['Surface'])
    return material


def liquid_material(name, color, ripple):
    material = bpy.data.materials.new(name); material.use_nodes = True; tree = material.node_tree; nodes, links = tree.nodes, tree.links
    nodes.clear()
    albedo = nodes.new('ShaderNodeTexImage'); albedo.image = color; albedo.interpolation = 'Linear'; albedo.extension = 'EXTEND'
    waves = nodes.new('ShaderNodeTexImage'); waves.image = ripple; waves.interpolation = 'Cubic'; waves.extension = 'EXTEND'
    split = nodes.new('ShaderNodeSeparateColor'); links.new(waves.outputs['Color'], split.inputs[0])
    bump = nodes.new('ShaderNodeBump'); bump.inputs['Distance'].default_value = 1.0; links.new(split.outputs[0], bump.inputs['Height'])
    bsdf = nodes.new('ShaderNodeBsdfPrincipled'); bsdf.inputs['Roughness'].default_value = 0.2; bsdf.inputs['Specular IOR Level'].default_value = 0.22
    links.new(albedo.outputs['Color'], bsdf.inputs['Base Color']); links.new(bump.outputs['Normal'], bsdf.inputs['Normal'])
    out = nodes.new('ShaderNodeOutputMaterial'); links.new(bsdf.outputs[0], out.inputs['Surface'])
    return material


def render(path):
    fields = np.load(path)
    name = os.path.splitext(os.path.basename(path))[0]
    resolution = int(fields['resolution'])
    height = fields['height']; rows, columns = height.shape
    width = columns / resolution * CELL; depth = rows / resolution * CELL
    tiles_x = columns // resolution; tiles_y = rows // resolution
    ground = grid('ground', height, resolution)
    ground.data.materials.append(ground_material('ground', image('color', fields['color'], False), image('rough', np.dstack([fields['rough'], fields['metal']]), True)))
    extra = []
    if 'liquid' in fields.files:
        mesh = bpy.data.meshes.new('liquid'); level = -float(fields['liquidDepth'])
        mesh.from_pydata([(0, -depth, level), (width, -depth, level), (width, 0, level), (0, 0, level)], [], [(0, 1, 2, 3)])
        layer = mesh.uv_layers.new(name='uv'); layer.data.foreach_set('uv', [0, 0, 1, 0, 1, 1, 0, 1])
        liquid = bpy.data.objects.new('liquid', mesh); bpy.context.scene.collection.objects.link(liquid)
        mesh.materials.append(liquid_material('liquid', image('liquid', fields['liquid'], False), image('ripple', fields['ripple'], True)))
        extra.append(liquid)
    scene = bpy.context.scene
    camera = scene.camera
    camera.data.ortho_scale = width
    # close to the ground, so that the sun's shadow maps have their finest detail there
    camera.location = Vector((width / 2.0, -depth / 2.0, 0.0)) - Vector((0.0, math.cos(ELEVATION), -math.sin(ELEVATION))) * 20.0
    scene.render.resolution_x = tiles_x * int(PPM * CELL); scene.render.resolution_y = tiles_y * int(PPM * CELL)
    scene.render.filepath = os.path.join(OUT, name + '.png')
    bpy.ops.render.render(write_still=True)
    print('RENDER %s: %dx%d' % (name, scene.render.resolution_x, scene.render.resolution_y), flush=True)
    for target in [ground] + extra: bpy.data.objects.remove(target, do_unlink=True)
    for block in (bpy.data.meshes, bpy.data.materials, bpy.data.images):
        for item in list(block):
            if item.users == 0: block.remove(item)


scene = setup_scene()
add_lights()
add_camera(scene, 1.0, 1.0, 64, 64)
os.makedirs(OUT, exist_ok=True)
for path in args:
    try: render(path)
    except Exception as error:
        import traceback; traceback.print_exc(); print('RENDER FAILED', path, error, flush=True)
