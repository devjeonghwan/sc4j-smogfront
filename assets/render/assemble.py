# Builds the sprite sheets of the pack from rendered frames, one sheet per clip of every asset:
#   <asset>-<clip>.blocks (the textures, block-compressed) and <asset>-<clip>.json (frame size, columns, rows, anchor, muzzles, animations)
# Columns are the clip's frames, rows the facings. Each clip is cropped to its own content, so each JSON has its own frame size and anchor.
# Sheets hold BASE_PPM pixels per metre (scale.py), so the game draws them at WORLD_PPM / BASE_PPM of their size at zoom 1.
# Every frame cell has an empty border of GUTTER pixels, and cell sizes and the offsets of the cells from the anchor are multiples of the 4 pixel
# block, so the blocks of every clip of an asset line up and no block holds two cells. A sheet whose frames do not fit blocks.LIMIT pixels across in
# one row per facing has its frames wrapped into more rows of cells, in frame order. The .blocks format is in blocks.py.
# Layer "colour": the picture with its team colour paint in black and its shadow under it as black; layer "team": white with the team colour
# mask in alpha, weighted by the picture's coverage, absent when the clip has no team colour.
# Muzzles (the JSON's "muzzles" for an asset of muzzles.py): per frame, for each muzzle in the order they fire, its x and y in sheet pixels from the
# anchor, the direction it points in on the screen, in degrees clockwise from up, and 1 if the picture hides it, else 0; empty where a frame does
# not have the part. They are the marked
# parts of the model (muzzles.json, written by render_sprites.py) seen by the camera of the frames. "muzzleDelays", in the sheet of the attack
# clip: for each muzzle the ticks from the shot until it fires.
# --definitions writes only the JSON of the sheets, for frames whose sheets are built.
# A part of a model (parts.py) is anchored at the height its whole model is; a turret's clip sheets have no shadow, and its shadow is the
# sheet <asset>-shadow: one frame per facing, the shadow of the first frame of its first clip.
# The sheets of a flying unit's asset (flyers.py) have no shadow: the game draws it.
# <asset>.json lists the asset's clips. A preview shows the first frame of every clip with team colour and shadow:
# <asset>_preview.png next to the sheets, or <previews dir>/<asset>.png with --previews. --png <dir> also writes each sheet as PNG pictures
# (<sheet>.png the colour layer, <sheet>_team.png the team mask) in the layout of the engine's sprite sheets, one row per facing.
# Usage: python assemble.py [--previews <dir>] [--portraits <dir>] [--png <dir>] <frames dir> <sheets dir> [asset ...]
import sys, os, re, json, glob
from PIL import Image
import numpy as np
import frames as cache
from blocks import BLOCK, wrap, to_atlas, write_blocks
from parts import PARTS, is_turret
from flyers import FLYERS
from muzzles import MUZZLES
from scale import BASE_PPM, WORLD_PPM, PEOPLE, render_ppm

AIM_SECONDS = 0.6  # the length of the aim tail of an attack clip of a flying unit (render_sprites.py)

ARGS = sys.argv[1:]; PREVIEWS = None
if '--previews' in ARGS:
    at = ARGS.index('--previews'); PREVIEWS = ARGS[at + 1]; del ARGS[at:at + 2]; os.makedirs(PREVIEWS, exist_ok=True)
PORTRAITS = None
if '--portraits' in ARGS:
    at = ARGS.index('--portraits'); PORTRAITS = ARGS[at + 1]; del ARGS[at:at + 2]; os.makedirs(PORTRAITS, exist_ok=True)
PNG = None
if '--png' in ARGS:
    at = ARGS.index('--png'); PNG = ARGS[at + 1]; del ARGS[at:at + 2]; os.makedirs(PNG, exist_ok=True)
DEFINITIONS = '--definitions' in ARGS
if DEFINITIONS: ARGS.remove('--definitions')
SOURCE, TARGET = ARGS[0], ARGS[1]; WANTED = ARGS[2:]
SHADOW_FLOOR = 8; SHADOW_STRENGTH = 0.55
GUTTER = 2; TEXELS_PER_UNIT = BASE_PPM // WORLD_PPM
EDGE = 2  # the renderer leaves a faint line in the outermost pixels
GROUND = np.array([104, 96, 90.0]); TEAM = np.array([40, 110, 230.0])

def file_name(clip): return re.sub(r'(?<!^)(?=[A-Z])', '-', clip).lower()  # BraceIn -> brace-in

# The animation kind a clip plays as: the engine's kinds for standing, moving, attacking, construction and death, else a kind named after the clip.
KINDS = {'Idle': 'idle', 'Still': 'idle', 'Walk': 'walk', 'Drive': 'walk', 'Fly': 'walk', 'Attack': 'attack', 'Fire': 'attack', 'Construct': 'construct', 'Death': 'death'}
TICKS_PER_SECOND = 20; STILL_WAIT = 30

def kind_of(clip): return KINDS.get(clip, file_name(clip))

# A unit that turns and moves is anchored at the middle of its body, so its position, collision box and selection box lie on the body the
# player sees and clicks. Buildings, and vehicles that deploy into buildings ("-packed"), stay anchored at their ground point.
GROUNDED = ('-packed',)

def body_lift(built, rows, unit):
    # how far the middle of the body lies above the ground point, in rendered pixels: the mean over the facings of the standing clip's first frame,
    # in whole units (the rendered pixels of one pixel of the game's world)
    names = [clip['name'] for clip, _, _, _, _, _ in built]; at = names.index('Idle') if 'Idle' in names else names.index('Still') if 'Still' in names else 0
    _, sheet, fw, fh, _, cy = built[at]; alpha = sheet[0][:, :fw, 3]; middles = []
    for row in range(rows):
        lines = np.nonzero(alpha[row * fh:(row + 1) * fh].max(axis=1) > alpha.max() / 8)[0]
        if len(lines): middles.append(cy - (lines[0] + lines[-1] + 1) / 2)
    return max(0, int(round(sum(middles) / len(middles) / unit))) * unit if middles else 0

def model_lift(asset, unit):
    # body_lift of a whole model from its frames in the cache: how far the middle of its body lies above its ground point, in rendered pixels
    folder = os.path.join(SOURCE, asset); meta = json.load(open(os.path.join(folder, 'meta.json')))
    if meta['facings'] == 1 or asset.endswith(GROUNDED): return 0
    names = [clip['name'] for clip in meta['clips']]; clip = meta['clips'][names.index('Idle') if 'Idle' in names else names.index('Still') if 'Still' in names else 0]
    alphas = [load(folder, meta, clip['first'], row, 'c')[..., 3] for row in range(meta['facings'])]; top = max(a.max() for a in alphas); middles = []
    for alpha in alphas:
        lines = np.nonzero(alpha.max(axis=1) > top / 8)[0]
        if len(lines): middles.append(meta['anchor']['y'] - (lines[0] + lines[-1] + 1) / 2)
    return max(0, int(round(sum(middles) / len(middles) / unit))) * unit if middles else 0

def program(clip, kind):
    # every frame of the clip in order, held for the clip's own time, or for the ticks the render gave each frame ('waits');
    # a looping clip and an attack start over, any other clip ends on its last frame
    wait = max(1, round(clip['seconds'] * TICKS_PER_SECOND / clip['count'])) if clip['count'] > 1 else STILL_WAIT
    waits = clip.get('waits') or [wait] * clip['count']
    steps = [step for frame in range(clip['count']) for step in ({'frame': frame}, {'wait': waits[frame]})]
    return steps + [{'jump': kind} if clip['loop'] or clip['count'] == 1 or kind == 'attack' else {'end': True}]

HOLD_WAIT = 40

def is_attack(asset, clip):
    # Attack, Fire, BraceAttack, or the clip the asset shoots with (muzzles.py)
    return clip['name'] in ('Attack', 'Fire') or clip['name'].endswith('Attack') or asset in MUZZLES and clip['name'] == MUZZLES[asset]['aim'][0]

def shot_wait(clip): return max(1, round(clip['seconds'] * TICKS_PER_SECOND / (clip['count'] - clip.get('aim', 0))))  # the ticks of a frame of a shot

def shot_start(asset): return MUZZLES[asset]['barrels'][0]['fires'] if asset in MUZZLES else 0  # the frame of the attack clip the shot leaves in

def attack_programs(asset, clip, kind):
    # kind ("attack", or a unit form's own kind such as "brace-attack"), "refire" and "refire-again": fire once and hold the aim.
    # A shot leaves with the first frame of the program, so the program starts with the frame the first muzzle fires in (muzzles.py). The frames
    # before it, which raise the weapon, are left out, or follow the shot for a weapon that is drawn back again ('returns').
    # The game starts kind for the first shot at a target and the two others in turn for each further shot, so the weapon stays up between shots.
    # A clip with an aim tail (render_sprites.py, flying units) holds the aim by looping the tail, whose rotors keep turning.
    aim = clip.get('aim', 0); shot = clip['count'] - aim; wait = shot_wait(clip); start = shot_start(asset)
    order = list(range(start, shot)) + (list(range(start)) if MUZZLES.get(asset, {}).get('returns') else [])
    aim_wait = max(1, round(AIM_SECONDS * TICKS_PER_SECOND / aim)) if aim else 0
    def program_of(label):
        steps = [step for frame in order for step in ({'frame': frame}, {'wait': wait})] + [{'label': label}]
        if aim: return steps + [step for frame in range(shot, clip['count']) for step in ({'frame': frame}, {'wait': aim_wait})] + [{'jump': label}]
        return steps + [{'frame': order[-1]}, {'wait': HOLD_WAIT}, {'jump': label}]
    return {name: program_of(name + '-hold') for name in (kind, 'refire', 'refire-again')}

def animations(asset, clip, standing):
    kind = kind_of(clip['name']); programs = {kind: program(clip, kind)}
    # a clip that is no attack by its name and that the asset shoots with plays as both
    if is_attack(asset, clip) and clip['count'] > 1: programs = {**({kind: programs[kind]} if kind == 'cast' else {}), **attack_programs(asset, clip, 'attack' if kind == 'cast' else kind)}
    # an asset with no standing clip stands on the first frame of this one; a flying unit stands in its hover loop (its Fly)
    if standing and asset in FLYERS: programs = {'idle': program(clip, 'idle'), **programs}
    elif standing: programs = {'idle': [{'frame': 0}, {'wait': STILL_WAIT}, {'jump': 'idle'}], **programs}
    return programs

def write_definition(path, definition, muzzles, programs):
    # muzzles: the numbers of each frame, written one frame per line, or None
    text = json.dumps(definition, indent=1)[:-2]
    if muzzles is not None: text += ',\n "muzzles": [\n' + ',\n'.join('  ' + json.dumps(numbers) for numbers in muzzles) + '\n ]'
    text += ',\n "animations": {\n' + ',\n'.join('  %s: %s' % (json.dumps(kind), json.dumps(steps)) for kind, steps in programs.items()) + '\n }\n}\n'
    open(path, 'w', newline='\n').write(text)

def load(folder, meta, column, row, name):
    a = cache.layer(folder, meta, column, row, name)
    a[:EDGE] = 0; a[-EDGE:] = 0; a[:, :EDGE] = 0; a[:, -EDGE:] = 0
    return a

def two_thirds(a):
    # three pixels become two along both axes, each the area average of what it covers
    def along(b, axis):
        b = np.moveaxis(b, axis, 0); t = b.reshape(b.shape[0] // 3, 3, *b.shape[1:])
        out = np.stack(((t[:, 0] + 0.5 * t[:, 1]) / 1.5, (0.5 * t[:, 1] + t[:, 2]) / 1.5), axis=1).reshape(-1, *b.shape[1:])
        return np.moveaxis(out, 0, axis)
    return along(along(a, 0), 1)

def straight(premultiplied):
    alpha = premultiplied[..., 3:4]; out = premultiplied.copy()
    np.divide(premultiplied[..., :3], alpha / 255.0, out=out[..., :3], where=alpha > 0); return out

def read_frame(folder, meta, column, row, layers='both'):
    # one frame as (left, top, colour premultiplied, mask, shadow), cut to its own content; layers 'picture' or 'shadow' keeps only that part
    c, m, s = (load(folder, meta, column, row, k) for k in 'cms')
    color = c.copy(); color[..., :3] *= c[..., 3:4] / 255.0
    mask = m[..., 0] * m[..., 3] / 255.0
    shadow = np.clip((s[..., 3] - SHADOW_FLOOR) * 255.0 / (255.0 - SHADOW_FLOOR), 0, 255) * SHADOW_STRENGTH
    if layers == 'picture': shadow[:] = 0
    if layers == 'shadow': color[:] = 0; mask[:] = 0
    ys, xs = np.nonzero((c[..., 3] > 6) | (shadow > 10))
    if not len(xs): return None
    x0, x1, y0, y1 = int(xs.min()), int(xs.max()) + 1, int(ys.min()), int(ys.max()) + 1
    return x0, y0, color[y0:y1, x0:x1].copy(), mask[y0:y1, x0:x1].copy(), shadow[y0:y1, x0:x1].copy()

def compose(layers):
    # the two layers the game draws, from colour (premultiplied), mask and shadow: the colour layer with the team colour paint in black and the
    # shadow under the picture as black (straight alpha), and the team layer's alpha, the mask weighted by the picture's coverage
    c, m, s = layers; alpha = c[..., 3] / 255.0; mask = m[..., 0] / 255.0; shadow = s[..., 0] / 255.0
    covered = alpha + shadow * (1 - alpha); colour = np.zeros(c.shape, np.float32)
    np.divide(c[..., :3] * (1 - mask)[..., None], covered[..., None], out=colour[..., :3], where=covered[..., None] > 0)
    colour[..., 3] = covered * 255.0
    return colour.round().clip(0, 255).astype(np.uint8), (mask * alpha * 255.0).round().clip(0, 255).astype(np.uint8)

def find_muzzles(asset, clip, rows, meta, lift, shrink):
    # per frame of a sheet the numbers of its muzzles: x and y in sheet pixels from the anchor, the direction in degrees clockwise from up, and
    # whether it is hidden
    columns = json.load(open(os.path.join(SOURCE, asset, 'muzzles.json')))['columns']; result = []
    if len(columns) != meta['columns']: sys.exit('%s: the muzzles are not those of its frames, measure them again (render_sprites.py --measure)' % asset)
    for row in range(rows):
        turn = np.pi - 2 * np.pi * row / rows if rows > 1 else 0.0; cos, sin = np.cos(turn), np.sin(turn)
        def seen(x, y, z): return x * cos - y * sin, -((x * sin + y * cos) * meta['depthScale'] + z * meta['heightScale'])
        for column in range(clip['first'], clip['first'] + clip['count']):
            numbers = []
            for found in columns[column]:
                if found is None: continue
                x, y = seen(*found[:3]); along, down = seen(*found[3:6])
                numbers += [int(round(shrink(x * meta['ppm']))), int(round(shrink(y * meta['ppm'] + lift))), int(round(np.degrees(np.arctan2(along, -down)))) % 360, found[6][row]]
            result.append(numbers)
    return result

def save_png(name, colour, team):
    Image.fromarray(colour, 'RGBA').save(os.path.join(PNG, name + '.png'), optimize=True)
    Image.fromarray(np.repeat(team[..., None], 3, axis=2), 'RGB').save(os.path.join(PNG, name + '_team.png'), optimize=True)

for folder in sorted(glob.glob(os.path.join(SOURCE, '*'))):
    asset = os.path.basename(folder)
    if not os.path.exists(os.path.join(folder, 'meta.json')) or (WANTED and asset not in WANTED): continue
    meta = json.load(open(os.path.join(folder, 'meta.json'))); model = PARTS[asset]['model'] if asset in PARTS else asset
    if meta['ppm'] != render_ppm(model): print(asset, 'rendered at %d pixels per metre, not %d: render it again' % (meta['ppm'], render_ppm(model))); continue
    # unit: the rendered pixels of one pixel of the game's world (people at four thirds); step: the rendered pixels of one block of the sheet
    rows = list(range(meta['facings'])); larger = model in PEOPLE; unit = meta['ppm'] * (3 if larger else 4) // (4 * WORLD_PPM)
    step = unit * BLOCK // TEXELS_PER_UNIT; shrink = (lambda v: v * 2 // 3) if larger else (lambda v: v)
    ax, ay = meta['anchor']['x'], meta['anchor']['y']; width, height = meta['width'], meta['height']
    missing = 0; cut = False; built = []; turret = is_turret(asset)
    # a turret's clips without shadow, then its shadow as a clip of one frame from the first frame of its first clip
    shadow_clip = {'name': 'Shadow', 'first': meta['clips'][0]['first'], 'count': 1, 'seconds': 0, 'loop': False}
    for clip in meta['clips'] + ([shadow_clip] if turret else []):
        frames = {}; x0 = y0 = 10 ** 9; x1 = y1 = -1; layers = 'both' if not turret and asset not in FLYERS else 'shadow' if clip is shadow_clip else 'picture'
        for index in range(clip['count']):
            for row in rows:
                if not cache.has(folder, meta, clip['first'] + index, row): missing += 1; continue
                frame = read_frame(folder, meta, clip['first'] + index, row, layers)
                if frame is None: continue
                frames[(index, row)] = frame
                x0 = min(x0, frame[0]); y0 = min(y0, frame[1]); x1 = max(x1, frame[0] + frame[2].shape[1]); y1 = max(y1, frame[1] + frame[2].shape[0])
        if not frames: continue
        near = EDGE + 1
        cut = cut or x0 <= near or y0 <= near or x1 >= width - near or y1 >= height - near  # content reaches the edge of the rendered picture
        # crop box with an empty border, offsets from the anchor and a size in whole blocks of the sheet
        margin = GUTTER * step // BLOCK; x0 -= margin; y0 -= margin; x1 += margin; y1 += margin
        x0 -= -(ax - x0) % step; y0 -= -(ay - y0) % step; x1 += -(x1 - x0) % step; y1 += -(y1 - y0) % step
        fw, fh = x1 - x0, y1 - y0
        sheet = [np.zeros((len(rows) * fh, clip['count'] * fw, n), np.float32) for n in (4, 1, 1)]
        for (index, row), (left, top, color, mask, shadow) in frames.items():
            ys, xs = row * fh + top - y0, index * fw + left - x0; h, w = mask.shape
            sheet[0][ys:ys + h, xs:xs + w] = color; sheet[1][ys:ys + h, xs:xs + w, 0] = mask; sheet[2][ys:ys + h, xs:xs + w, 0] = shadow
        built.append((clip, sheet, fw, fh, ax - x0, ay - y0))
    if not built: print(asset, 'no frames'); continue
    out = os.path.join(TARGET, asset); os.makedirs(out, exist_ok=True)
    listing = []; previews = []; largest = (0, 0); stored = 0; kinds = {kind_of(clip['name']) for clip, _, _, _, _, _ in built}
    if asset in PARTS: lift = model_lift(PARTS[asset]['model'], unit)
    else: lift = body_lift(built, len(rows), unit) if len(rows) > 1 and not asset.endswith(GROUNDED) else 0
    for clip, sheet, fw, fh, cx, cy in built:
        name = asset + '-' + file_name(clip['name']); cy -= lift
        base = [two_thirds(a) for a in sheet] if larger else sheet
        bw, bh, count = shrink(fw), shrink(fh), clip['count'] * len(rows); across = wrap(count, clip['count'], len(rows), bw, bh)
        colour, team = compose(base) if not DEFINITIONS else (None, None)
        size = (0, 0, 0) if DEFINITIONS else write_blocks(os.path.join(out, name + '.blocks'), to_atlas(colour, count, clip['count'], bw, bh, across), to_atlas(team, count, clip['count'], bw, bh, across), count, bw, bh, across)
        largest = max(largest, size[:2]); stored += size[2]
        if PNG: save_png(name, colour, team)
        definition = {'blocks': name + '.blocks', 'frameWidth': bw, 'frameHeight': bh, 'columns': clip['count'], 'rows': len(rows),
                      'anchor': {'x': shrink(cx), 'y': shrink(cy)}, 'pixelsPerMetre': round(BASE_PPM * 4 / 3, 2) if larger else BASE_PPM,
                      'texelsPerUnit': TEXELS_PER_UNIT, 'clip': clip['name'], 'seconds': clip['seconds'], 'loop': clip['loop']}
        muzzles = None if clip is shadow_clip or asset not in MUZZLES else find_muzzles(asset, clip, len(rows), meta, lift, (lambda v: v * 2 / 3) if larger else (lambda v: v))
        if muzzles is not None and is_attack(asset, clip): definition['muzzleDelays'] = [(barrel['fires'] - shot_start(asset)) * shot_wait(clip) for barrel in MUZZLES[asset]['barrels']]
        write_definition(os.path.join(out, name + '.json'), definition, muzzles, animations(asset, clip, kind_of(clip['name']) == 'walk' and 'idle' not in kinds))
        if clip is shadow_clip: continue
        listing.append({'name': clip['name'], 'sheet': name, 'frames': clip['count'], 'seconds': clip['seconds'], 'loop': clip['loop'], 'frameWidth': bw, 'frameHeight': bh})
        previews.append((base, bw, bh, shrink(cx), shrink(cy)))
    json.dump({'asset': asset, 'pixelsPerMetre': BASE_PPM, 'facings': len(rows), 'clips': listing}, open(os.path.join(out, asset + '.json'), 'w', newline='\n'), indent=1)
    if DEFINITIONS: print(asset, 'definitions written', flush=True); continue
    if PORTRAITS and asset not in PARTS:   # the first idle frame at the rendered size, heading down and to the right: the source of the production icon
        names = [clip['name'] for clip, _, _, _, _, _ in built]; at = names.index('Idle') if 'Idle' in names else names.index('Still') if 'Still' in names else 0
        _, sheet, fw, fh, _, _ = built[at]; row = 6 if len(rows) == 16 else 0; colour = straight(sheet[0][row * fh:(row + 1) * fh, :fw]); mask = sheet[1][row * fh:(row + 1) * fh, :fw]
        Image.fromarray(colour.round().clip(0, 255).astype(np.uint8), 'RGBA').save(os.path.join(PORTRAITS, asset + '.png'), optimize=True)
        Image.fromarray(np.repeat(mask, 3, axis=2).round().clip(0, 255).astype(np.uint8), 'RGB').save(os.path.join(PORTRAITS, asset + '_team.png'), optimize=True)
    # preview: every clip's first frame for up to four facings, on one cell size, team colour and shadow applied, on ground colour
    left = max(p[3] for p in previews); top = max(p[4] for p in previews)
    cw = left + max(p[1] - p[3] for p in previews); ch = top + max(p[2] - p[4] for p in previews)
    pick = list(range(0, len(rows), max(1, len(rows) // 4)))[:4]
    preview = np.tile(GROUND, (len(pick) * ch, len(previews) * cw, 1)).astype(np.float32)
    for j, ((c, m, s), bw, bh, cx, cy) in enumerate(previews):
        for i, r in enumerate(pick):
            cc = c[r * bh:(r + 1) * bh, :bw]; mm = m[r * bh:(r + 1) * bh, :bw] / 255.0; ss = s[r * bh:(r + 1) * bh, :bw] / 255.0; alpha = cc[..., 3:4] / 255.0
            ys, xs = i * ch + top - cy, j * cw + left - cx
            preview[ys:ys + bh, xs:xs + bw] = cc[..., :3] * (1 - mm) + TEAM * mm * alpha + GROUND * (1 - ss) * (1 - alpha)
    Image.fromarray(preview.round().clip(0, 255).astype(np.uint8)).save(os.path.join(PREVIEWS, asset + '.png') if PREVIEWS else os.path.join(out, asset + '_preview.png'))
    print('%-26s %d clips x %d rows, largest texture %dx%d, %.1f MB of blocks%s%s' % (asset, len(built), len(rows), largest[0], largest[1], stored / 2 ** 20,
          ', MISSING %d frames' % missing if missing else '', ', CUT AT THE PICTURE EDGE' if cut else ''), flush=True)
