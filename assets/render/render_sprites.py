# Renders GLB or .blend models into sprite frames with Blender (Cycles or EEVEE): a colour layer, a team colour mask layer and a shadow layer per frame.
# Usage: blender --background --factory-startup --python render_sprites.py -- --out <dir> [--facings 16] [--ppm 32] [--test] [--share k/n] [--denoiser OPTIX] [--loops loops.json] [--single] [--engine cycles|eevee] [--look plain|graphic] model.glb ...
# --engine eevee: Blender's real-time renderer (ray traced reflections, horizon scan ambient light, soft sun shadows) instead of the path tracer.
#   Its shadow layer is a picture of the lit ground (meta 'shadowLayer': 'light'); frames.py turns it into the shadow's opacity.
# --look graphic: stronger shading for small sprites: crevices darkened by an ambient occlusion node, a light rim on outlines, more contrast.
# --share k/n: this process renders every n-th column of each model, starting at column k; run n processes with k = 0 .. n-1 to share the work evenly.
# View: orthographic from --elevation degrees above the ground (default 55), true proportions: on screen a ground depth d measures
# d * sin(elevation) and a height h measures h * cos(elevation). --stretch 1 stretches the picture vertically so ground depth keeps its scale.
# An asset with facings is rendered as grid pictures that hold several facings each (g<column>_k<part>_<layer>.png, see 'grid' in meta.json):
# the model is instanced once per facing under one camera. --single renders one picture per facing instead.
# --loops: the list of the clips of every model with their loop flags (assets/models/loops.json); a clip it does not list loops if LOOPS names it.
# A .blend model is appended (objects only; start Blender with --disable-autoexec): its clips are NLA tracks named after the clip, on objects and on material
# node trees (a fade animates the Alpha input of the Principled BSDF); the strips may lie one after another on the time line. Its frames count 30 to the second.
# Row k of a sheet faces k * 360 / facings degrees clockwise from screen up, the engine's rule. One-facing assets face the viewer.
# A model argument <model file>::<part> renders a part of the model (parts.py): a hull without its turret or a turret about its pivot.
# A model named in SCALES is rendered at that share of its size.
# The muzzles of an asset in muzzles.py are followed through its frames and written to muzzles.json beside its frames: per column, per barrel, the
# point the barrel ends in and the direction it points in, in metres of the model, and for every facing whether the model hides that point. --measure writes only that file for frames rendered before.
import bpy, sys, os, json, math, time, numpy
from mathutils import Vector
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from flyers import FLYERS
from muzzles import MUZZLES
from parts import PARTS
from scale import BASE_PPM, PEOPLE, render_ppm

args = sys.argv[sys.argv.index('--') + 1:]
def option(name, default):
    if name in args:
        i = args.index(name); value = args[i + 1]; del args[i:i + 2]; return value
    return default
OUT = os.path.abspath(option('--out', 'cache')); PPM = int(option('--ppm', str(BASE_PPM))); FACINGS = int(option('--facings', '16')); ONLY_CLIP = option('--clip', None)
SHARE, SHARES = (int(v) for v in option('--share', '0/1').split('/')); DENOISER = option('--denoiser', 'OPTIX')
TEST = '--test' in args
MEASURE = '--measure' in args
if MEASURE: args.remove('--measure')
SINGLE = '--single' in args
if SINGLE: args.remove('--single')
LOOP_LIST = option('--loops', None)
ENGINE = option('--engine', 'cycles'); LOOK = option('--look', 'plain')
KEY_STRENGTH = 1.45
LISTED_LOOPS = json.load(open(LOOP_LIST, encoding='utf-8')) if LOOP_LIST else {}
if TEST: args.remove('--test')
ELEVATION = math.radians(float(option('--elevation', '55'))); STRETCH = 1.0 / math.sin(ELEVATION) if option('--stretch', '0') == '1' else 1.0
DEPTH = math.sin(ELEVATION) * STRETCH; RISE = math.cos(ELEVATION) * STRETCH  # screen size of one metre of ground depth and of height
KEY = (0.36, 0.30, -0.88)  # the key light's direction; steep, so a shadow is about half as long as the object is tall
SHADOW_REACH = math.hypot(KEY[0], KEY[1]) / -KEY[2]  # metres of shadow per metre of height
LOOPS = ('Idle', 'Walk', 'WalkCarry', 'Drive', 'Fly', 'Work', 'BraceIdle')
FRAMES = {'Idle': 4, 'Walk': 8, 'WalkCarry': 8, 'Drive': 8, 'Fly': 8, 'Work': 8, 'Attack': 8, 'Fire': 8, 'BraceAttack': 8, 'Death': 8}
STILL_FRAMES = {'Idle': 4, 'Death': 16}  # one-facing assets: clips that keep a set frame count
BROKEN_DEATH_FRAMES = 28  # the Death of a one-facing asset whose pieces fall apart: falling needs more frames than a fade
# A standing loop (any looping clip but the moving ones) gets more frames than its set count where the model moves fast: as many as keep the
# largest move of any point of the model from one frame to the next under MOVE_LIMIT sheet pixels, at most a frame per game tick, and for an
# asset with facings, whose frames cost a row each, at most FACING_LOOP_RATE frames a second.
# The frames of a standing loop and of Drive are shown for whole ticks (TICK_RATE a second), the ticks spread evenly over the frames, and each
# frame is the pose at the tick it starts on; the clip's 'waits' in meta.json give the ticks of each frame.
# Walk, WalkCarry and Fly keep their set count and the even waits assemble.py rounds, since the clip speeds of the game were matched to them;
# The Fly of a flying unit (flyers.py) is its hover loop, which the game shows while it stands and while it flies:
# HOVER_FRAMES frames, ticked like Drive, so its rotors turn an even step from frame to frame.
# An attack clip of a flying unit whose model names it in the 'aims' property of a root (the clip's length before its aim tail) is rendered as
# the shot, FRAMES of it spread over that length as over a loop, and then the aim tail: AIM_FRAMES frames over AIM_SECONDS, in which only
# the rotors move and which the game loops while the unit holds its aim (assemble.py).
MOVE_LIMIT = 2.0; TICK_RATE = 20; FACING_LOOP_RATE = 15
HOVER_FRAMES = 20; AIM_FRAMES = 6; AIM_SECONDS = 0.6
MOVING = ('Walk', 'WalkCarry', 'Drive', 'Fly'); EVEN = ('Walk', 'WalkCarry', 'Fly')
MOTION_POINTS = 150  # points sampled per mesh to measure how far the model moves
STILL_RATE = 20; STILL_LIMIT = 40  # every other clip of a one-facing asset gets a frame per game tick (20 a second), at most 40: a row costs little and machinery moves evenly
ASSET_FRAMES = {'faber-jack-sensor': {'Idle': 12}}  # the dish turns once per Idle; four frames would be quarter turns
# The Idle loops of these assets keep at most this many frames, whatever their motion: the Faber vehicles stand still most of their time, and
# their large sheets in 16 facings would cost tens of megabytes a frame for the building vehicles.
LOOP_LIMITS = {'faber-gleaner': 8, 'faber-runt': 8, 'faber-ram': 8, 'faber-rigger': 8,
               'faber-caravan-packed': 4, 'faber-crawler-packed': 4, 'faber-gantry-packed': 4, 'faber-picket-packed': 4, 'faber-smelter-packed': 4,
               'faber-tap-packed': 4, 'faber-workshop-packed': 4, 'faber-yard-packed': 4}
TURNING = ('Walk', 'Drive', 'Fly')  # an asset with one of these clips is drawn in every facing
GRID_PIXELS = 2048 * 2048  # a picture with more pixels than this renders and denoises several times slower per pixel (measured on Cycles 5.2 with OptiX)
SCALES = {'map-stack': 0.45, 'map-stack-stopped': 0.45,  # the Stack stands as a large building, not at the 40 m of its model
          'faber-gyro': 0.6,  # the Gyro is a light scout, well under the Skyhook, not at the 15 m rotor span of its model
          'seren-scrubber': 0.6}  # the Scrubber is a support vehicle, under the Bulwark's height, not at the 8 m fan mast of its model
ORDER = ['Idle', 'Walk', 'WalkCarry', 'Drive', 'Work', 'Attack', 'Fire', 'BraceIn', 'BraceIdle', 'BraceAttack', 'BraceOut', 'DeployIn', 'DeployOut', 'LockdownIn', 'LockdownOut', 'Death']

def setup_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = 'CYCLES'
    prefs = bpy.context.preferences.addons['cycles'].preferences
    prefs.compute_device_type = 'OPTIX'; prefs.get_devices()
    for device in prefs.devices: device.use = device.type == 'OPTIX'
    scene.cycles.device = 'GPU'
    scene.cycles.use_adaptive_sampling = True; scene.cycles.adaptive_threshold = 0.02
    scene.cycles.use_denoising = True
    # the OptiX denoiser gives the same picture as the default one and starts in a fraction of its time, which matters for small pictures
    try: scene.cycles.denoiser = DENOISER
    except Exception as error: print('RENDER denoiser kept:', error)
    scene.cycles.max_bounces = 4
    scene.render.film_transparent = True
    if ENGINE == 'eevee':
        scene.render.engine = 'BLENDER_EEVEE'
        eevee = scene.eevee
        eevee.taa_render_samples = 32  # each sample also moves the soft shadows and the pixel filter
        eevee.use_shadows = True; eevee.shadow_ray_count = 2; eevee.shadow_step_count = 8
        eevee.use_raytracing = True; eevee.ray_tracing_method = 'SCREEN'
        eevee.use_fast_gi = True; eevee.fast_gi_method = 'GLOBAL_ILLUMINATION'
    if LOOK == 'graphic':
        scene.render.filter_size = 1.2
    scene.render.use_persistent_data = True
    scene.render.image_settings.file_format = 'PNG'; scene.render.image_settings.color_mode = 'RGBA'
    scene.render.image_settings.color_depth = '8'; scene.render.image_settings.compression = 30
    scene.render.resolution_percentage = 100
    scene.render.pixel_aspect_x = STRETCH; scene.render.pixel_aspect_y = 1.0
    try: scene.view_settings.view_transform = 'Standard'
    except Exception as error: print('RENDER view transform kept:', error)
    try: scene.view_settings.look = 'None'
    except Exception: pass
    world = bpy.data.worlds.new('world'); scene.world = world
    if world.node_tree is None: world.use_nodes = True
    nodes, links = world.node_tree.nodes, world.node_tree.links
    nodes.clear()
    coordinate = nodes.new('ShaderNodeTexCoord'); split = nodes.new('ShaderNodeSeparateXYZ'); below = nodes.new('ShaderNodeMath'); below.operation = 'LESS_THAN'; below.inputs[1].default_value = 0.0
    sky = nodes.new('ShaderNodeBackground'); sky.name = 'sky'; sky.inputs[0].default_value = (0.80, 0.78, 0.76, 1.0); sky.inputs[1].default_value = 0.55
    ground = nodes.new('ShaderNodeBackground'); ground.name = 'ground'; ground.inputs[0].default_value = (0.30, 0.26, 0.22, 1.0); ground.inputs[1].default_value = 0.30
    mix = nodes.new('ShaderNodeMixShader'); output = nodes.new('ShaderNodeOutputWorld')
    links.new(coordinate.outputs['Generated'], split.inputs[0]); links.new(split.outputs[2], below.inputs[0]); links.new(below.outputs[0], mix.inputs[0])
    links.new(sky.outputs[0], mix.inputs[1]); links.new(ground.outputs[0], mix.inputs[2]); links.new(mix.outputs[0], output.inputs[0])
    return scene

def add_sun(rig, name, direction, strength, angle, color):
    data = bpy.data.lights.new(name, 'SUN'); data.energy = strength; data.angle = math.radians(angle); data.color = color
    if ENGINE == 'eevee':
        try: data.use_shadow_jitter = True; data.shadow_jitter_overblur = 10.0  # soft shadow edges as wide as the sun's angle
        except Exception as error: print('RENDER shadow jitter:', error)
    sun = bpy.data.objects.new(name, data); bpy.context.scene.collection.objects.link(sun)
    sun.rotation_mode = 'QUATERNION'; sun.rotation_quaternion = Vector(direction).normalized().to_track_quat('-Z', 'Y'); sun.parent = rig
    return sun

def build_rig(scene):
    rig = bpy.data.objects.new('rig', None); scene.collection.objects.link(rig)
    data = bpy.data.cameras.new('camera'); data.type = 'ORTHO'; data.sensor_fit = 'HORIZONTAL'; data.clip_start = 0.1; data.clip_end = 500.0
    camera = bpy.data.objects.new('camera', data); scene.collection.objects.link(camera); camera.parent = rig; scene.camera = camera
    camera.rotation_euler = (math.radians(90.0) - ELEVATION, 0.0, 0.0)
    # key light from the upper left in front, so faces toward the viewer are lit and shadows fall to the right and behind
    add_sun(rig, 'key', KEY, KEY_STRENGTH, 12.0, (1.0, 0.97, 0.92))
    add_sun(rig, 'fill', (-0.70, 0.35, -0.45), 0.6, 40.0, (0.85, 0.92, 1.0))
    add_sun(rig, 'rim', (0.10, -0.80, -0.55), 0.6, 30.0, (1.0, 0.95, 0.88))
    mesh = bpy.data.meshes.new('catcher'); size = 200.0
    mesh.from_pydata([(-size, -size, 0), (size, -size, 0), (size, size, 0), (-size, size, 0)], [], [(0, 1, 2, 3)])
    catcher = bpy.data.objects.new('catcher', mesh); scene.collection.objects.link(catcher); catcher.is_shadow_catcher = True
    material = bpy.data.materials.new('catcher'); mesh.materials.append(material)
    if ENGINE == 'eevee':
        material.use_nodes = True; tree = material.node_tree; tree.nodes.clear()
        ground = tree.nodes.new('ShaderNodeBsdfDiffuse'); ground.inputs['Color'].default_value = (0.8, 0.8, 0.8, 1.0); out = tree.nodes.new('ShaderNodeOutputMaterial'); tree.links.new(ground.outputs[0], out.inputs['Surface'])
    return rig, camera, catcher

def import_model(path):
    before = set(bpy.data.objects)
    if path.lower().endswith('.blend'):
        with bpy.data.libraries.load(os.path.abspath(path), link=False) as (source, target): target.objects = list(source.objects)
        for o in target.objects:
            if o is not None: bpy.context.scene.collection.objects.link(o)
        bpy.context.scene.render.fps = 30
    else:
        bpy.ops.import_scene.gltf(filepath=path); bpy.context.scene.render.fps = 24
    objects = [o for o in bpy.data.objects if o not in before]
    meshes = []
    for o in objects:
        helper = o.type == 'MESH' and (o.name.startswith('Icosphere') or any('not_exported' in c.name for c in o.users_collection))
        if helper: o.hide_render = True
        elif o.type == 'MESH': meshes.append(o)
    return objects, meshes

def alpha_source(tree):
    # The socket that carries a material's opacity, or None when the material is simply opaque.
    # An animated Alpha input is moved to a Value node of its own, so that the layer shaders can use the same animated number.
    main = next((n for n in tree.nodes if n.bl_idname == 'ShaderNodeBsdfPrincipled'), None)
    if main is None: return None
    socket = main.inputs['Alpha']
    if socket.links: return socket.links[0].from_socket
    path = 'nodes["%s"].inputs[%d].default_value' % (main.name, list(main.inputs).index(socket))
    curves = []
    data = tree.animation_data
    if data is not None:
        pairs = [(data.action, getattr(data, 'action_slot', None))] + [(strip.action, getattr(strip, 'action_slot', None)) for track in data.nla_tracks for strip in track.strips]
        for action, slot in pairs:
            if action is None: continue
            for layer in action.layers:
                for strip in layer.strips:
                    bag = strip.channelbag(slot) if slot is not None else None
                    curves += [c for c in (bag.fcurves if bag is not None else []) if c.data_path == path]
    if not curves and socket.default_value >= 0.999: return None
    value = tree.nodes.new('ShaderNodeValue'); value.name = 'alpha'; value.outputs[0].default_value = socket.default_value
    for curve in curves: curve.data_path = 'nodes["alpha"].outputs[0].default_value'
    tree.links.new(value.outputs[0], socket)
    return value.outputs[0]

def faded(tree, shader, alpha):
    # the shader, seen through as much as the material is transparent
    if alpha is None: return shader
    clear = tree.nodes.new('ShaderNodeBsdfTransparent'); mix = tree.nodes.new('ShaderNodeMixShader')
    tree.links.new(alpha, mix.inputs[0]); tree.links.new(clear.outputs[0], mix.inputs[1]); tree.links.new(shader, mix.inputs[2])
    return mix.outputs[0]

def graphic(tree, surface, alpha=None):
    # darkens crevices and lights the outline; returns the new surface socket
    nodes, links = tree.nodes, tree.links
    occlusion = nodes.new('ShaderNodeAmbientOcclusion'); occlusion.inputs['Distance'].default_value = 0.6; occlusion.samples = 16
    deepen = nodes.new('ShaderNodeMath'); deepen.operation = 'POWER'; deepen.inputs[1].default_value = 1.8; links.new(occlusion.outputs['AO'], deepen.inputs[0])
    for node in list(nodes):
        if node.bl_idname != 'ShaderNodeBsdfPrincipled': continue
        base = node.inputs['Base Color']; mix = nodes.new('ShaderNodeMix'); mix.data_type = 'RGBA'; mix.blend_type = 'MULTIPLY'; mix.inputs[0].default_value = 1.0
        if base.links: links.new(base.links[0].from_socket, mix.inputs[6])
        else: mix.inputs[6].default_value = base.default_value
        links.new(deepen.outputs[0], mix.inputs[7]); links.new(mix.outputs[2], base)
    edge = nodes.new('ShaderNodeLayerWeight'); edge.inputs['Blend'].default_value = 0.2
    sharpen = nodes.new('ShaderNodeMath'); sharpen.operation = 'POWER'; sharpen.inputs[1].default_value = 3.0; links.new(edge.outputs['Facing'], sharpen.inputs[0])
    glow = nodes.new('ShaderNodeEmission'); glow.inputs['Color'].default_value = (0.85, 0.92, 1.0, 1.0); links.new(sharpen.outputs[0], glow.inputs['Strength'])
    scale = nodes.new('ShaderNodeMath'); scale.operation = 'MULTIPLY'; scale.inputs[1].default_value = 0.18; links.new(sharpen.outputs[0], scale.inputs[0]); links.new(scale.outputs[0], glow.inputs['Strength'])
    if alpha is not None:
        fade = nodes.new('ShaderNodeMath'); fade.operation = 'MULTIPLY'; links.new(scale.outputs[0], fade.inputs[0]); links.new(alpha, fade.inputs[1]); links.new(fade.outputs[0], glow.inputs['Strength'])
    add = nodes.new('ShaderNodeAddShader'); links.new(surface, add.inputs[0]); links.new(glow.outputs[0], add.inputs[1])
    return add.outputs[0]

def prepare_materials():
    switches = []
    for material in bpy.data.materials:
        tree = material.node_tree
        if tree is None or material.name == 'catcher': continue
        output = next((n for n in tree.nodes if n.bl_idname == 'ShaderNodeOutputMaterial' and n.is_active_output), None)
        if output is None or not output.inputs['Surface'].links: continue
        original = output.inputs['Surface'].links[0].from_socket
        team = material.name.split('.')[0].split(' / ')[0].strip() == 'team'
        alpha = alpha_source(tree)
        if team:
            # colour layer: only the highlights of the paint; mask layer: the lit paint as a mid grey surface, so the mask carries the shading
            color = tree.nodes.new('ShaderNodeBsdfPrincipled'); color.inputs['Base Color'].default_value = (0.0, 0.0, 0.0, 1.0); color.inputs['Roughness'].default_value = 0.45
            if alpha is not None: tree.links.new(alpha, color.inputs['Alpha'])
            mask = tree.nodes.new('ShaderNodeBsdfDiffuse'); mask.inputs['Color'].default_value = (0.5, 0.5, 0.5, 1.0)
            switches.append((tree, output, color.outputs[0], faded(tree, mask.outputs[0], alpha)))
        else:
            mask = tree.nodes.new('ShaderNodeBsdfDiffuse'); mask.inputs['Color'].default_value = (0.0, 0.0, 0.0, 1.0)
            if LOOK == 'graphic': original = graphic(tree, original, alpha)
            switches.append((tree, output, original, faded(tree, mask.outputs[0], alpha)))
    return switches

def set_pass(name, switches, meshes, catcher, scene):
    for tree, output, color, mask in switches:
        tree.links.new(mask if name == 'm' else color, output.inputs['Surface'])
    for o in meshes: o.visible_camera = name != 's'
    catcher.visible_camera = name == 's'  # the ground stays in every pass and only shows, as a shadow, in the shadow pass
    # the shadow layer is the key light's shadow alone: with the sky and the other lights it would carry a wide faint haze
    for other in ('fill', 'rim'): bpy.data.objects[other].hide_render = name == 's'
    for node, strength in (('sky', 0.55), ('ground', 0.30)): scene.world.node_tree.nodes[node].inputs[1].default_value = 0.0 if name == 's' else strength
    # the shadow is a soft shape: 16 fixed samples and the denoiser give the same picture as more, in less than half the time
    scene.cycles.samples = {'c': 96, 'm': 32, 's': 16}[name]; scene.cycles.use_adaptive_sampling = name != 's'
    if LOOK == 'graphic':
        try: scene.view_settings.look = 'Medium High Contrast' if name == 'c' else 'None'
        except Exception as error: print('RENDER look kept:', error)
        bpy.data.objects['rim'].data.energy = 1.0  # a stronger light from behind picks out the outline
    if ENGINE == 'eevee':
        # no shadow catcher here: the shadow layer is the ground lit by the key light alone, dimmed so that the lit ground stays below white
        bpy.data.objects['key'].data.energy = 1.0 if name == 's' else KEY_STRENGTH
        scene.render.film_transparent = name != 's'

STARTS = {}  # clip name -> the frame its strips begin at

def animated(objects):
    # everything that carries clip tracks: the objects, and the materials and node trees of their meshes
    found = list(objects)
    for o in objects:
        for slot in getattr(o, 'material_slots', []):
            material = slot.material
            for block in (material, material.node_tree if material else None):
                if block is not None and block not in found: found.append(block)
    return [b for b in found if b.animation_data is not None]

OPENING = ('Construct', 'SetUp')  # clips that come before all others: what they leave behind is how the other clips find it
CURVES = []  # one entry per animated block: (block, {(data path, index): {clip: (curve, strip)}})
DEFAULTS = {}  # clip -> [(owner, attribute, index, value)] for every animated value the clip itself does not move

def clips_of(objects):
    found = {}; STARTS.clear(); CURVES.clear(); DEFAULTS.clear()
    for o in animated(objects):
        table = {}
        for track in o.animation_data.nla_tracks:
            for strip in track.strips:
                found[track.name] = max(found.get(track.name, 0.0), strip.frame_end - strip.frame_start)
                STARTS[track.name] = min(STARTS.get(track.name, strip.frame_start), strip.frame_start)
                slot = getattr(strip, 'action_slot', None)
                if strip.action is None or slot is None: continue
                for layer in strip.action.layers:
                    for part in layer.strips:
                        bag = part.channelbag(slot)
                        for curve in (bag.fcurves if bag is not None else []): table.setdefault((curve.data_path, curve.array_index), {}).setdefault(track.name, (curve, strip))
        CURVES.append((o, table))
    names = sorted(found, key=lambda n: (ORDER.index(n) if n in ORDER else len(ORDER), n))
    return [(n, found[n]) for n in names]

def defaults(clip):
    # A part that has no track in a clip keeps the last value written to it, so every value the clip does not move is set here:
    # to the end of an opening clip that moves it, else to the start of the first clip (in clip order) that moves it.
    # A wreck that grows from nothing in Death is so hidden in every other clip, and a part that SetUp fades in is fully there.
    if clip in DEFAULTS: return DEFAULTS[clip]
    out = []
    for block, table in CURVES:
        for (path, index), by_clip in table.items():
            if clip in by_clip: continue
            source = sorted(by_clip, key=lambda n: (n not in OPENING, ORDER.index(n) if n in ORDER else len(ORDER), n))[0]
            curve, strip = by_clip[source]
            value = curve.evaluate(strip.action_frame_end if source in OPENING else strip.action_frame_start)
            head, _, attribute = path.rpartition('.')
            try: owner = block.path_resolve(head) if head else block
            except ValueError: continue
            out.append((owner, attribute, index, value))
    DEFAULTS[clip] = out
    return out

def play(objects, clip):
    for o in animated(objects):
        o.animation_data.action = None
        for track in o.animation_data.nla_tracks: track.mute = track.name != clip
    for owner, attribute, index, value in defaults(clip):
        target = getattr(owner, attribute)
        if hasattr(target, '__len__'): target[index] = value
        else: setattr(owner, attribute, value)

def largest_move(scene, objects, meshes, clip, length, ppm):
    # the largest move of a sampled point of the shown meshes from one frame of the time line to the next, in pixels at ppm, as the view sees it
    play(objects, clip); start = STARTS.get(clip, 1.0); previous = None; largest = 0.0
    picks = {o.name: range(0, len(o.data.vertices), max(1, len(o.data.vertices) // MOTION_POINTS)) for o in meshes}
    for t in range(int(round(length)) + 1):
        scene.frame_set(int(start + t)); graph = bpy.context.evaluated_depsgraph_get(); points = []
        for o in meshes:
            evaluated = o.evaluated_get(graph); mesh = evaluated.to_mesh(); vertices = mesh.vertices
            for i in picks[o.name]:
                if i < len(vertices):
                    p = evaluated.matrix_world @ vertices[i].co; points.append((p.x, p.y * DEPTH + p.z * RISE))
            evaluated.to_mesh_clear()
        if previous is not None and len(previous) == len(points):
            largest = max([largest] + [math.hypot(a[0] - b[0], a[1] - b[1]) for a, b in zip(previous, points)])
        previous = points
    return largest * ppm

def exact_extent(evaluated):
    # the farthest point of an evaluated mesh from the vertical through the origin, and its lowest and highest point; None when it is
    # scaled to nothing
    matrix = numpy.array(evaluated.matrix_world)
    if abs(numpy.linalg.det(matrix[:3, :3])) < 1e-12 or not len(evaluated.data.vertices): return None
    points = numpy.empty(len(evaluated.data.vertices) * 3); evaluated.data.vertices.foreach_get('co', points)
    points = points.reshape(-1, 3) @ matrix[:3, :3].T + matrix[:3, 3]
    return float(numpy.hypot(points[:, 0], points[:, 1]).max()), float(points[:, 2].min()), float(points[:, 2].max())

def subtree(roots):
    # the objects named and all their descendants
    found = set(); waiting = [bpy.data.objects[n] for n in roots]
    while waiting:
        o = waiting.pop(); found.add(o); waiting += list(o.children)
    return found

SEEN_THROUGH = ('Rotor',)  # parts that turn too fast to hide what lies behind them

def part_points(names):
    # the points of the evaluated meshes of the objects named, in the world, or None when one of them is scaled to nothing
    graph = bpy.context.evaluated_depsgraph_get(); found = []
    for name in names:
        evaluated = bpy.data.objects[name].evaluated_get(graph); mesh = evaluated.to_mesh(); points = numpy.empty(len(mesh.vertices) * 3)
        mesh.vertices.foreach_get('co', points); evaluated.to_mesh_clear(); matrix = numpy.array(evaluated.matrix_world)
        if abs(numpy.linalg.det(matrix[:3, :3])) < 1e-12: return None
        found.append(points.reshape(-1, 3) @ matrix[:3, :3].T + matrix[:3, 3])
    return numpy.concatenate(found)

def middle_of(points):
    return (points.min(axis=0) + points.max(axis=0)) / 2

def barrel_ends(points):
    # the points of the front end and of the rear of a barrel, and its direction: ahead at first, then from the rear to the front end, until it settles
    along = numpy.array([0.0, -1.0, 0.0])
    for _ in range(4):
        depth = points @ along; length = depth.max() - depth.min()
        front = numpy.nonzero(depth >= depth.max() - 0.04 * length)[0]; rear = numpy.nonzero(depth <= depth.min() + 0.3 * length)[0]
        along = middle_of(points[front]) - middle_of(points[rear]); along /= numpy.linalg.norm(along)
    return front, rear

def is_hidden(scene, point, along, own, row, facings):
    # whether something of the model but the muzzle's own parts lies between the camera and the point just ahead of a muzzle, in the facing of a row
    turn = 2 * math.pi * row / facings - math.pi if facings > 1 else 0.0; back = -math.cos(ELEVATION)
    toward = Vector((-math.sin(turn) * back, math.cos(turn) * back, math.sin(ELEVATION))); at = Vector(point) + Vector(along) * 0.06; graph = bpy.context.evaluated_depsgraph_get()
    while True:
        hit, place, _, _, found, _ = scene.ray_cast(graph, at + toward * 0.02, toward)
        if not hit or not found.hide_render and found.name not in own and not any(part in found.name for part in SEEN_THROUGH): return hit
        at = place

def measure_muzzles(scene, objects, name, layout, plan, facings):
    # per column of the plan the muzzles of the asset: [x, y, z, along x, along y, along z, hidden per facing (1 or 0)] each, or None where the
    # part is not there
    entry = MUZZLES[name]; clip, at = entry['aim']; first = next(c['first'] for c in layout if c['name'] == clip)
    barrels = [[b['part']] if isinstance(b['part'], str) else b['part'] for b in entry['barrels']]
    def pose(column):
        clip, _, frame = plan[column]; play(objects, clip); scene.frame_set(int(frame), subframe=frame - int(frame))
    pose(first + at); ends = [barrel_ends(part_points(parts)) for parts in barrels]; columns = []
    for column in range(len(plan)):
        pose(column); found = []
        for barrel, parts, (front, rear) in zip(entry['barrels'], barrels, ends):
            points = part_points(parts)
            if points is None: found.append(None); continue
            tip = middle_of(points[front]); along = tip - middle_of(points[rear])
            along /= numpy.linalg.norm(along); place = middle_of(points) if barrel.get('middle') else tip
            hidden = [0] * facings if barrel.get('middle') else [int(is_hidden(scene, place, along, parts, row, facings)) for row in range(facings)]
            found.append([round(float(v), 4) for v in (*place, *along)] + [hidden])
        columns.append(found)
    return columns

def holdout_material():
    # a surface that hides what lies behind it and shows nothing itself, in the colour and the mask pass
    material = bpy.data.materials.new('holdout'); material.use_nodes = True; tree = material.node_tree; tree.nodes.clear()
    hole = tree.nodes.new('ShaderNodeHoldout'); out = tree.nodes.new('ShaderNodeOutputMaterial'); tree.links.new(hole.outputs[0], out.inputs['Surface'])
    return material

def remove_model(objects):
    for o in objects: bpy.data.objects.remove(o, do_unlink=True)
    for block in (bpy.data.meshes, bpy.data.materials, bpy.data.images, bpy.data.actions, bpy.data.armatures):
        for item in list(block):
            if item.users == 0 and item.name != 'catcher': block.remove(item)

def render_model(scene, rig, camera, catcher, path):
    path, _, part_name = path.partition('::')
    model = os.path.splitext(os.path.basename(path))[0]; part = PARTS[part_name] if part_name else None; name = part_name or model
    target = os.path.join(OUT, name); os.makedirs(target, exist_ok=True)
    objects, meshes = import_model(path)
    roots = [o for o in objects if o.parent is None]
    if model in SCALES:
        for o in roots: o.scale = tuple(v * SCALES[model] for v in o.scale)
    switches = prepare_materials()
    holdouts = []
    if part:
        shown = subtree(part['roots']) if 'roots' in part else set(objects) - subtree(part['hide'])
        holdouts = [bpy.data.objects[n] for n in part.get('holdout', [])]
        hole = holdout_material() if holdouts else None
        for o in holdouts:
            for slot in o.material_slots: slot.material = hole
        for o in meshes:
            if o not in shown and o not in holdouts: o.hide_render = True
        meshes = [o for o in meshes if o in shown and o not in holdouts]
    fps = scene.render.fps
    clips = clips_of(objects)
    if ONLY_CLIP: clips = [c for c in clips if c[0] == ONLY_CLIP]
    if part: clips = [c for c in clips if c[0] in part.get('clips', [])]
    plan = []  # (clip played, column, scene frame)
    layout = []
    aims = next(({k: float(v) for k, v in o['aims'].items()} for o in roots if 'aims' in o), {})
    facings = part['facings'] if part else FACINGS if any(c in TURNING for c, _ in clips) or name.startswith(('faber-jack-', 'faber-hauler-')) else 1
    for clip, length in clips:
        seconds = length / fps; loop = LISTED_LOOPS.get(model, {}).get(clip, clip in LOOPS)
        count = FRAMES.get(clip, max(4, min(8, round(seconds * 8))))
        if facings == 1: count = STILL_FRAMES.get(clip, max(count, min(STILL_LIMIT, round(seconds * STILL_RATE))))
        if facings == 1 and clip == 'Death' and any(o.get('exactBounds') for o in objects): count = BROKEN_DEATH_FRAMES
        count = ASSET_FRAMES.get(name, {}).get(clip, count)
        if seconds < 0.01: count = 1  # a single pose
        hovering = clip == 'Fly' and name in FLYERS
        if hovering: count = HOVER_FRAMES
        if clip in aims and name in FLYERS and not TEST:
            # the shot over the clip's length before its aim tail, then the aim tail
            shot = aims[clip] / fps
            entry = {'name': clip, 'first': len(plan), 'count': count + AIM_FRAMES, 'seconds': round(shot, 3), 'loop': loop, 'aim': AIM_FRAMES}
            layout.append(entry)
            times = [shot * i / count for i in range(count)] + [shot + AIM_SECONDS * i / AIM_FRAMES for i in range(AIM_FRAMES)]
            plan += [(clip, len(plan) + i, STARTS.get(clip, 1.0) + t * fps) for i, t in enumerate(times)]
            continue
        ticked = loop and count > 1 and (clip not in EVEN or hovering) and not name.startswith(('faber-jack-', 'faber-hauler-'))  # modules loop at the game's own rate
        ticks = max(1, round(seconds * TICK_RATE))
        if ticked and clip not in MOVING:
            move = largest_move(scene, objects, meshes, clip, length, PPM * render_ppm(model) // BASE_PPM * (2 / 3 if model in PEOPLE else 1))
            most = min(ticks if facings == 1 else min(ticks, round(seconds * FACING_LOOP_RATE)), LOOP_LIMITS.get(name, ticks) if clip == 'Idle' else ticks)
            count = max(count, min(most, math.ceil(length * move / MOVE_LIMIT)))
            print('RENDER %s %s: largest move %.2f pixels a time line frame, %d frames' % (name, clip, move, count), flush=True)
        if TEST: count = min(count, 2)
        starts = [ticks * i // count for i in range(count)] if ticked and count <= ticks else None
        entry = {'name': clip, 'first': len(plan), 'count': count, 'seconds': round(seconds, 3), 'loop': loop}
        if starts: entry['waits'] = [b - a for a, b in zip(starts, starts[1:] + [ticks])]
        layout.append(entry)
        for i in range(count):
            t = seconds * starts[i] / ticks if starts else seconds * i / count if loop else seconds * i / max(count - 1, 1)
            plan.append((clip, len(plan), STARTS.get(clip, 1.0) + t * fps))
    lengths = dict(clips_of(objects)) if part else {}
    for pose, (clip, at) in (part.get('poses', {}) if part else {}).items():
        layout.append({'name': pose, 'first': len(plan), 'count': 1, 'seconds': 0, 'loop': False})
        plan.append((clip, len(plan), STARTS.get(clip, 1.0) + at * lengths[clip]))
    if not plan: plan = [(None, 0, 1.0)]; layout.append({'name': 'Still', 'first': 0, 'count': 1, 'seconds': 0, 'loop': False})
    pivot = (0.0, 0.0)
    if part and 'pivot' in part:
        # the turret turns about its pivot: the model moves so that the pivot stands over the origin
        play(objects, plan[0][0]); scene.frame_set(int(plan[0][2]), subframe=plan[0][2] - int(plan[0][2]))
        place = bpy.data.objects[part['pivot']].matrix_world.translation; pivot = (place.x, place.y)
        for o in roots: o.location = (o.location.x - pivot[0], o.location.y - pivot[1], o.location.z)
    if name in MUZZLES and SHARE == 0:
        json.dump({'columns': measure_muzzles(scene, objects, name, layout, plan, facings)}, open(os.path.join(target, 'muzzles.json'), 'w'))
    if MEASURE:
        listed = json.load(open(os.path.join(target, 'meta.json')))['clips']
        if listed != layout: raise ValueError('the frames of %s are not those of its model: render it again' % name)
        print('RENDER %s: %s' % (name, 'muzzles measured' if name in MUZZLES else 'no muzzles'), flush=True)
        remove_model(objects)
        return
    # bounds over every sampled frame
    radius = 0.0; low = 0.0; high = 0.0
    for clip, column, frame in plan:
        play(objects, clip); scene.frame_set(int(frame), subframe=frame - int(frame))
        graph = bpy.context.evaluated_depsgraph_get()
        for o in meshes:
            evaluated = o.evaluated_get(graph)
            if o.get('exactBounds'):
                # a part that turns far from the axes of its box (a falling piece of a broken building) is measured by its points
                found = exact_extent(evaluated)
                if found is not None: radius = max(radius, found[0]); low = min(low, found[1]); high = max(high, found[2])
                continue
            for corner in evaluated.bound_box:
                p = evaluated.matrix_world @ Vector(corner)
                radius = max(radius, math.hypot(p.x, p.y)); low = min(low, p.z); high = max(high, p.z)
    radius *= 1.06; high += 0.05
    reach = radius + high * (SHADOW_REACH + 0.15) + 0.4  # the picture must hold the whole shadow; its soft edge grows with height
    ppm = PPM * render_ppm(model) // BASE_PPM  # --ppm is the density of every asset but the people (scale.py), which have twice it
    if part: ppm = json.load(open(os.path.join(OUT, part['model'], 'meta.json')))['ppm']  # a part has the density of its whole model, rendered before it
    low = max(low, -0.3)  # parts under the ground are cut by the ground anyway
    # The shadow falls to the right and away from the viewer only, so the picture is not centred on the model:
    # left and below the origin it holds the model alone, right and above it the shadow too. All sizes in pixels from the origin's place on the picture.
    near = radius + high * 0.1 + 0.4
    left = 2 * math.ceil(near * ppm / 2); right = 2 * math.ceil(reach * ppm / 2)
    above = 2 * math.ceil(max(reach * DEPTH, near * DEPTH + high * RISE) * ppm / 2); below = 2 * math.ceil((near * DEPTH - low * RISE) * ppm / 2)
    right += (left + right) % 4; below += (above + below) % 4
    width = left + right; height = above + below
    scene.render.resolution_x = width; scene.render.resolution_y = height
    camera.data.ortho_scale = width / ppm
    distance = 100.0
    # the camera looks at the point of the model's plane that lies in the middle of the picture: 'aside' metres right of the origin and 'up' metres up the picture
    aside = (width / 2 - left) / ppm; up = (above - height / 2) / (ppm * STRETCH)
    camera.location = (aside, -distance * math.cos(ELEVATION) + up * math.sin(ELEVATION), distance * math.sin(ELEVATION) + up * math.cos(ELEVATION))
    rows = [0, 3] if TEST and facings > 1 else list(range(facings))
    side = int(round(math.sqrt(facings)))
    grid = facings > 1 and not TEST and not SINGLE and side * side == facings
    # the facings lie in a side x side layout on the ground; one picture shows a part of it: all of it, or some of its rows, or some cells of one row
    part_columns, part_rows = side, side
    while grid and part_columns * part_rows * width * height > GRID_PIXELS and part_rows > 1: part_rows = (part_rows + 1) // 2
    while grid and part_columns * part_rows * width * height > GRID_PIXELS and part_columns > 1: part_columns = (part_columns + 1) // 2
    parts = [(i, j) for j in range(0, side, part_rows) for i in range(0, side, part_columns)] if grid else []
    meta = {'asset': name, 'ppm': ppm, 'width': width, 'height': height, 'anchor': {'x': left, 'y': above}, 'elevation': round(math.degrees(ELEVATION), 1), 'engine': ENGINE, 'look': LOOK, **({'shadowLayer': 'light'} if ENGINE == 'eevee' else {}), 'depthScale': round(DEPTH, 4), 'heightScale': round(RISE, 4),
            'facings': facings, 'columns': len(plan), **({'model': model, 'pivot': [round(v, 4) for v in pivot]} if part else {}), **({'grid': {'columns': side, 'rows': side, 'partColumns': part_columns, 'partRows': part_rows}} if grid else {}), 'clips': layout, 'bounds': {'radius': round(radius, 3), 'reach': round(reach, 3), 'low': round(low, 3), 'high': round(high, 3)}}
    if SHARE == 0: json.dump(meta, open(os.path.join(target, 'meta.json'), 'w'), indent=1)
    began = time.time(); done = 0
    extras = []
    if grid:
        # the model moves into a collection of its own and is shown through one instance per facing: turning the model is the same as turning camera and lights round it
        holder = bpy.data.collections.new('model')
        for o in objects:
            for collection in list(o.users_collection): collection.objects.unlink(o)
            holder.objects.link(o)
        for row in rows:
            heading = 2 * math.pi * row / facings
            instance = bpy.data.objects.new('facing%02d' % row, None); scene.collection.objects.link(instance)
            instance.instance_type = 'COLLECTION'; instance.instance_collection = holder
            # cell (i, j) of the picture, j counted from the top; a step up the picture is a step away from the camera on the ground
            i, j = row % side, row // side
            instance.location = ((i - (side - 1) / 2) * width / ppm, ((side - 1) / 2 - j) * height / (ppm * DEPTH), 0.0)
            instance.rotation_euler = (0.0, 0.0, math.pi - heading)
            extras.append(instance)
        rig.rotation_euler = (0.0, 0.0, 0.0)
    # layer by layer over all poses, so the materials are switched three times per model: a switch makes the renderer build its shaders again
    for layer in ('c', 'm', 's'):
        switched = False
        for clip, column, frame in plan:
            if column % SHARES != SHARE: continue
            if grid: wanted = [(k, i, j) for k, (i, j) in enumerate(parts) if not os.path.exists(os.path.join(target, 'g%03d_k%02d_%s.png' % (column, k, layer)))]
            else: wanted = [row for row in rows if not os.path.exists(os.path.join(target, 'f%03d_r%02d_%s.png' % (column, row, layer)))]
            if not wanted: continue
            if not switched:
                set_pass(layer, switches, meshes + holdouts, catcher, scene); switched = True
                for o in holdouts: o.hide_render = layer == 's'  # a holdout casts no shadow
                for instance in extras: instance.visible_camera = layer != 's'
            play(objects, clip); scene.frame_set(int(frame), subframe=frame - int(frame))
            if grid:
                for k, i, j in wanted:
                    columns, lines = min(part_columns, side - i), min(part_rows, side - j)
                    # the camera slides over the layout to the part: its middle cell column and row, measured from the middle of the layout
                    across = (i + (columns - 1) / 2 - (side - 1) / 2) * width / ppm; away = ((side - 1) / 2 - j - (lines - 1) / 2) * height / (ppm * DEPTH)
                    rig.location = (across, away, 0.0)
                    scene.render.resolution_x = columns * width; scene.render.resolution_y = lines * height; camera.data.ortho_scale = columns * width / ppm
                    scene.render.filepath = os.path.join(target, 'g%03d_k%02d_%s.png' % (column, k, layer))
                    bpy.ops.render.render(write_still=True)
                    done += 1
                continue
            for row in wanted:
                heading = 2 * math.pi * row / facings if facings > 1 else math.pi
                rig.rotation_euler = (0.0, 0.0, heading - math.pi)
                scene.render.filepath = os.path.join(target, 'f%03d_r%02d_%s.png' % (column, row, layer))
                bpy.ops.render.render(write_still=True)
                done += 1
    for instance in extras: bpy.data.objects.remove(instance, do_unlink=True)
    rig.location = (0.0, 0.0, 0.0)
    if grid: bpy.data.collections.remove(holder)
    print('RENDER %s: %d clips, %d columns, %d facings, canvas %dx%d, %d renders in %.0fs' % (name, len(clips), len(plan), facings, width, height, done, time.time() - began), flush=True)
    remove_model(objects)

scene = setup_scene()
rig, camera, catcher = build_rig(scene)
for path in args:
    try: render_model(scene, rig, camera, catcher, path)
    except Exception as error:
        import traceback; traceback.print_exc(); print('RENDER FAILED', path, error, flush=True)
