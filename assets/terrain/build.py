# Builds a ground tileset of the pack, tiles/<tileset>.png and .json (smogland without --tileset; the tilesets are in fields.TILESETS): computes the 3D fields of every ground type (fields.py), renders them
# with Blender (render_terrain.py), cuts the middle tile of every block and lays the tiles out in one atlas, then writes the pack index.
#
# Atlas: tiles of 64x64 pixels (a map cell at the density of the sprites), 15 columns, one row per type and variant: the tile of type t,
# variant v and corner case c (1 top left + 2 top right + 4 bottom left + 8 bottom right, the corners where the type is) is
# first(t) + v * 15 + c - 1. The JSON's "tiles" lists the whole tiles (case 15) of each map code, its "terrain" the types in drawing order,
# lowest first, with their first tile, their variants and an optional surface effect. Transparent pixels carry the colour of the nearest
# visible ones, so that linear sampling shows no dark fringe.
# Also writes a sheet per type to <cache>/sheets for looking (the cases along, the variants down, a grey ground behind).
# Usage: python assets/terrain/build.py [--tileset <name>] [--blender <executable>] [--cache <dir>] [--render-only] [--assemble-only] [code ...]
import os, sys, json, subprocess
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__)); ASSETS = os.path.dirname(HERE); ROOT = os.path.dirname(ASSETS)
PACK = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'pack')
sys.path.insert(0, HERE)
import compose, fields

TILE = 64
SURFACE = {'code': '~', 'streak': 'tiles/sludge-glint', 'bubble': 'tiles/sludge-bubble'}; SURFACES = {'smogland': SURFACE, 'mire': SURFACE}
BELOW_NORMAL = 0x4000

args = sys.argv[1:]
def option(name, default):
    if name in args:
        at = args.index(name); value = args[at + 1]; del args[at:at + 2]; return value
    return default
TILESET = option('--tileset', 'smogland')
if TILESET not in fields.TILESETS: sys.exit('no tileset %s; the tilesets are %s' % (TILESET, ', '.join(fields.TILESETS)))
BLENDER = option('--blender', os.environ.get('BLENDER', 'blender')); CACHE = os.path.abspath(option('--cache', os.path.join(ROOT, '.cache', 'terrain', TILESET)))
RENDER_ONLY = '--render-only' in args; ASSEMBLE_ONLY = '--assemble-only' in args
args = [a for a in args if not a.startswith('--')]
chosen = [i for i, t in enumerate(fields.TYPES) if not args or t[0] in args]
os.makedirs(CACHE, exist_ok=True)

if not ASSEMBLE_ONLY:
    paths = []
    for index in chosen:
        built = fields.build(index, TILESET); path = os.path.join(CACHE, built['name'] + '.npz'); paths.append(path)
        data = {'resolution': np.int32(fields.RES), 'height': built['height'], 'color': built['color'].astype(np.float16),
                'rough': built['rough'].astype(np.float16), 'metal': built['metal'].astype(np.float16)}
        if built['liquid'] is not None:
            data.update(liquid=built['liquid'].astype(np.float16), ripple=built['ripple'], liquidDepth=np.float32(built['liquidDepth']))
        np.savez(path, **data)
        print('fields', built['name'], flush=True)
    log = open(os.path.join(CACHE, 'render.log'), 'w')
    process = subprocess.Popen([BLENDER, '--background', '--factory-startup', '--disable-autoexec', '--python', os.path.join(HERE, 'render_terrain.py'), '--',
                                '--out', os.path.join(CACHE, 'renders')] + paths, stdout=log, stderr=subprocess.STDOUT,
                               creationflags=BELOW_NORMAL if os.name == 'nt' else 0)
    print('blender pid', process.pid, flush=True)
    if process.wait() != 0 or 'RENDER FAILED' in open(os.path.join(CACHE, 'render.log'), errors='replace').read():
        sys.exit('render failed, see ' + os.path.join(CACHE, 'render.log'))
    if RENDER_ONLY: sys.exit(0)


def bleed(tile):
    """Gives the transparent pixels of a tile the colour of the nearest visible ones."""
    color = tile[..., :3].astype(np.float32); alpha = tile[..., 3].astype(np.float32) / 255.0
    known = alpha > 0.02; weight = known.astype(np.float32); total = color * weight[..., None]
    for _ in range(TILE):
        if known.all(): break
        grown_total = np.zeros_like(total); grown_weight = np.zeros_like(weight)
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            grown_total += np.roll(np.roll(total, dy, 0), dx, 1); grown_weight += np.roll(np.roll(weight, dy, 0), dx, 1)
        fresh = ~known & (grown_weight > 0)
        total[fresh] = grown_total[fresh]; weight[fresh] = grown_weight[fresh]; known |= fresh
    fill = np.where(weight[..., None] > 0, total / np.maximum(weight[..., None], 1e-6), color)
    out = tile.copy(); hidden = alpha <= 0.02
    out[..., :3][hidden] = np.clip(np.round(fill[hidden]), 0, 255).astype(np.uint8)
    return out


columns = len(fields.MASKS); rows = len(fields.TYPES) * fields.VARIANTS
atlas = np.zeros((rows * TILE, columns * TILE, 4), np.uint8)
os.makedirs(os.path.join(CACHE, 'sheets'), exist_ok=True)
for index, (code, name, _, _) in enumerate(fields.TYPES):
    name = name if fields.TILESETS[TILESET] is None else fields.TILESETS[TILESET][code][0]
    render = np.array(Image.open(os.path.join(CACHE, 'renders', name + '.png')).convert('RGBA'))
    for v in range(fields.VARIANTS):
        for c, mask in enumerate(fields.MASKS):
            top = (2 * v) * TILE + TILE // 2; left = (2 * c) * TILE + TILE // 2
            tile = render[top:top + TILE, left:left + TILE]
            row = index * fields.VARIANTS + v
            atlas[row * TILE:(row + 1) * TILE, c * TILE:(c + 1) * TILE] = bleed(tile)
    # the sheet for looking: the cases along, the variants down, over a grey ground
    part = atlas[index * fields.VARIANTS * TILE:(index + 1) * fields.VARIANTS * TILE].astype(np.float32)
    grey = np.full(part.shape[:2] + (3,), 128.0); share = part[..., 3:] / 255.0
    Image.fromarray(np.round(part[..., :3] * share + grey * (1 - share)).astype(np.uint8)).save(os.path.join(CACHE, 'sheets', name + '.png'))
tiles, legend = compose.compose(atlas, [code for code, _, _, _ in fields.TYPES], fields.VARIANTS, TILE)
Image.fromarray(tiles, 'RGB').save(os.path.join(PACK, 'tiles', TILESET + '.png'), compress_level=9)
definition = {'image': TILESET + '.png', 'tileWidth': TILE, 'tileHeight': TILE, 'shape': 'square', 'tiles': legend} | ({'surface': SURFACES[TILESET]} if TILESET in SURFACES else {})
json.dump(definition, open(os.path.join(PACK, 'tiles', TILESET + '.json'), 'w', newline='\n'))
print('tiles/%s: %d types x %d variants, tiles of %dx%d, %dx%d pixels' % (TILESET, len(fields.TYPES), fields.VARIANTS, TILE, TILE, tiles.shape[1], tiles.shape[0]))
subprocess.check_call([sys.executable, os.path.join(ASSETS, 'pack_index.py')])
