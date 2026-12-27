# Draws a map file to a picture and checks it: python assets/maps/preview.py [--tiles] [map.json] [out.png]
# Default: the map Ash Basin. Without a picture name the picture goes to build/maps/<map>.png. Ground
# kinds in their colours, or with --tiles the ground tiles of the map as the game shows them (16 pixels a cell), the smog basins as a tan tint by their level (not with --tiles), husks (rich ones brighter), vents and stacks with the reach of their
# smog at the start, the starts in the colours of their slots. Prints whether the map and its basins are the same for every player (half a turn for two starts, both mirrors for four, both mirrors and both diagonals for eight), the distances from each
# start to the map objects, and the checks of maplib on the walk grid: the ground of an infantry unit is one piece, and a packed Crawler and
# a lane of the designed width join every start and stack, and a town hall has a site at every start and husk field. For Ash Basin it also prints whether the starts are joined through the middle
# and through each pass alone.
import os, sys, json
from collections import deque
import numpy as np
from PIL import Image, ImageDraw
import maplib

TILES = '--tiles' in sys.argv; sys.argv = [name for name in sys.argv if name != '--tiles']
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.normpath(os.path.join(HERE, '..', '..'))
SOURCE = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'maps', 'ash-basin.json')
DEFAULT = os.path.join(ROOT, 'build', 'maps', os.path.splitext(os.path.basename(SOURCE))[0] + '.png')
OUT = sys.argv[2] if len(sys.argv) > 2 else DEFAULT
LANE = 8
COLOURS = {'.': (92, 86, 78), 'p': (118, 124, 128), 'r': (112, 100, 84), 'h': (66, 62, 60), 'm': (104, 84, 62), '~': (38, 52, 40)}
START_COLOURS = ((70, 130, 255), (255, 80, 60), (80, 210, 110), (240, 200, 70), (150, 90, 230), (70, 210, 230), (240, 150, 60), (210, 210, 210))
SMOG = maplib.SMOG; SIZES = maplib.SIZES

data = json.load(open(SOURCE, encoding='utf-8')); grid = data['grid']; cell = grid['cellWidth']; size = grid['columns']; SCALE = 16 if TILES else max(768 // size, 4)
rows = data['terrain']['rows']; ground = np.array([list(row) for row in rows]); world = size * cell
basins = np.array([[int(level) for level in row] for row in data['smog']['rows']]) if 'smog' in data else np.zeros(ground.shape, dtype=int)
objects = maplib.read_objects(data)
starts = [(start['x'], start['y']) for start in data['startLocations']]

picture = Image.new('RGB', (size * SCALE, size * SCALE)); draw = ImageDraw.Draw(picture, 'RGBA')
if TILES:
    folder = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'pack', 'tiles'); tileset = json.load(open(os.path.join(folder, data['tileset'] + '.json'), encoding='utf-8'))
    atlas = Image.open(os.path.join(folder, tileset['image'])); side = tileset['tileWidth']; columns = atlas.width // side
    atlas = atlas.resize((columns * SCALE, atlas.height // side * SCALE), Image.Resampling.BOX)
    for row, numbers in enumerate(data['terrain']['tiles']):
        for column, tile in enumerate(map(int, numbers.split())):
            left, top = tile % columns * SCALE, tile // columns * SCALE; picture.paste(atlas.crop((left, top, left + SCALE, top + SCALE)), (column * SCALE, row * SCALE))
for row in range(size):
    for column in range(size):
        if not TILES: draw.rectangle((column * SCALE, row * SCALE, column * SCALE + SCALE - 1, row * SCALE + SCALE - 1), fill=COLOURS[ground[row, column]])
        if basins[row, column] and not TILES:
            draw.rectangle((column * SCALE, row * SCALE, column * SCALE + SCALE - 1, row * SCALE + SCALE - 1), fill=(214, 184, 124, 20 * int(basins[row, column])))
for kind, x, y, amount in objects:
    if kind in SMOG:
        radius = SMOG[kind] * SCALE; cx, cy = x * SCALE / cell, y * SCALE / cell
        draw.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=(200, 170, 110, 46), outline=(220, 190, 120, 160))
for kind, x, y, amount in objects:
    width, height = SIZES[kind]; cx, cy = x * SCALE / cell, y * SCALE / cell
    colour = (60, 60, 64) if kind == 'smogfront:stack' else (20, 20, 20) if kind == 'smogfront:vent' else (255, 208, 64) if amount > 2000 else (64, 200, 230)
    draw.rectangle((cx - width * SCALE / 2, cy - height * SCALE / 2, cx + width * SCALE / 2 - 1, cy + height * SCALE / 2 - 1), fill=colour, outline=(255, 255, 255))
for index, (x, y) in enumerate(starts):
    cx, cy = x * SCALE / cell, y * SCALE / cell; colour = START_COLOURS[index % len(START_COLOURS)]
    draw.rectangle((cx - 2.5 * SCALE, cy - 2.5 * SCALE, cx + 2.5 * SCALE, cy + 2.5 * SCALE), outline=colour, width=2)
os.makedirs(os.path.dirname(OUT), exist_ok=True); picture.save(OUT)

players = len(starts)
print('%s: ground %s, objects %s, starts %s, basins %s' % (({2: 'half turn', 4: 'two mirrors'}.get(players, 'two mirrors and two diagonals'),) + maplib.check_symmetry(ground, objects, starts, players, basins)))

def cells(x, y, other_x, other_y): return ((x - other_x) ** 2 + (y - other_y) ** 2) ** 0.5 / cell

for index, (sx, sy) in enumerate(starts):
    near = lambda kind: sorted(round(cells(sx, sy, x, y), 1) for name, x, y, amount in objects if name == kind)
    print('start %d: husks %s, vents %s, stacks %s' % (index, near('smogfront:husk')[:8], near('smogfront:vent'), near('smogfront:stack')))

places = [(x / cell, y / cell) for x, y in starts] + [(x / cell, y / cell) for kind, x, y, amount in objects if kind == maplib.STACK]
for line in maplib.check_lanes(ground, objects, places)[0]: print(line)
halls = [('start %d' % index, (x / cell, y / cell)) for index, (x, y) in enumerate(starts)]
for line in maplib.check_halls(ground, objects, halls, maplib.find_fields(objects))[0]: print(line)

if data['name'] == 'Ash Basin':
    # lanes: a cell is free for a lane of LANE cells when no sludge, no map object and no map edge lies within half of LANE cells of it
    blocked = ground == '~'
    for kind, x, y, amount in objects:
        width, height = SIZES[kind]; left, top = int(round(x / cell - width / 2)), int(round(y / cell - height / 2))
        blocked[top:top + height, left:left + width] = True
    half = LANE // 2; padded = np.pad(blocked, half, constant_values=True); near = np.zeros((size, size), dtype=bool)
    for down in range(-half, half + 1):
        for right in range(-half, half + 1):
            if down * down + right * right < half * half: near |= padded[half + down:half + down + size, half + right:half + right + size]
    free = ~near

    def joined(open_cells, start, goal):
        seen = np.zeros_like(open_cells); queue = deque([start]); seen[start[1], start[0]] = True
        while queue:
            column, row = queue.popleft()
            if (column, row) == goal: return True
            for next_column, next_row in ((column + 1, row), (column - 1, row), (column, row + 1), (column, row - 1)):
                if 0 <= next_column < size and 0 <= next_row < size and open_cells[next_row, next_column] and not seen[next_row, next_column]:
                    seen[next_row, next_column] = True; queue.append((next_column, next_row))
        return False

    yy, xx = np.mgrid[0:size, 0:size]; side = (xx - yy) / np.sqrt(2.0)        # the distance from the line between the starts, positive to the north-east
    start_cell = (starts[0][0] // cell + 4, starts[0][1] // cell + 4); goal_cell = (starts[1][0] // cell - 4, starts[1][1] // cell - 4)
    near_start = ((xx - starts[0][0] / cell) ** 2 + (yy - starts[0][1] / cell) ** 2 < 34 ** 2) | ((xx - starts[1][0] / cell) ** 2 + (yy - starts[1][1] / cell) ** 2 < 34 ** 2)
    for name, band in (('middle', abs(side) < 20), ('north-east pass', side > 20), ('south-west pass', side < -20)):
        print('lane of %d cells through the %s alone: %s' % (LANE, name, joined(free & (band | near_start), start_cell, goal_cell)))
print(OUT)
