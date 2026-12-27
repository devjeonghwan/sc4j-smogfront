# Composes the tiles of a ground tileset from its corner cases (build.py): every tile a map can show as one opaque picture.
#
# The corner cases are an atlas of 15 columns, one row per ground type and variant, the types lowest first: the case c (1 top left + 2 top
# right + 4 bottom left + 8 bottom right, the corners where the type is) in column c - 1, transparent where the type is not.
#
# The tiles come in two parts. First, where one or two types meet, the layout of the engine's boundary tile rule (StandardBoundaryTileSelector):
# a variant of the type at position p of the order has 1 + 14 * p tiles, the type alone, then for each lower type, lowest first, the 14 cases of
# the corners the type has over it (1 top left + 2 top right + 4 bottom right + 8 bottom left, clockwise). The variants of a type follow one
# another and the types too. The tileset's JSON lists the tiles of each type in that order under its map code. Second, one tile for each way
# three or four types meet at the corners (find_meetings), so that no tile of a map cuts a type off at its border.
# assets/maps/groundtiles.py picks the tiles of a map from both.
import itertools
import numpy as np

CASES = 15
COLUMNS = 27


def find_meetings(count):
    """The ways three or four of a number of types meet at the corners of a tile, clockwise from the top left, in the order of their tiles."""
    return [corners for corners in itertools.product(range(count), repeat=4) if len(set(corners)) > 2]


def compose(cases, codes, variants, size):
    """Composes the tiles of a tileset from the atlas of its corner cases and gives them as an atlas, with the tiles of each map code."""
    def cut(type, variant, corners):
        case = corners & 3 | (corners & 8) >> 1 | (corners & 4) << 1
        top = (type * variants + variant) * size; left = (case - 1) * size
        return cases[top:top + size, left:left + size].astype(np.float32)

    def draw(variant, corners):
        lowest = min(corners); tile = cut(lowest, variant, CASES)[..., :3]
        for type in sorted(set(corners) - {lowest}):
            edge = cut(type, variant, sum(1 << corner for corner, other in enumerate(corners) if other == type)); share = edge[..., 3:] / 255.0
            tile = edge[..., :3] * share + tile * (1 - share)
        return tile

    tiles = []; legend = {}
    for upper, code in enumerate(codes):
        first = len(tiles)
        for variant in range(variants):
            tiles.append(draw(variant, (upper,) * 4))
            for lower in range(upper):
                tiles += [draw(variant, [upper if case >> corner & 1 else lower for corner in range(4)]) for case in range(1, CASES)]
        legend[code] = list(range(first, len(tiles)))
    tiles += [draw(0, corners) for corners in find_meetings(len(codes))]
    atlas = np.zeros((-(-len(tiles) // COLUMNS) * size, COLUMNS * size, 3), np.uint8)
    for index, tile in enumerate(tiles):
        top = index // COLUMNS * size; left = index % COLUMNS * size
        atlas[top:top + size, left:left + size] = np.round(tile).astype(np.uint8)
    return atlas, legend
