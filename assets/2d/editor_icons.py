# Draws the icons of the map editor into pack/ui/editor: <name>.png of 20 pixels and its detail <name>-2x.png of 40.
# White, the alpha channel is the coverage; the editor tints them. Shapes are given on a grid of 20 units with strokes of 2 units and round ends;
# a straight stroke whose centre is a whole number covers whole pixels at 20.
# With a path as argument it also writes a contact sheet there: every icon at real size and enlarged, on the panel colour.
# Usage: python assets/2d/editor_icons.py [sheet.png], then python assets/pack_index.py
import math, os, sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'ui', 'editor'))
GRID = 20; UNIT = 32; STROKE = 2; GAP = 5  # GAP: width of the cut that frees a slash from what it crosses
PANEL = (24, 27, 31)

class Pen:
    def __init__(self): self.image = Image.new('L', (GRID * UNIT, GRID * UNIT), 0); self.draw = ImageDraw.Draw(self.image)

    def polygon(self, points, color=255): self.draw.polygon([(x * UNIT - .5, y * UNIT - .5) for x, y in points], fill=color)

    def box(self, x0, y0, x1, y1, color=255): self.draw.rectangle((x0 * UNIT, y0 * UNIT, x1 * UNIT - 1, y1 * UNIT - 1), fill=color)

    def dot(self, x, y, radius=STROKE / 2, color=255): self.draw.ellipse(((x - radius) * UNIT, (y - radius) * UNIT, (x + radius) * UNIT - 1, (y + radius) * UNIT - 1), fill=color)

    # A line through the points with round ends and joints.
    def line(self, *points, closed=False, width=STROKE, color=255):
        points = list(points) + ([points[0]] if closed else []); half = width / 2
        for x, y in points: self.dot(x, y, half, color)
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            length = math.hypot(x1 - x0, y1 - y0)
            if length == 0: continue
            nx, ny = -(y1 - y0) / length * half, (x1 - x0) / length * half
            self.polygon([(x0 + nx, y0 + ny), (x1 + nx, y1 + ny), (x1 - nx, y1 - ny), (x0 - nx, y0 - ny)], color)

    # A filled shape whose corners are rounded by the radius; the points are the centres of the corners.
    def solid(self, *points, radius=.5, color=255): self.polygon(points, color); self.line(*points, closed=True, width=radius * 2, color=color)

    def ring(self, x, y, radius): self.arc(x, y, radius, 0, 360)

    # Angles in degrees, clockwise from the right.
    def arc(self, x, y, radius, start, end, color=255): self.line(*arc(x, y, radius, start, end), color=color)

def arc(x, y, radius, start, end):
    steps = max(8, int(abs(end - start) / 3)); angles = [math.radians(start + (end - start) * i / steps) for i in range(steps + 1)]
    return [(x + radius * math.cos(angle), y + radius * math.sin(angle)) for angle in angles]

def turned(points, quarters):
    for _ in range(quarters): points = [(GRID - y, x) for x, y in points]
    return points

def mirrored(points): return [(GRID - x, y) for x, y in points]

def slash(pen): pen.line((3, 3), (17, 17), width=GAP + 1, color=0); pen.line((3, 3), (17, 17))

def new(pen): pen.line((4, 3), (11, 3), (16, 8), (16, 17), (4, 17), closed=True); pen.line((11, 3), (11, 8), (16, 8))

def open_(pen): pen.line((3, 16), (3, 4), (8, 4), (10, 6), (15, 6), (15, 10)); pen.line((3, 16), (6, 10), (18, 10), (15, 16), closed=True)

def save(pen):
    pen.line((3, 3), (13, 3), (17, 7), (17, 17), (3, 17), closed=True)
    pen.line((7, 3), (7, 7), (12, 7)); pen.line((6, 17), (6, 12), (14, 12), (14, 17))

UNDO = [[(7, 3), (3, 7), (7, 11)], [(3, 7), (12, 7)] + arc(12, 12, 5, -90, 90) + [(8, 17)]]

def undo(pen):
    for path in UNDO: pen.line(*path)

def redo(pen):
    for path in UNDO: pen.line(*mirrored(path))

def select(pen): pen.solid((5, 3), (5, 15.5), (8.2, 12.6), (10.4, 17.4), (12, 16.7), (9.8, 11.9), (14.2, 11.6), radius=1)

def ground(pen): pen.line((2, 16), (7.5, 5), (11, 12), (13.5, 8), (18, 16), closed=True)

def smog(pen):
    parts = ((5.5, 7.5, 3.5), (10, 6, 4), (14.5, 7.5, 3.5))
    for inset, color in ((0, 255), (STROKE, 0)):
        for x, y, radius in parts: pen.dot(x, y, radius - inset, color)
        pen.box(5.5, 7 if inset else 6, 14.5, 11 - inset, color)
    pen.line((3, 14), (13, 14)); pen.line((7, 17), (17, 17))

def units(pen):
    pen.line(*arc(5, 13, 3, 90, 270), *arc(15, 13, 3, -90, 90), closed=True)
    for x in (6, 10, 14): pen.dot(x, 13)
    pen.solid((6, 8), (7, 4), (11, 4), (12, 8), radius=1); pen.line((11, 5), (18, 5))

def objects(pen):
    pen.line((10, 2.8), (16, 6), (16, 14), (10, 17.2), (4, 14), (4, 6), closed=True)
    pen.line((4, 6), (10, 9.2), (16, 6)); pen.line((10, 9.2), (10, 17.2))

def decals(pen):
    pen.dot(10, 5, 3); pen.solid((9, 5), (11, 5), (11.5, 11), (8.5, 11), radius=.5)
    pen.solid((4, 11), (16, 11), (16, 13), (4, 13), radius=1); pen.line((4, 17), (16, 17))

def starts(pen): pen.line((5, 3), (5, 17)); pen.solid((5, 4), (15, 4), (12.5, 7.5), (15, 11), (5, 11), radius=1)

def locations(pen):
    pen.line(*arc(10, 8, 5, 155, 385), (10, 17), closed=True); pen.dot(10, 8, 2)

def brush_square(pen): pen.solid((4.5, 4.5), (15.5, 4.5), (15.5, 15.5), (4.5, 15.5), radius=.5)

def brush_round(pen): pen.dot(10, 10, 7)

def line(pen): pen.line((4.5, 15.5), (15.5, 4.5)); pen.dot(4.5, 15.5, 2.5); pen.dot(15.5, 4.5, 2.5)

def rectangle(pen): pen.line((4, 5), (16, 5), (16, 15), (4, 15), closed=True); pen.box(2, 13, 6, 17); pen.box(14, 3, 18, 7)

def fill(pen):
    pen.line((8, 5), (14, 11), (8, 17), (2, 11), closed=True); pen.polygon([(2, 11), (14, 11), (8, 17)]); pen.line((5, 2), (8, 5))
    pen.dot(17, 15.5, 2); pen.polygon([(15.1, 15), (17, 11), (18.9, 15)])

def pick(pen):
    pen.line((13.5, 6.5), (15.5, 4.5), width=5); pen.line((9, 5), (15, 11))
    pen.line((10, 7), (4, 13), (4, 16), (7, 16), (13, 10))

BLADE = [(7, 4), (7, 16), (3, 16)]

def left_right(pen): pen.line((10, 3), (10, 17)); pen.solid(*BLADE, radius=1); pen.solid(*mirrored(BLADE), radius=1)

def top_bottom(pen): pen.line((3, 10), (17, 10)); pen.solid(*turned(BLADE, 1), radius=1); pen.solid(*turned(mirrored(BLADE), 1), radius=1)

def symmetry_off(pen):
    pen.line((10, 3), (10, 17)); pen.solid(*BLADE, radius=1); pen.line((13, 8), (17, 12)); pen.line((17, 8), (13, 12))

def half_turn(pen):
    for quarters in (0, 2): pen.solid(*turned([(3, 3), (16, 3), (3, 8)], quarters), radius=1)
    pen.dot(10, 10, 2)

def quarter_turn(pen):
    for quarters in range(4): pen.solid(*turned([(3, 3), (8, 3), (8, 8)], quarters), radius=1)

def grid(pen):
    for at in (7, 13): pen.line((at, 3), (at, 17)); pen.line((3, at), (17, at))

def layers(pen):
    pen.line((10, 2.5), (17, 6), (10, 9.5), (3, 6), closed=True)
    for y in (10, 14): pen.line((3, y), (10, y + 3.5), (17, y))

def checks(pen):
    for y in (5, 14): pen.line((3, y), (5, y + 2), (8, y - 2)); pen.line((12, y), (17, y))

def play(pen): pen.solid((6, 4), (16, 10), (6, 16), radius=1)

def triggers(pen): pen.solid((12, 2.5), (4.5, 11.2), (9, 11.2), (8, 17.5), (15.5, 8.8), (11, 8.8), radius=.5)

def players(pen):
    pen.ring(7, 6, 3); pen.line((2, 17), *arc(7, 17, 5, 180, 360)[1:-1], (12, 17), closed=True)
    pen.arc(13, 6, 3, -80, 80); pen.line(*arc(13, 17, 5, -70, 0), (16, 17))

def search(pen): pen.ring(8, 8, 5); pen.line((12, 12), (17, 17))

def add(pen): pen.line((10, 4), (10, 16)); pen.line((4, 10), (16, 10))

def remove(pen):
    pen.line((3, 5), (17, 5)); pen.line((8, 5), (8, 3), (12, 3), (12, 5)); pen.line((5, 5), (5, 17), (15, 17), (15, 5)); pen.line((10, 9), (10, 13))

def duplicate(pen): pen.line((7, 7), (17, 7), (17, 17), (7, 17), closed=True); pen.line((3, 13), (3, 3), (13, 3))

ARROW = [[(10, 4), (10, 16)], [(5, 9), (10, 4), (15, 9)]]

def up(pen):
    for path in ARROW: pen.line(*path)

def down(pen):
    for path in ARROW: pen.line(*turned(path, 2))

def close(pen): pen.line((5, 5), (15, 15)); pen.line((15, 5), (5, 15))

def fit(pen):
    for quarters in range(4): pen.line(*turned([(3, 7), (3, 3), (7, 3)], quarters))
    pen.box(7, 7, 13, 13)

def visible(pen):
    pen.line(*arc(10, 16, 10, 217, 323), *arc(10, 4, 10, 37, 143), closed=True); pen.dot(10, 10, 2)

def hidden(pen): visible(pen); slash(pen)

def warning(pen): pen.line((10, 3), (18, 17), (2, 17), closed=True); pen.line((10, 8), (10, 11)); pen.dot(10, 14)

ICONS = {'new': new, 'open': open_, 'save': save, 'undo': undo, 'redo': redo, 'select': select, 'ground': ground, 'smog': smog, 'units': units, 'objects': objects,
         'decals': decals, 'starts': starts, 'locations': locations, 'brush-square': brush_square, 'brush-round': brush_round, 'line': line, 'rectangle': rectangle,
         'fill': fill, 'pick': pick, 'symmetry-off': symmetry_off, 'symmetry-left-right': left_right, 'symmetry-top-bottom': top_bottom,
         'symmetry-half-turn': half_turn, 'symmetry-quarter-turn': quarter_turn, 'grid': grid, 'layers': layers, 'checks': checks, 'play': play,
         'triggers': triggers, 'players': players, 'search': search, 'add': add, 'remove': remove, 'duplicate': duplicate, 'up': up, 'down': down,
         'close': close, 'fit': fit, 'visible': visible, 'hidden': hidden, 'warning': warning}

def render(name, scale):
    pen = Pen(); ICONS[name](pen); coverage = pen.image.reduce(UNIT // scale)
    white = Image.new('L', coverage.size, 255)
    return Image.merge('RGBA', (white, white, white, coverage))

def write_sheet(path):
    columns = 7; cell = (250, 150); rows = -(-len(ICONS) // columns); sheet = Image.new('RGB', (columns * cell[0], rows * cell[1]), PANEL); draw = ImageDraw.Draw(sheet)
    for index, name in enumerate(ICONS):
        x, y = index % columns * cell[0] + 8, index // columns * cell[1] + 8; small, large = render(name, 1), render(name, 2)
        enlarged = small.resize((GRID * 6, GRID * 6), Image.Resampling.NEAREST)
        sheet.paste(enlarged, (x, y), enlarged); sheet.paste(small, (x + 136, y + 10), small); sheet.paste(large, (x + 176, y), large)
        double = large.resize((60, 60), Image.Resampling.LANCZOS); sheet.paste(double, (x + 150, y + 56), double)
        draw.text((x, y + 124), name, fill=(150, 156, 164))
    sheet.save(path)

os.makedirs(OUT, exist_ok=True)
for name in ICONS:
    render(name, 1).save(os.path.join(OUT, name + '.png')); render(name, 2).save(os.path.join(OUT, name + '-2x.png'))
if len(sys.argv) > 1: write_sheet(sys.argv[1])
print('editor icons: %d in 2 sizes' % len(ICONS))
