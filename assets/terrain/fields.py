# The ground types of a tileset as 3D surfaces: for each type, corner case and variant the height, colour, roughness and opacity
# of the ground around one tile, which render_terrain.py turns into a mesh and renders with the camera and the light of the sprites.
#
# A tile lies between the centres of four map cells (dual grid). Its corner case says which of the four cells have the type:
# 1 top left, 2 top right, 4 bottom left, 8 bottom right. Where the type is, the tile is opaque; a flat type also lays a grainy fringe
# over the ground next to it. The edge of the type meets the tile's borders at their middles, square to them, and curves inside the tile
# (region): a lone corner is a rounded bulge, so a staircase of cells shows as a wavy edge. Neighbouring tiles meet at their borders on the
# same ground.
#
# A field covers a block of two by two tiles: the tile in its middle and half a tile around it, laid out as if the four corner cells went on
# outward. The render cuts the middle tile; the margin holds what the light, the shadows and the 55 degree view need around it.
# Every texture is the sum of a base that repeats with every tile and a variant part that fades out toward the tile's borders (WINDOW),
# measured where a point shows on the screen: what shows near a border is the base alone in every tile, so any variant fits any neighbour.
#
# The sunken type (the sludge) is a pit: a bank that falls DEPTH metres from the cell edge into the pit over RUN tiles, and the liquid
# LIQUID metres below the ground. Seen from the south at 55 degrees, the bank on the far side of a pit shows as a face of about 0.42 tile;
# what lies below the ground shows further south on the screen, by SHIFT tiles a metre. The face stays within the half cell inside its
# edge, so a tile shows nothing of the cells beyond its corners. The view looks north, so only the north and south banks need their run:
# the run shrinks with how far the edge turns toward east or west, where the bank is a short drop with a thin rim and a narrow shadow.
#
# Each variant rounds its corners with its own radii (RADII), so a diagonal shore does not repeat one bulge; every radius keeps the edge
# square to the tile borders at their middles, so any variant meets any neighbour.
import math
import numpy as np

RES = 128                       # field samples along a tile; the render has 64 pixels a tile
SIZE = 2 * RES                  # samples along a block
CELL_METRES = 2.0               # a tile is a map cell of 2 m
VARIANTS = 3
MASKS = list(range(1, 16))
WINDOW = 0.2                    # the share of a tile along each border where only the base shows
SHIFT = 1.0 / math.tan(math.radians(55.0)) / CELL_METRES   # tiles of screen shift south per metre below the ground

DEPTH = 0.7                     # metres from the ground to the foot of the bank
RUN = 0.36                      # tiles from the edge of the pit to the foot of the bank where the edge faces the view (north or south)
SIDE_RUN = 0.03                 # the same where the edge is seen side-on (east or west): a short drop, not a lit slope
SLOPE = 1.6                     # how the bank steepens toward its top: fall = 1 - (1 - share) ** SLOPE
LIQUID = 0.55                   # metres from the ground to the liquid
LIP = 0.035                     # tiles the edge of the pit may wander out over the cell edge
BAY = 0.3                       # radius in tiles of a bay of the pit, which reaches over the corner of the cell beside it
WATERLINE = 1.0 - (1.0 - LIQUID / DEPTH) ** (1.0 / SLOPE)   # share of the run where the bank meets the liquid

AXIS = -0.5 + (np.arange(SIZE, dtype=np.float32) + 0.5) / RES
X, Y = np.meshgrid(AXIS, AXIS)  # block coordinates in tiles: x east, y south; the middle tile is [0, 1] x [0, 1]


def linear(srgb):
    """An sRGB colour of 0..255 as linear values."""
    value = np.asarray(srgb, np.float32) / 255.0
    return np.where(value <= 0.04045, value / 12.92, ((value + 0.055) / 1.055) ** 2.4).astype(np.float32)


def smoothstep(low, high, value):
    share = np.clip((value - low) / (high - low), 0.0, 1.0)
    return share * share * (3.0 - 2.0 * share)


def noise(rng, wavelength):
    """Smooth noise of mean 0 and deviation 1 that repeats with every tile: white noise filtered around a wavelength in tiles."""
    white = rng.standard_normal((RES, RES))
    frequencies = np.fft.fftfreq(RES)[:, None] ** 2 + np.fft.fftfreq(RES)[None, :] ** 2
    filtered = np.real(np.fft.ifft2(np.fft.fft2(white) * np.exp(-frequencies * (wavelength * RES / 2.0) ** 2 * 4.0)))
    return ((filtered - filtered.mean()) / filtered.std()).astype(np.float32)


def spread(tile):
    """A field of one tile, repeated over a block."""
    index = (np.arange(SIZE) - RES // 2) % RES
    return tile[np.ix_(index, index)]


def window(shift=None):
    """1 inside the middle tile away from its borders, 0 at and beyond them; with a shift, at the screen place of each point."""
    y = Y if shift is None else Y + shift
    return smoothstep(0.0, WINDOW, X) * smoothstep(0.0, WINDOW, 1.0 - X) * smoothstep(0.0, WINDOW, y) * smoothstep(0.0, WINDOW, 1.0 - y)


def blend(base, variant, weight):
    return base * (1.0 - weight) + variant * weight


def rounded(west, north, radius):
    """The signed distance in tiles to the edge of one quadrant of cells (a corner cell going on outward) with its inner corner, at the
    middle of the tile, rounded by a radius; positive inside. With a radius of half a tile the edge is a quarter circle that meets the tile's
    borders at their middles, square to them."""
    qx = (X - 0.5 if west else 0.5 - X) + radius     # positive outside the quadrant
    qy = (Y - 0.5 if north else 0.5 - Y) + radius
    outside = np.sqrt(np.maximum(qx, 0.0) ** 2 + np.maximum(qy, 0.0) ** 2) + np.minimum(np.maximum(qx, qy), 0.0) - radius
    return -outside


def region(mask, convex=0.5, concave=0.5):
    """The signed distance in tiles to the edge of the type in a corner case, positive where the type is. The edge runs through the middles
    of the tile's borders, square to them, and bends inside the tile: a lone corner of the type is a rounded bulge (radius convex), a lone
    corner of another type a rounded bay (radius concave), two corners on one side a straight edge, two opposite corners two bulges."""
    corners = [(1, True, True), (2, False, True), (4, True, False), (8, False, False)]
    count = bin(mask).count('1')
    if count == 4:
        return np.full_like(X, 9.0)
    if count == 1 or (count == 2 and mask in (1 | 8, 2 | 4)):
        return np.max([rounded(west, north, convex) for bit, west, north in corners if mask & bit], axis=0)
    if count == 3:
        return -np.max([rounded(west, north, concave) for bit, west, north in corners if not mask & bit], axis=0)
    west = mask in (1 | 4,); east = mask in (2 | 8,); north = mask in (1 | 2,)
    if west or east:
        return (0.5 - X) if west else (X - 0.5)
    return (0.5 - Y) if north else (Y - 0.5)


def stones(rng, count, smallest, largest, inner):
    """Stones as (x, y, radius, stretch, angle, shade) in tiles: in the border band of the tile (the base, repeated with every tile) or,
    with inner, wholly inside the part away from the borders (a variant)."""
    found = []
    while len(found) < count:
        x, y = rng.random(2); radius = smallest + (largest - smallest) * rng.random() ** 2
        border = min(x, y, 1.0 - x, 1.0 - y)
        if inner and border < WINDOW + radius: continue
        if not inner and border > WINDOW * 0.8: continue
        found.append((x, y, radius, 0.6 + 0.4 * rng.random(), rng.random() * math.pi, rng.random()))
    return found


def lay_stones(height, color, found, palette, rise, repeat):
    """Lays stones on a height and colour field: each a flattened dome, its colour from the palette by its shade."""
    for x, y, radius, stretch, angle, shade in found:
        for ox in ((-1, 0, 1) if repeat else (0,)):
            for oy in ((-1, 0, 1) if repeat else (0,)):
                cx = x + ox; cy = y + oy
                if cx < -0.5 - radius or cx > 1.5 + radius or cy < -0.5 - radius or cy > 1.5 + radius: continue
                du = (X - cx) * math.cos(angle) + (Y - cy) * math.sin(angle); dv = -(X - cx) * math.sin(angle) + (Y - cy) * math.cos(angle)
                d = np.sqrt((du / radius) ** 2 + (dv / (radius * stretch)) ** 2)
                d = d * (1.0 + 0.22 * np.sin(np.arctan2(dv, du) * 3.0 + shade * 9.0) + 0.12 * np.sin(np.arctan2(dv, du) * 5.0 + angle))
                dome = np.clip(1.0 - d ** 3, 0.0, 1.0) ** 0.7 * radius * CELL_METRES * rise
                top = dome > 0.0
                lifted = np.maximum(height, height + dome)
                height[top] = lifted[top]
                tone = palette[0] * (1 - shade) + palette[1] * shade
                lit = np.clip(1.0 - d, 0.0, 1.0)[..., None] ** 0.4 * 0.15 + 0.85
                color[top] = (tone * lit)[top]


def cracks(rng, count, width):
    """Cracks of dried ground that repeat with every tile: 1 on a crack between cells of a Voronoi pattern, 0 away from it."""
    seeds = rng.random((count, 2)).astype(np.float32)
    ys, xs = np.mgrid[0:RES, 0:RES].astype(np.float32); xs = (xs + 0.5) / RES; ys = (ys + 0.5) / RES
    first = np.full((RES, RES), 9.0, np.float32); second = np.full((RES, RES), 9.0, np.float32)
    for sx, sy in seeds:
        for ox in (-1, 0, 1):
            for oy in (-1, 0, 1):
                d = np.sqrt((xs - sx - ox) ** 2 + (ys - sy - oy) ** 2)
                second = np.where(d < first, first, np.minimum(second, d)); first = np.minimum(first, d)
    return np.clip(1.0 - (second - first) / width, 0.0, 1.0) ** 1.5


class Surface:
    """The fields of one variant of a ground over a block, before its corner case cuts it."""

    def __init__(self):
        self.height = np.zeros((SIZE, SIZE), np.float32)
        self.color = np.zeros((SIZE, SIZE, 3), np.float32)
        self.rough = np.full((SIZE, SIZE), 0.85, np.float32)
        self.metal = np.zeros((SIZE, SIZE), np.float32)
        self.liquid = None      # colour of the liquid of a sunken type
        self.ripple = None      # height of the liquid's surface, for its shading


def tinted(low, high, share):
    return low * (1.0 - share[..., None]) + high * share[..., None]


# --- the grounds ---

def ash(base, variant):
    """Ash ground: grey-brown dust in soft drifts with fine grit."""
    surface = Surface(); w = window()
    drift = blend(spread(noise(base, 0.35)), spread(noise(variant, 0.35)), w)
    grit = blend(spread(noise(base, 0.03)), spread(noise(variant, 0.03)), w)
    surface.height = drift * 0.008
    tone = blend(spread(noise(base, 0.7)), spread(noise(variant, 0.7)), w)
    surface.color = tinted(linear((92, 84, 76)), linear((126, 116, 106)), np.clip(0.5 + tone * 0.1 + drift * 0.08 + grit * 0.12, 0, 1))
    found = stones(base, 10, 0.008, 0.02, False)
    lay_stones(surface.height, surface.color, found, (linear((84, 80, 76)), linear((126, 118, 108))), 0.5, True)
    lay_stones(surface.height, surface.color, stones(variant, 6, 0.008, 0.02, True), (linear((84, 80, 76)), linear((126, 118, 108))), 0.5, False)
    surface.rough[:] = 0.9
    return surface


def plating(base, variant):
    """Ancient plating: worn metal plates of half a metre with seams and rivets, scratched and rusted; the plates away from the borders lie
    a little askew or are missing."""
    surface = Surface(); w = window()
    u = (X * 4.0) % 1.0; v = (Y * 4.0) % 1.0
    plate_x = np.floor(X * 4.0).astype(int); plate_y = np.floor(Y * 4.0).astype(int)
    inner = (plate_x >= 1) & (plate_x <= 2) & (plate_y >= 1) & (plate_y <= 2)
    seam = np.minimum(np.minimum(u, 1 - u), np.minimum(v, 1 - v))
    # the four inner plates of a variant: four, two wide, two tall or one large plate
    layout = variant.integers(0, 4)
    inside_x = (X > 0.3) & (X < 0.7) & (plate_y >= 1) & (plate_y <= 2); inside_y = (Y > 0.3) & (Y < 0.7) & (plate_x >= 1) & (plate_x <= 2)
    vertical_seam = np.minimum(u, 1 - u); horizontal_seam = np.minimum(v, 1 - v)
    if layout in (1, 3):
        seam = np.where(inside_x & (np.abs(X - 0.5) < 0.1), horizontal_seam, seam)
    if layout in (2, 3):
        seam = np.where(inside_y & (np.abs(Y - 0.5) < 0.1), np.where(inside_x & (np.abs(X - 0.5) < 0.1) & (layout == 3), 1.0, vertical_seam), seam)
    groove = 1.0 - smoothstep(0.0, 0.05, seam)
    tilt = np.zeros_like(X); lost = np.zeros_like(X, dtype=bool)
    for px in (1, 2):
        for py in (1, 2):
            here = (plate_x == px) & (plate_y == py)
            ax, ay, lift = variant.normal(0, 0.012, 3)
            tilt[here] = (ax * (u[here] - 0.5) + ay * (v[here] - 0.5) + lift)
            lost[here] = variant.random() < 0.1
    rivet = np.zeros_like(X)
    for cu in (0.1, 0.9):
        for cv in (0.1, 0.9):
            rivet = np.maximum(rivet, np.clip(1.0 - np.sqrt((u - cu) ** 2 + (v - cv) ** 2) / 0.045, 0, 1))
    wear = blend(spread(noise(base, 0.25)), spread(noise(variant, 0.25)), w)
    scratch = blend(spread(noise(base, 0.02)), spread(noise(variant, 0.02)), w)
    rust = np.clip((spread(noise(variant, 0.25)) * 0.6 - 0.75 + spread(noise(variant, 0.05)) * 0.12) * w, 0, 0.5)
    stain = np.clip(spread(noise(variant, 0.15)) - 0.9, 0, 1) * w * 0.35
    surface.height = 0.02 - groove * 0.012 + rivet * 0.006 + np.where(inner, tilt, 0.0)
    metal = tinted(linear((70, 73, 72)), linear((92, 94, 90)), np.clip(0.5 + scratch * 0.25, 0, 1))
    surface.color = tinted(metal, linear((96, 64, 42)), rust)
    surface.color = tinted(surface.color, linear((34, 32, 30)), stain)
    surface.color *= (1.0 - groove * 0.45)[..., None]
    surface.rough = 0.5 + rust * 0.35
    surface.metal = np.clip(0.55 - rust * 0.6, 0, 1)
    if lost.any():
        # a missing plate: the dust under it, a little lower
        dust = spread(noise(variant, 0.08))
        surface.height[lost] = (-0.01 + dust * 0.004)[lost]
        surface.color[lost] = tinted(linear((70, 64, 58)), linear((92, 84, 76)), np.clip(dust * 0.3 + 0.5, 0, 1))[lost]
        surface.rough[lost] = 0.9; surface.metal[lost] = 0.0
    return surface


def rubble(base, variant):
    """Rubble: brown earth strewn with broken stones and concrete."""
    surface = Surface(); w = window()
    soil = blend(spread(noise(base, 0.3)), spread(noise(variant, 0.3)), w)
    grit = blend(spread(noise(base, 0.025)), spread(noise(variant, 0.025)), w)
    surface.height = soil * 0.008
    surface.color = tinted(linear((68, 58, 48)), linear((96, 84, 70)), np.clip(soil * 0.3 + 0.5 + grit * 0.15, 0, 1))
    palette = (linear((78, 72, 64)), linear((128, 120, 108)))
    lay_stones(surface.height, surface.color, stones(base, 40, 0.015, 0.065, False), palette, 0.3, True)
    lay_stones(surface.height, surface.color, stones(variant, 18, 0.015, 0.08, True), palette, 0.3, False)
    surface.rough[:] = 0.92
    return surface


def slag(base, variant):
    """Slag rock: a lumpy bed of light grey rock, pitted, with dark crevices and rusty stains."""
    surface = Surface(); w = window()
    lumps = blend(spread(noise(base, 0.22)), spread(noise(variant, 0.22)), w)
    ridges = blend(spread(noise(base, 0.09)), spread(noise(variant, 0.09)), w)
    pits = blend(spread(noise(base, 0.03)), spread(noise(variant, 0.03)), w)
    ridged = 1.0 - np.abs(ridges)
    surface.height = lumps * 0.03 + ridged * 0.022 + pits * 0.001
    shade = np.clip(0.5 + lumps * 0.12 + ridged * 0.15 + pits * 0.05, 0, 1)
    surface.color = tinted(linear((84, 82, 80)), linear((124, 120, 116)), shade)
    stain = np.clip(blend(spread(noise(base, 0.3)), spread(noise(variant, 0.3)), w) - 1.0, 0, 1) * 0.5
    surface.color = tinted(surface.color, linear((120, 92, 66)), stain)
    surface.rough[:] = 0.9
    return surface


def mud(base, variant):
    """Dry mud: a brown crust broken into curled plates by cracks."""
    surface = Surface(); w = window()
    crack = blend(spread(cracks(base, 14, 0.035)), spread(cracks(variant, 14, 0.035)), w)
    tone = blend(spread(noise(base, 0.3)), spread(noise(variant, 0.3)), w)
    grit = blend(spread(noise(base, 0.025)), spread(noise(variant, 0.025)), w)
    surface.height = 0.015 - crack * 0.02 + tone * 0.006
    surface.color = tinted(linear((86, 72, 60)), linear((118, 100, 84)), np.clip(0.5 + tone * 0.25 + grit * 0.1, 0, 1))
    surface.color *= (1.0 - crack * 0.55)[..., None]
    surface.rough[:] = 0.92
    return surface


def sludge(base, variant):
    """The sludge pit: a bank of wet dark earth and stones, and the liquid, a thick olive black with slow swirls and a faint film of oil."""
    surface = Surface()
    clods = spread(noise(base, 0.05)); clods_variant = spread(noise(variant, 0.05))
    surface.ripple = None
    surface.height = clods      # replaced by the bank in cut(); kept for its noise
    surface.color = tinted(linear((62, 54, 44)), linear((84, 74, 60)), np.clip(0.5 + clods * 0.25, 0, 1))
    surface.clods = (clods, clods_variant)
    stones_base = stones(base, 22, 0.012, 0.04, False); stones_variant = stones(variant, 8, 0.012, 0.04, True)
    surface.stones = (stones_base, stones_variant)
    liquid_window = window(SHIFT * LIQUID)
    swirl = blend(spread(noise(base, 0.45)), spread(noise(variant, 0.45)), liquid_window)
    fine = blend(spread(noise(base, 0.06)), spread(noise(variant, 0.06)), liquid_window)
    film_field = blend(spread(noise(base, 0.3)), spread(noise(variant, 0.3)), liquid_window)
    band = np.abs(np.sin(film_field * 2.2 * np.pi)) ** 10
    lift = np.clip(0.45 + swirl * 0.08 + fine * 0.1, 0, 1)
    color = tinted(linear((8, 9, 4)), linear((24, 27, 10)), lift)
    film = tinted(linear((70, 52, 84)), linear((44, 84, 76)), np.clip(0.5 + swirl * 0.5, 0, 1))
    color = tinted(color, film, band * 0.14)
    surface.liquid = color
    surface.ripple = swirl * 0.002 + fine * 0.0015
    return surface


# code, name, make, edge: ('flat', fringe reach, fringe softness) or ('sunken',)
TYPES = [('.', 'ash-ground', ash, ('flat', 0.16, 0.06)),
         ('p', 'plating', plating, ('flat', 0.08, 0.015)),
         ('r', 'rubble', rubble, ('flat', 0.18, 0.05)),
         ('h', 'slag-rock', slag, ('flat', 0.16, 0.04)),
         ('m', 'dry-mud', mud, ('flat', 0.16, 0.04)),
         ('~', 'sludge', sludge, ('sunken',))]
SEED = 4417
GAIN = {'.': 0.74, 'p': 0.68, 'r': 0.8, 'h': 0.74, 'm': 0.76, '~': 1.0}   # brings the rendered grounds to the brightness of the maps' palette


RADII = [(0.5, 0.5), (0.4, 0.44), (0.46, 0.36)]     # per variant: the radius of a bulge and of a bay, in tiles

# The tilesets: smogland keeps the grounds as they are made; another tileset gives each code its own name and brings the ground's colour
# to a mean colour (sRGB), after taking away the share of its saturation it names, so the detail of the ground stays and only its tone
# changes; the sunken type also names the mean colour of its liquid.
TILESETS = {
    'smogland': None,
    'mire': {'.': ('oily-mud', (70, 64, 46), 0.35), 'p': ('grating', (76, 80, 74), 0.5), 'r': ('wet-gravel', (82, 78, 68), 0.5),
             'h': ('lichen-rock', (86, 96, 62), 0.6), 'm': ('tar-crust', (48, 42, 36), 0.5), '~': ('oil-water', (54, 48, 36), 0.3, (16, 20, 13))},
    'frost': {'.': ('pale-dust', (164, 166, 166), 0.75), 'p': ('cold-plating', (116, 124, 132), 0.6), 'r': ('scree', (132, 132, 134), 0.7),
              'h': ('frost-rock', (190, 202, 212), 0.8), 'm': ('salt-crust', (200, 196, 186), 0.8), '~': ('coolant-ice', (140, 148, 156), 0.7, (96, 136, 158))},
}


def grade(color, mean, desaturation, opaque):
    """Brings a colour field (linear, the last axis RGB) to a mean colour (sRGB): takes away a share of its saturation, then scales each
    channel so that the mean over the opaque samples is the given one."""
    grey = color @ np.array([0.2126, 0.7152, 0.0722], np.float32)
    pale = color * (1.0 - desaturation) + grey[..., None] * desaturation
    gain = linear(mean) / np.maximum(pale[opaque].mean(axis=0), 1e-6)
    return (pale * gain).astype(np.float32)


def cut(surface, mask, edge, base, variant, radii):
    """The fields of a corner case: (height, colour RGBA, roughness, metal, liquid colour or None, liquid height or None)."""
    convex, concave = radii
    border = blend(spread(noise(base, 0.1)), spread(noise(variant, 0.1)), window()) + 0.5 * blend(spread(noise(base, 0.035)), spread(noise(variant, 0.035)), window())
    reach = 0.5 + 0.5 * np.tanh(border * 1.5)
    if edge[0] == 'flat':
        # the edge wanders along the curve; past it the type thins out in a grainy fringe
        _, far, soft = edge
        inside = region(mask, convex, concave) + border * 0.04
        grain = blend(spread(noise(base, 0.015)), spread(noise(variant, 0.015)), window())
        fade = 1.0 - np.clip((-inside - far * reach * 0.5) / (far + soft), 0.0, 1.0)
        alpha = np.where(inside >= 0.0, 1.0, smoothstep(0.3, 0.7, fade + grain * 0.22))
        height = surface.height * np.sqrt(alpha)
        color = np.dstack([surface.color, alpha])
        return height, color, surface.rough, surface.metal, None, None
    # the sunken type: a bank falling from the edge of the pit to its foot, the liquid in the pit, a thin dark stain on the ground beside it
    inside = region(mask, convex, concave * BAY / 0.5)
    lip = LIP * reach
    # the run by how much the edge faces the view: the direction to the nearest edge, north or south against east or west
    toward_y, toward_x = np.gradient(inside, 1.0 / RES)
    facing = np.abs(toward_y) / (np.sqrt(toward_x ** 2 + toward_y ** 2) + 1e-6)
    run = SIDE_RUN + (RUN - SIDE_RUN) * smoothstep(0.2, 0.95, facing)
    share = np.clip((inside + lip) / (run + lip), 0.0, 1.0)
    fall = 1.0 - (1.0 - share) ** SLOPE
    depth = DEPTH * fall
    screen = window(SHIFT * depth)
    clods = blend(surface.clods[0], surface.clods[1], screen)
    height = np.where(inside + lip > 0.0, -depth + clods * 0.025 * np.clip(np.sin(np.pi * share), 0.0, 1.0) ** 0.5, 0.0).astype(np.float32)
    # dry earth at the top with a light crumbled edge catching the light, wet dark earth further down
    earth = tinted(linear((74, 64, 52)), linear((30, 27, 22)), np.clip(fall * 1.15 + clods * 0.1, 0, 1))
    crest = (1.0 - smoothstep(0.0, 0.035, inside + lip)) * (inside + lip > 0.0)
    earth = tinted(earth, linear((112, 100, 84)), crest * 0.55)
    color = earth.copy()
    rocks_height = np.zeros_like(height); palette = (linear((44, 40, 34)), linear((96, 88, 76)))
    lay_stones(rocks_height, color, surface.stones[0], palette, 0.4, True)
    lay_stones(rocks_height, color, surface.stones[1], palette, 0.4, False)
    on_bank = (share > 0.05) & (share < 0.9)
    height = np.where(on_bank, height + rocks_height, height)
    color = np.where(on_bank[..., None], color, earth)
    wet = smoothstep(0.3, 0.7, fall)
    color = color * (1.0 - wet[..., None] * 0.3)
    rough = (0.8 - wet * 0.5).astype(np.float32)
    stain = 0.5 * (1.0 - smoothstep(0.0, 0.035 + 0.02 * reach, -(inside + lip)))
    alpha = np.where(inside + lip > 0.0, 1.0, stain)
    color = np.where((inside + lip > 0.0)[..., None], color, linear((30, 26, 20)))
    # the liquid: a thin rim of scum where it meets the bank, and darker in the soft shade just beyond it
    meet = inside - run * WATERLINE
    scum = smoothstep(0.0, 0.012, meet) * (1.0 - smoothstep(0.012, 0.03, meet))
    shade = 1.0 - 0.45 * (1.0 - smoothstep(0.0, 0.04 + 0.3 * run, meet))
    liquid = tinted(surface.liquid * shade[..., None], linear((58, 54, 36)), scum * 0.5)
    return height, np.dstack([color, alpha]), rough, np.zeros_like(rough), liquid, surface.ripple


def build(type_index, tileset='smogland'):
    """The fields of every corner case and variant of a type of a tileset, laid out with the cases along and the variants down."""
    code, name, make, edge = TYPES[type_index]
    columns, rows = len(MASKS), VARIANTS
    height = np.zeros((rows * SIZE, columns * SIZE), np.float32)
    color = np.zeros((rows * SIZE, columns * SIZE, 4), np.float32)
    rough = np.zeros((rows * SIZE, columns * SIZE), np.float32)
    metal = np.zeros((rows * SIZE, columns * SIZE), np.float32)
    liquid = np.zeros((rows * SIZE, columns * SIZE, 3), np.float32) if edge[0] == 'sunken' else None
    ripple = np.zeros((rows * SIZE, columns * SIZE), np.float32) if edge[0] == 'sunken' else None
    for v in range(rows):
        surface = make(np.random.default_rng(SEED + type_index), np.random.default_rng(SEED * 31 + type_index * 7 + v + 1))
        for c, mask in enumerate(MASKS):
            fields = cut(surface, mask, edge, np.random.default_rng(SEED + 100 + type_index), np.random.default_rng(SEED * 17 + type_index * 5 + v), RADII[v])
            area = (slice(v * SIZE, (v + 1) * SIZE), slice(c * SIZE, (c + 1) * SIZE))
            height[area] = fields[0]; color[area] = fields[1] * np.array([GAIN[code]] * 3 + [1.0], np.float32); rough[area] = fields[2]; metal[area] = fields[3]
            if liquid is not None: liquid[area] = fields[4]; ripple[area] = fields[5]
    palette = TILESETS[tileset]
    if palette is not None:
        name, mean, desaturation = palette[code][:3]
        color[..., :3] = grade(color[..., :3], mean, desaturation, color[..., 3] > 0.5)
        if liquid is not None: liquid = grade(liquid, palette[code][3], desaturation, np.ones(liquid.shape[:2], dtype=bool))
    return {'code': code, 'name': name, 'height': height, 'color': color, 'rough': rough, 'metal': metal, 'liquid': liquid, 'ripple': ripple, 'liquidDepth': LIQUID}
