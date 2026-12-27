# Picks the ground tiles of a map from the ground codes of its rows and stores them in the map file: python assets/maps/groundtiles.py [--replace] [map.json ...]
# Default: every map of the game. A map that has tiles keeps them, so tiles changed by hand stay; --replace picks them again.
#
# The ground of a corner, where four cells meet, comes from those cells (find_corners): sludge only where all four are sludge, so sludge never
# shows on a cell a unit can enter; else the most frequent ground of the other cells, the highest of equals. A sludge cell without such a corner
# gets sludge on those of its corners with the most sludge cells around, so that every cell a unit cannot enter shows some.
# The tile of a cell (select_tiles) is the one the engine's StandardBoundaryTileSelector picks where one or two grounds meet at its corners, in
# the variant TilesetLegend.selectVariant gives for its column and row, else the tile of that meeting (assets/terrain/compose.py).
import json, os, sys
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, '..', 'terrain'))
import compose

RESOURCES = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront'))
SLUDGE = '~'; CORNERS = ((0, 0), (0, 1), (1, 1), (1, 0))      # row and column of the corners of a cell, clockwise from the top left
CASES = 14                                                   # the boundary tiles over one lower ground


def find_corners(ground, codes):
    """The grounds of the corners of a map, one more than its cells each way, as positions in the order of the codes, lowest first."""
    cells = np.array([[codes.index(code) for code in row] for row in ground]); around = np.pad(cells, 1, mode='edge')
    around = np.stack((around[:-1, :-1], around[:-1, 1:], around[1:, 1:], around[1:, :-1]), axis=-1); sludge = codes.index(SLUDGE)
    counts = np.stack([(around == code).sum(axis=-1) for code in range(len(codes))], axis=-1); wet = counts[..., sludge].copy()
    counts[..., sludge] = np.where(wet == len(CORNERS), wet, 0)
    corners = len(codes) - 1 - counts[..., ::-1].argmax(axis=-1)
    for row, column in np.argwhere(cells == sludge):
        places = [(row + down, column + right) for down, right in CORNERS]
        if all(wet[place] < len(CORNERS) for place in places):
            for place in places:
                if wet[place] == max(wet[other] for other in places): corners[place] = sludge
    return corners


def select_variant(columns, rows, count):
    """The variant of the tile of a cell among a number of them: the hash of TilesetLegend.selectVariant."""
    value = (columns * 0x9E3779B1 + rows * 0x85EBCA77) & 0xFFFFFFFF
    value ^= value >> 16; value = value * 0x85EBCA6B & 0xFFFFFFFF; value ^= value >> 13; value = value * 0xC2B2AE35 & 0xFFFFFFFF; value ^= value >> 16
    return value * count >> 32


def select_tiles(corners, tileset):
    """The tile of every cell of a map from the grounds of its corners, over the tiles of each code of a tileset."""
    codes = list(tileset); first = sum(len(tiles) for tiles in tileset.values())
    meetings = {grounds: first + index for index, grounds in enumerate(compose.find_meetings(len(codes)))}

    def select(column, row):
        grounds = tuple(int(corners[row + down, column + right]) for down, right in CORNERS); highest = max(grounds); lowest = min(grounds)
        if grounds in meetings: return meetings[grounds]
        choices = tileset[codes[highest]]; size = 1 + highest * CASES; case = sum(1 << corner for corner, ground in enumerate(grounds) if ground == highest)
        return choices[select_variant(column, row, len(choices) // size) * size + (1 + lowest * CASES + case - 1 if lowest < highest else 0)]

    return np.array([[select(column, row) for column in range(corners.shape[1] - 1)] for row in range(corners.shape[0] - 1)])


def read_tileset(name):
    """The tiles of each map code of a tileset of the pack, lowest ground first."""
    return json.load(open(os.path.join(RESOURCES, 'pack', 'tiles', name + '.json'), encoding='utf-8'))['tiles']


def lay_tiles(map_file):
    """Gives the terrain of a map file the tiles of its rows, one text per row with the numbers of its cells."""
    terrain = map_file['terrain']; tileset = read_tileset(map_file['tileset'])
    tiles = select_tiles(find_corners(terrain['rows'], list(tileset)), tileset); width = len(str(tiles.max()))
    terrain['tiles'] = [' '.join(str(tile).rjust(width) for tile in row) for row in tiles]


if __name__ == '__main__':
    names = [name for name in sys.argv[1:] if name != '--replace']; folder = os.path.join(RESOURCES, 'maps')
    for path in names or [os.path.join(folder, name) for name in sorted(os.listdir(folder)) if name.endswith('.json')]:
        map_file = json.load(open(path, encoding='utf-8')); kept = 'tiles' in map_file['terrain'] and '--replace' not in sys.argv
        if not kept:
            lay_tiles(map_file)
            with open(path, 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2) + '\n')
        print('%s: tiles %s' % (map_file['name'], 'kept' if kept else 'picked'))
