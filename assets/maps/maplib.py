# The shared parts of the map tools: reads the objects of a map file and checks a map. preview.py prints the checks of a map file.
#
# Symmetry: a map of two players is the same after half a turn; a map of four players is the same in both mirrors (left to right and top to
# bottom); a map of eight players is the same in both mirrors and in both diagonals.
#
# Places are in cells, as fractions: the cell of the column 7 lies from 7.0 to 8.0 and has its centre at 7.5. The place of a husk, a stack
# and a start is the centre of a cell, that of a vent a cell corner.
#
# Checks (on the walk grid, 4 walk cells along a cell, as the engine's pathfinding sees it: a walk cell is free when its tile passes ground
# units and no map object stands on it, and its clearance is its distance in walk cells to the nearest walk cell that is not free or to the
# map edge, counted like the king moves on a chess board):
#   symmetry      where units go and build, map objects, starts and smog basins are the same in every image of the map; the look of the ground may differ
#   pockets       the ground an infantry unit can stand on is one piece
#   lanes         a packed Crawler (clearance CRAWLER) and a lane of LANE cells (clearance LANE * 2) join every start and stack
#   halls         a town hall (HALL by HALL cells of building ground, no map object on it) stands at every start and keeps at least SPACING
#                 cells to the footprint of every husk (the game's drop-off spacing); every other field has such a site within HALL_SEARCH
#                 cells of its middle, as the computer player searches
#
# Smog basins: standing smog that belongs to the map, a level per cell from 0 (none) to 9 (full); the game reads a level of 5 or more as
# smog (a density of 128 of 255) and draws the lower levels as thin haze. The map file holds them as 'smog': {'rows': [...]}, one digit a cell.
import numpy as np

CELL = 32; WALK = 4; BUILDABLE = '.prm'; BLOCKED = '~'
HUSK = 'smogfront:husk'; VENT = 'smogfront:vent'; STACK = 'smogfront:stack'
SIZES = {HUSK: (3, 3), VENT: (2, 2), STACK: (3, 3)}; SMOG = {VENT: 5, STACK: 8}   # the smog reach of a device at the start, in cells
CRAWLER = 12        # the clearance a packed Crawler needs: 1 + ceil((90 - 4) / 8) for its largest extent of 90 world units and walk cells of 8
INFANTRY = 3        # the clearance a Tender needs
LANE = 8            # the width in cells every designed lane has at least
FIELD_REACH = 15    # the computer player counts the husks within 15 cells of a start, or of a husk, as one field
HALL = 5            # the side of a town hall in cells
SPACING = 3         # the cells a town hall keeps to the footprint of every husk (the game's drop-off spacing)
HALL_SEARCH = 9     # the computer player searches the site of a town hall within 9 cells of the middle of a field
HALL_MARGIN = 2     # the cells the computer player keeps between the site of a town hall and every map object

def read_objects(map_file):
    """The map objects of a map file as (type, x, y, amount) in world units, the map's units first."""
    return [(unit['type'], unit['x'], unit['y'], 0) for unit in map_file['units']] + [(unit['type'], unit['x'], unit['y'], unit['amount']) for unit in map_file['resources']]

def footprint(kind, x, y):
    """The cells a map object covers: left, top, width, height."""
    width, height = SIZES[kind]
    return int(round(x / CELL - width / 2)), int(round(y / CELL - height / 2)), width, height

def find_hall_gap(x, y, husks):
    """The smallest number of cells between the footprint of a hall centred at a place (in cells) and the footprint of a husk, along the
    columns or the rows, whichever is larger."""
    return int(min(max(abs(x - hx), abs(y - hy)) for hx, hy in husks)) - (HALL + SIZES[HUSK][0]) // 2

def find_fields(objects):
    """The husk fields of a map as the computer player groups them: the places (in cells) of husks joined by steps within FIELD_REACH."""
    fields = []
    for place in [(x / CELL, y / CELL) for kind, x, y, amount in objects if kind == HUSK]:
        joined = [field for field in fields if any((place[0] - x) ** 2 + (place[1] - y) ** 2 <= FIELD_REACH ** 2 for x, y in field)]
        fields = [field for field in fields if field not in joined] + [sum(joined, []) + [place]]
    return fields

def check_halls(ground, objects, halls, fields):
    """Checks the town hall sites: a hall at each of the named places (in cells) and, for each field (husk places in cells) without such a
    place within FIELD_REACH of its middle, the site the computer player finds: among the sites within HALL_SEARCH cells of the middle (the
    computer's grid of sites) that take a hall and keep HALL_MARGIN cells to every map object, the one nearest to the middle. Returns the
    lines of the report and whether all hold."""
    size = ground.shape[0]; taken = np.zeros(ground.shape, dtype=bool); kept = np.zeros(ground.shape, dtype=bool); lines = []; passed = True
    for kind, x, y, amount in objects:
        left, top, width, height = footprint(kind, x, y); taken[top:top + height, left:left + width] = True
        kept[max(top - HALL_MARGIN, 0):top + height + HALL_MARGIN, max(left - HALL_MARGIN, 0):left + width + HALL_MARGIN] = True
    husks = [(x / CELL, y / CELL) for kind, x, y, amount in objects if kind == HUSK]
    def fits(x, y, room):
        left, top = int(x - HALL / 2), int(y - HALL / 2)
        return 0 <= left <= size - HALL and 0 <= top <= size - HALL and not room[top:top + HALL, left:left + HALL].any() and bool(np.isin(ground[top:top + HALL, left:left + HALL], list(BUILDABLE)).all())
    for name, (x, y) in halls:
        gap = find_hall_gap(x, y, husks); fit = fits(x, y, taken); passed &= fit and gap >= SPACING
        lines.append('halls: %s at %d,%d takes a hall %s, %d cells to the nearest husk' % (name, int(x), int(y), fit, gap))
    for field in fields:
        mx = sum(int(round(x * CELL)) for x, y in field) // len(field); my = sum(int(round(y * CELL)) for x, y in field) // len(field)
        if any((mx / CELL - x) ** 2 + (my / CELL - y) ** 2 <= FIELD_REACH ** 2 for name, (x, y) in halls): continue
        column, row = (mx - HALL * CELL // 2) // CELL, (my - HALL * CELL // 2) // CELL; site = None; best = None
        for down in range(-HALL_SEARCH, HALL_SEARCH + 1):
            for right in range(-HALL_SEARCH, HALL_SEARCH + 1):
                x, y = (column + right) * CELL + HALL * CELL // 2, (row + down) * CELL + HALL * CELL // 2; distance = (x - mx) ** 2 + (y - my) ** 2
                if (best is None or distance < best) and fits(x / CELL, y / CELL, kept) and find_hall_gap(x / CELL, y / CELL, husks) >= SPACING: best = distance; site = (x / CELL, y / CELL)
        passed &= site is not None
        lines.append('halls: the field of %d husks at %.1f,%.1f has %s' % (len(field), mx / CELL, my / CELL, 'no site within the search of the computer player' if site is None else 'a site at %d,%d, %d cells to the nearest husk, %.1f cells from the middle' % (
            int(site[0]), int(site[1]), find_hall_gap(site[0], site[1], husks), best ** 0.5 / CELL)))
    return lines, passed

def moves(size, players):
    """The moves of a place (x, y) onto its images in a map of the size for the player count, the place itself first."""
    turns = [lambda x, y: (x, y), lambda x, y: (size - x, size - y)]
    if players >= 4: turns += [lambda x, y: (size - x, y), lambda x, y: (x, size - y)]
    if players >= 8: turns += [lambda x, y: (y, x), lambda x, y: (size - y, size - x), lambda x, y: (size - y, x), lambda x, y: (y, size - x)]
    return turns

def grid_turns(players):
    """The turns of a grid of cells that carry the map onto its images, the map itself left out."""
    turns = [lambda grid: grid[::-1, ::-1]]
    if players >= 4: turns += [lambda grid: grid[:, ::-1], lambda grid: grid[::-1, :]]
    if players >= 8: turns += [lambda grid: grid.T, lambda grid: grid[::-1, ::-1].T, lambda grid: grid[:, ::-1].T, lambda grid: grid[::-1, :].T]
    return turns

def find_clearance(ground, objects, limit=LANE * WALK):
    """The clearance of every walk cell, 0 for a cell that is not free, at most the limit."""
    free = np.repeat(np.repeat(ground != BLOCKED, WALK, axis=0), WALK, axis=1)
    for kind, x, y, amount in objects:
        left, top, width, height = footprint(kind, x, y)
        free[top * WALK:(top + height) * WALK, left * WALK:(left + width) * WALK] = False
    clearance = free.astype(np.int32); eroded = free
    for _ in range(limit - 1):
        padded = np.pad(eroded, 1, constant_values=False); rows, columns = eroded.shape
        eroded = np.logical_and.reduce([padded[1 + down:1 + down + rows, 1 + right:1 + right + columns] for down in (-1, 0, 1) for right in (-1, 0, 1)])
        if not eroded.any(): break
        clearance += eroded
    return clearance

def find_pieces(open_cells):
    """Numbers the pieces of open walk cells joined by steps to the eight neighbours, 0 for a closed cell; the largest piece is 1."""
    rows, columns = open_cells.shape; pieces = np.zeros((rows, columns), dtype=np.int32); sizes = []
    for row, column in zip(*np.nonzero(open_cells)):
        if pieces[row, column]: continue
        number = len(sizes) + 1; stack = [(row, column)]; pieces[row, column] = number; count = 0
        while stack:
            at_row, at_column = stack.pop(); count += 1
            for next_row in (at_row - 1, at_row, at_row + 1):
                for next_column in (at_column - 1, at_column, at_column + 1):
                    if 0 <= next_row < rows and 0 <= next_column < columns and open_cells[next_row, next_column] and not pieces[next_row, next_column]:
                        pieces[next_row, next_column] = number; stack.append((next_row, next_column))
        sizes.append(count)
    order = np.argsort(sizes)[::-1]; ranks = np.zeros(len(sizes) + 1, dtype=np.int32); ranks[order + 1] = np.arange(1, len(sizes) + 1)
    return ranks[pieces], sorted(sizes, reverse=True)

def check_symmetry(ground, objects, starts, players, basins=None):
    """Whether the ground (what blocks and what takes buildings), the map objects, the starts and the smog basins (if given) are the same in
    every image of the map."""
    size = ground.shape[0]; world = size * CELL; basins = np.zeros(ground.shape, dtype=int) if basins is None else basins
    turns = grid_turns(players); places = moves(world, players)[1:]
    use = (ground != BLOCKED).astype(int) + np.isin(ground, list(BUILDABLE))
    same_ground = all(bool((use == turn(use)).all()) for turn in turns)
    same_objects = all(sorted(objects) == sorted((kind, *move(x, y), amount) for kind, x, y, amount in objects) for move in places)
    same_starts = all(sorted(starts) == sorted(move(x, y) for x, y in starts) for move in places)
    same_basins = all(bool((basins == turn(basins)).all()) for turn in turns)
    return same_ground, same_objects, same_starts, same_basins

def check_lanes(ground, objects, places):
    """Checks the ground a unit can stand on and the lanes between places (in cells). Returns the lines of the report and whether all hold."""
    clearance = find_clearance(ground, objects); lines = []; passed = True
    pieces, sizes = find_pieces(clearance >= INFANTRY)
    lines.append('pockets: the ground of an infantry unit has %d piece(s)%s' % (len(sizes), '' if len(sizes) == 1 else ', the others of %s walk cells' % sizes[1:]))
    passed &= len(sizes) == 1
    for name, need in (('a packed Crawler', CRAWLER), ('a lane of %d cells' % LANE, LANE * WALK // 2)):
        pieces, sizes = find_pieces(clearance >= need); joined = [read_piece(pieces, x, y) for x, y in places]
        share = sizes[0] * 100.0 / max(int((clearance >= INFANTRY).sum()), 1)
        lines.append('lanes: %s (clearance %d) joins %d of %d starts, naturals and stacks; its ground is %.0f%% of the infantry ground' % (name, need, sum(piece == 1 for piece in joined), len(places), share))
        passed &= all(piece == 1 for piece in joined)
    return lines, passed, clearance

def read_piece(pieces, x, y, reach=6.5):
    """The lowest number of a piece with a walk cell within the reach (in cells) of a place, or 0."""
    rows, columns = pieces.shape; yy, xx = np.mgrid[0:rows, 0:columns]
    near = ((xx + 0.5 - x * WALK) ** 2 + (yy + 0.5 - y * WALK) ** 2 <= (reach * WALK) ** 2) & (pieces > 0)
    return int(pieces[near].min()) if near.any() else 0
