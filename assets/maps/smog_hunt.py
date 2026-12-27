# Makes the map file of the custom map Smog Hunt: python assets/maps/smog_hunt.py [out.json]
# Default: src/main/resources/smogfront/maps/smog-hunt.json. The file is made from here only, so a change made to it by hand is lost.
#
# Places are in cells, x to the right and y down, as rectangles (left, top, width, height) or centres. Times are in ticks, 20 a second.
#
# The district is a square of three by three blocks between streets, with a ring street about it. The middle block is the depot of the seekers;
# each of the eight others (BLOCKS) has an Observatory in it. Smog stands in six of twelve banks at a time (BANKS, PATTERNS): the four inner
# crossings and the eight places where a street meets the ring.
#
# The rules run on the slot of the district (CITY), so they go on when a person leaves. The phases: SWAP clears the board and swaps the sides,
# SET_UP starts the round, HIDING and HUNTING are its two parts, RESTING shows the result, and DECIDING ends the game or starts the next round.
# Each crew is one force; the switches hider and seeker of a player tell its side in the round. The triggers of the players run before those of
# the district in every tick, so what they note there (a Prowler beside an Observatory) is used in the same tick.
#
# A slot that no person takes is played by the triggers of add_computer_hider and add_computer_seeker. They decide in steps (the switch think),
# by places (Place): where own units stand, which places hold smog, and enemy units only as far as the player sees them (visible-unit-count).
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

SIZE = 64; CELL = 32; CITY = 6; NEUTRAL = 7; CREWS = ((0, 1, 2), (3, 4, 5)); PLAYERS = CREWS[0] + CREWS[1]
PROWLER, WARDEN, SCRUBBER, WORKING = ('smogfront:' + name for name in ('prowler', 'warden', 'scrubber', 'scrubber-deployed'))
SCOUT = 'smogfront:moth'; OPEN, SHUT = 'smogfront:observatory', 'smogfront:observatory-locked'

SWAP, SET_UP, HIDING, HUNTING, RESTING, DECIDING, SURVEY = range(1, 8)
ROUNDS = 5; NEEDED = 5                                  # the rounds before a tie is played out, and the Observatories the hiders need
HIDE = 300; HUNT = 3200; BREAK = 180                    # the length of the parts of a round
HOLD = 120; JAM = 40; REPAIR = 20                       # how long a Prowler stays beside an Observatory and a Scrubber, and the seconds until the next Scrubber
OPENING = 15                                            # the seconds of the hunt before the Observatories can be shut
SHIFT = 32; NOTICE = 6                                  # the seconds between two shifts of the smog, and how long before one it is announced
WIN_POINTS = 4; SHUT_POINTS = 3                         # the points of a won round and of a shut Observatory; a caught Prowler and a broken Scrubber give one
FULL = 230                                              # the density of a bank
THINK = {'hider': 26, 'seeker': 30}                     # the ticks between two decisions of a computer player
RESERVE = 9; BACK = 12                                  # the Prowlers that replace caught ones in a round, and the seconds until one comes
GUARD = 4                                               # how much more often a computer seeker goes to an Observatory than to a bank
DARING = 2                                              # how many of 60 decisions send a hidden Prowler to one certain Observatory near it

MACHINE = 'smogfront:mechanisms/'; ALARM_SOUND = MACHINE + 'lockdown-in'; SHUT_SOUND = MACHINE + 'stack-stop'; SHIFT_SOUND = 'smogfront:abilities/deep-smog'
CLEAR_SOUND = MACHINE + 'scrubber-on'; NEAR_SOUND = MACHINE + 'stance-set'; START_SOUND = MACHINE + 'lockdown-out'; WIN_SOUND = MACHINE + 'raise-camp'

FIRST = 11; STEP = 15; BLOCK = 12                 # the first cell of the blocks, from block to block, and their size
BUILDINGS = {'H': ('habitat-locked', 3, 3), 'G': ('garrison-locked', 3, 3), 'A': ('arsenal-locked', 3, 3), 'D': ('dome-locked', 5, 5), 'F': ('foundry-locked', 4, 6),
             'K': ('airdock-locked', 4, 4), 'R': ('redoubt-locked', 2, 2), 'E': ('extractor-locked', 2, 2), 'S': ('stack-stopped', 3, 3), 'O': ('observatory', 3, 3)}

# The blocks by column and row: buildings by the letters of BUILDINGS, '~' a pool of sludge, '.' open ground.
BLOCKS = {
    (0, 0): ('Dome Court', '돔 뜰', '''
HHH..DDDDD..
HHH..DDDDD..
HHH..DDDDD..
.....DDDDD..
RR...DDDDD..
RR..........
......OOO.EE
HHH...OOO.EE
HHH...OOO...
HHH.GGG...RR
....GGG...RR
....GGG.....'''),
    (1, 0): ('Long Market', '긴 장터', '''
GGG.HHH.AAA.
GGG.HHH.AAA.
GGG.HHH.AAA.
............
............
RR...OOO..RR
RR...OOO..RR
.....OOO....
............
HHH..EE..HHH
HHH..EE..HHH
HHH......HHH'''),
    (2, 0): ('Old Foundry', '옛 파운드리', '''
..FFFF..HHH.
..FFFF..HHH.
..FFFF..HHH.
..FFFF......
..FFFF..OOO.
..FFFF..OOO.
........OOO.
EE..........
EE..HHH.AAA.
....HHH.AAA.
RR..HHH.AAA.
RR..........'''),
    (0, 1): ('Pump Basin', '펌프장', '''
GGG.~~~~....
GGG.~~~~.HHH
GGG.~~~~.HHH
.........HHH
..OOO.......
..OOO..SSS..
..OOO..SSS..
.......SSS..
HHH.........
HHH.~~~~~.RR
HHH.~~~~~.RR
....~~~~~...'''),
    (2, 1): ('Airdock Yard', '에어독 마당', '''
RR..KKKK....
RR..KKKK.HHH
....KKKK.HHH
....KKKK.HHH
............
HHH...OOO...
HHH...OOO.EE
HHH...OOO.EE
............
..AAA..HHH..
..AAA..HHH..
..AAA..HHH..'''),
    (0, 2): ('Forge Lane', '대장간 길', '''
..AAA...RR..
..AAA...RR..
..AAA.......
......HHH.EE
OOO...HHH.EE
OOO...HHH...
OOO....FFFF.
.......FFFF.
HHH.EE.FFFF.
HHH.EE.FFFF.
HHH....FFFF.
.......FFFF.'''),
    (1, 2): ('Canal Row', '수로변', '''
HHH......GGG
HHH..RR..GGG
HHH..RR..GGG
............
............
...OOO..~~~~
...OOO..~~~~
...OOO..~~~~
............
AAA.HHH..RR.
AAA.HHH..RR.
AAA.HHH.....'''),
    (2, 2): ('Lantern Yard', '등불 마당', '''
HHH..EE..GGG
HHH..EE..GGG
HHH......GGG
....OOO.....
RR..OOO..HHH
RR..OOO..HHH
.........HHH
..DDDDD.....
..DDDDD.EE..
..DDDDD.EE..
..DDDDD...RR
..DDDDD...RR'''),
}

NEAR, FAR = 24.5, 39.5; LOW, HIGH = 9.5, 54.5
BANKS = [(NEAR, LOW), (FAR, LOW), (HIGH, NEAR), (HIGH, FAR), (FAR, HIGH), (NEAR, HIGH), (LOW, FAR), (LOW, NEAR), (NEAR, NEAR), (FAR, NEAR), (FAR, FAR), (NEAR, FAR)]
PATTERNS = [(1, 3, 5, 7, 10, 12), (2, 4, 6, 8, 9, 11), (1, 2, 5, 6, 9, 11), (3, 4, 7, 8, 10, 12)]      # the banks that hold smog together
CORNERS = [((9.5, 9.5), (13.5, 9.5), (9.5, 13.5)), ((54.5, 9.5), (50.5, 9.5), (54.5, 13.5)), ((54.5, 54.5), (50.5, 54.5), (54.5, 50.5)),
           ((9.5, 54.5), (13.5, 54.5), (9.5, 50.5))]                                                     # where the Prowlers of a crew member come in
DEPOT = [(29, 29), (35, 29), (32, 35)]                                                                   # where the seekers of a crew come in

ground = [['~'] * SIZE for _ in range(SIZE)]; path = [[False] * SIZE for _ in range(SIZE)]
locations = []; triggers = []; variables = []; counters = []; units = []; decals = []; blocked = set()
noise = random.Random(7)


# ---- the ground

def lay(rect, codes='r', course=True):
    """Lays ground on a rectangle: one code, or several that take turns in patches."""
    left, top, width, height = rect
    for y in range(top, top + height):
        for x in range(left, left + width):
            ground[y][x] = codes[int((math.sin(x * 0.9 + y * 0.35) + math.sin(y * 1.1 - x * 0.4) + 2) / 4.001 * len(codes))]
            path[y][x] |= course and ground[y][x] != '~'

def add_decal(picture, x, y, scale=1.0):
    decals.append({'picture': 'decals/' + picture, 'x': round(x * CELL), 'y': round(y * CELL), 'scale': round(scale * 100)})

def add_prop(kind, x, y):
    units.append({'type': 'smogfront:' + kind, 'slot': NEUTRAL, 'x': round(x * CELL), 'y': round(y * CELL)})

def make_block(column, row, name, rows):
    """Lays one block and puts its buildings down; gives the centre of its Observatory."""
    left, top = FIRST + column * STEP, FIRST + row * STEP; taken = set(); relay = None; lay((left, top, BLOCK, BLOCK), '.m.')
    for y, line in enumerate(rows):
        for x, letter in enumerate(line):
            if letter == '~': ground[top + y][left + x] = '~'; path[top + y][left + x] = False
            if letter not in BUILDINGS or (x, y) in taken: continue
            kind, width, height = BUILDINGS[letter]; taken |= {(x + right, y + down) for right in range(width) for down in range(height)}
            assert all(rows[y + down][x + right] == letter for right in range(width) for down in range(height)), (name, x, y)
            lay((left + x, top + y, width, height), 'h'); centre = (left + x + width / 2, top + y + height / 2)
            add_prop(kind, *centre)
            if letter == 'O': relay = centre
    lay((int(relay[0] - 2.5), int(relay[1] - 2.5), 5, 5), 'p')
    blocked.update((left + x, top + y) for x, y in taken)
    return relay

def make_streets():
    lay((8, 8, 48, 48), 'r')
    for offset in (23, 38): lay((offset, 8, 3, 48), 'r.r'); lay((8, offset, 48, 3), 'r.r')
    for x, y in BANKS: lay((int(x) - 1, int(y) - 1, 3, 3), 'p')
    lay((26, 26, 12, 12), 'r'); lay((27, 27, 10, 10), 'p')

def make_depot():
    """The middle block: an open yard with wrecks in its corners."""
    for kind, x, y in (('zenith-wreck', 27.6, 36.2), ('jack-wreck', 36.4, 27.4), ('gleaner-wreck', 36.6, 36.6), ('jack-wreck', 27.2, 27.4)):
        add_prop(kind, x, y); blocked.update((int(x) + right, int(y) + down) for right in (-1, 0, 1) for down in (-1, 0, 1))

def make_signs_of_age():
    """Stains, scorches and craters on the streets and in the yards."""
    for _ in range(70):
        x, y = noise.uniform(8.5, 55.5), noise.uniform(8.5, 55.5)
        if (int(x), int(y)) in blocked or not path[int(y)][int(x)]: continue
        add_decal(noise.choice(('stain-oil', 'stain-rust', 'debris', 'debris', 'scorch-small-1', 'scorch-small-2', 'scorch-small-3', 'crater-1', 'crater-2')), x, y, noise.uniform(0.5, 0.9))
    for x, y in ((32, 32), (20, 40), (45, 26)): add_decal('scorch-large-%d' % (1 + int(x) % 3), x, y, 0.7)

def make_outskirts():
    """Dry ground with ruins that nobody reaches, behind a moat of sludge."""
    def hills(x, y): return math.sin(x * 0.31 + 1) + math.sin(y * 0.27 + 2) + math.sin((x + y) * 0.19) + 0.7 * math.sin((x - 2 * y) * 0.23)
    for y in range(SIZE):
        for x in range(SIZE):
            if min(x, y, SIZE - 1 - x, SIZE - 1 - y) < 5: ground[y][x] = 'h' if hills(x, y) < 0.2 else 'm' if hills(x, y) < 1.2 else 'r'
    for kind, x, y in (('stack-stopped', 2.5, 14.5), ('stack-stopped', 61.5, 33.5), ('stack-stopped', 20.5, 61.5), ('stack-stopped', 44.5, 2.5), ('habitat-locked', 2.5, 27.5),
                       ('habitat-locked', 2.5, 31.5), ('garrison-locked', 28.5, 2.5), ('habitat-locked', 61.5, 18.5), ('arsenal-locked', 36.5, 61.5), ('habitat-locked', 40.5, 61.5),
                       ('airdock-locked', 2, 46), ('airdock-locked', 62, 47)): add_prop(kind, x, y)
    for kind, x, y in (('caravan-wreck', 54, 2.6), ('caravan-wreck', 10, 61.6), ('ram-wreck', 53, 61.6), ('yard-wreck', 2.6, 7), ('smelter-wreck', 61.4, 8), ('hauler-wreck', 20, 2.4)): add_prop(kind, x, y)


# ---- the pieces of a trigger

def add_location(name, centre, width, height=None):
    """A rectangle about a centre, as far as it lies on the map."""
    x, y = centre; height = height or width; bound = lambda place: min(max(round(place * CELL), 0), SIZE * CELL - 1)
    locations.append({'name': name, 'left': bound(x - width / 2), 'top': bound(y - height / 2), 'right': bound(x + width / 2), 'bottom': bound(y + height / 2)})
    return name

def add_variables(scope, *names): variables.extend({'name': name, 'scope': scope, 'value': 0} for name in names)

def add_trigger(players, conditions, *actions, repeating=True):
    trigger = {'players': list(players)}
    if repeating: trigger['repeating'] = True
    trigger['conditions'] = conditions; trigger['actions'] = list(actions); triggers.append(trigger)

def is_set(variable, state='set'): return {'type': 'switch', 'variable': variable, 'state': state}
def is_clear(variable): return is_set(variable, 'cleared')
def is_value(variable, comparison, amount): return {'type': 'variable', 'variable': variable, 'comparison': comparison, 'amount': amount}
def is_just(variable, amount): return is_value(variable, 'exactly', amount)
def is_least(variable, amount): return is_value(variable, 'at-least', amount)
def is_most(variable, amount): return is_value(variable, 'at-most', amount)
def is_computer(): return {'type': 'controller', 'player': 'current', 'controller': 'computer'}
def is_timer_out(): return {'type': 'timer', 'timer': 0, 'comparison': 'at-most', 'amount': 0}
def has(kind=None, location=None, amount=1, comparison='at-least', player='current'):
    condition = {'type': 'unit-count', 'player': player}
    if kind: condition['unitType'] = kind
    if location: condition['location'] = location
    condition.update(comparison=comparison, amount=amount); return condition
def has_none(kind=None, location=None, player='current'): return has(kind, location, 0, 'at-most', player)
def sees(kind, location, amount=1, comparison='at-least', players='all'):
    return {'type': 'visible-unit-count', 'player': players, 'unitType': kind, 'location': location, 'comparison': comparison, 'amount': amount}

def wait(ticks): return {'type': 'wait', 'amount': ticks}
def change(variable, operation, amount, players=None): return {'type': 'set-variable', 'variable': variable, **({'player': players} if players is not None else {}), 'operation': operation, 'amount': amount}
def put(variable, amount, players=None): return change(variable, 'set', int(amount), players)
def add(variable, amount, players=None): return change(variable, 'add', amount, players)
def take(variable, amount, players=None): return change(variable, 'subtract', amount, players)
def roll(variable, lowest, highest): return {'type': 'randomize-variable', 'variable': variable, 'minimum': lowest, 'maximum': highest}
def order(kind, location, name, destination, player='current'):
    action = {'type': 'order-units', 'player': player, 'unitType': kind}
    if location: action['location'] = location
    return dict(action, order='smogfront:' + name, destination=destination)
def create(kind, location, amount=1, player='current'): return {'type': 'create-units', 'player': player, 'unitType': kind, 'location': location, 'amount': amount}
def set_smog(location, density, instant=True): return {'type': 'set-smog', 'location': location, 'amount': density, 'instant': instant}
def mark(location, kind, duration, players='all'): return {'type': 'mark-ground', 'location': location, 'mark': kind, 'duration': duration, 'player': players}
def show(location, effect, sound=None): return {'type': 'show-effect', 'location': location, 'effect': effect, **({'sound': sound} if sound else {}), 'player': 'all'}
def ping(location, players): return {'type': 'minimap-ping', 'player': players, 'location': location}
def play(sound, players): return {'type': 'play-sound', 'player': players, 'sound': sound}
def say(text, players): return {'type': 'display-message', 'player': players, 'text': '@' + text}
def tell(text, players, portrait, duration=140): return {'type': 'transmission', 'player': players, 'portrait': portrait, 'text': '@' + text, 'duration': duration, 'wait': False}
def note(text): return {'type': 'comment', 'text': text}


# ---- the places

def shape(name, centre, size):
    """The locations of a round patch of smog: three rectangles over each other."""
    return [add_location('%s-smog-%d' % (name, index), centre, width, height) for index, (width, height) in enumerate(((size, size - 4), (size - 2, size - 2), (size - 4, size)), 1)]

def is_free(x, y): return 8 <= x < 56 and 8 <= y < 56 and path[y][x] and (x, y) not in blocked

def find_spots(name, centre, reach, count):
    """Locations of free places inside a patch of smog, as far from each other as they can be."""
    cells = [(x + 0.5, y + 0.5) for x in range(SIZE) for y in range(SIZE) if is_free(x, y) and math.dist((x + 0.5, y + 0.5), centre) <= reach]
    spots = [max(cells, key=lambda cell: (round(math.dist(cell, centre), 3), cell))]
    while len(spots) < count: spots.append(max(cells, key=lambda cell: (min(round(math.dist(cell, spot), 3) for spot in spots), cell)))
    return [add_location('%s-spot-%d' % (name, index), spot, 1) for index, spot in enumerate(spots, 1)]

class Place:
    """A place the computer players know: a bank or the ground about an Observatory, with the switch that tells that smog stands there."""
    def __init__(self, number, name, centre, size, switch):
        self.number = number; self.name = name; self.centre = centre; self.switch = switch
        self.smog = shape(name, centre, size); self.zone = add_location(name + '-zone', centre, 11); self.core = add_location(name + '-core', centre, 8)
        self.wide = add_location(name + '-wide', centre, 17); self.reach = add_location(name + '-reach', centre, 34); self.spots = find_spots(name, centre, 3.8, 3)

def find_near(centre, places, count, nearest=1.0):
    """The places nearest to a point, from a smallest distance on."""
    return sorted((place for place in places if math.dist(place.centre, centre) >= nearest), key=lambda place: (round(math.dist(place.centre, centre), 3), place.number))[:count]


# ---- the rules

SIDES = [(1, ({'type': 'force', 'force': 1}, {'type': 'force', 'force': 2})), (2, ({'type': 'force', 'force': 2}, {'type': 'force', 'force': 1}))]      # the crew that hides, with the forces of the hiders and the seekers

def add_start():
    """What happens once: the map becomes known, nothing of the district can be hurt, and chance picks the crew that hides first."""
    add_variables('game', 'phase', 'round', 'rounds', 'open', 'hiding', 'corner', 'out', 'left', 'caught', 'reserve', 'winner', 'north', 'south', 'lead')
    add_variables('player', 'hider', 'seeker', 'placed', 'told'); add_variables('player', 'points', 'back', 'repair')
    counters.extend([{'variable': 'caught', 'event': 'deaths', 'unitType': PROWLER}, {'variable': 'points', 'event': 'kills', 'unitType': PROWLER}])
    add_trigger([CITY], [{'type': 'always'}], {'type': 'computer', 'player': 'all', 'state': 'off'},
                {'type': 'modify-units', 'player': NEUTRAL, 'property': 'invincible', 'amount': 1}, roll('hiding', 1, 2), put('rounds', ROUNDS),
                put('phase', SWAP), repeating=False)

def add_swap():
    """The start of a round: an empty board, the sides swapped, and the units of both sides."""
    for hiding, (hiders, seekers) in SIDES:
        relate = lambda first, second, relation: [{'type': 'set-relation', 'player': one, 'otherPlayer': other, 'relation': relation} for one in first for other in second]
        hidden, hunting = CREWS[hiding - 1], CREWS[2 - hiding]
        add_trigger([CITY], [is_just('phase', SWAP), is_just('hiding', 3 - hiding)], note('Prowlers count nobody as an enemy, so they do not fire on their own and stay hidden.'),
                    *[{'type': 'remove-units', 'player': slot, 'amount': -1} for slot in PLAYERS], put('hiding', hiding), put('hider', 1, hiders), put('seeker', 0, hiders),
                    put('hider', 0, seekers), put('seeker', 1, seekers),
                    *relate(hidden, hunting, 'neutral'), *relate(hunting, hidden, 'neutral'), put('phase', SET_UP))
        add_trigger([CITY], [is_just('phase', HIDING), is_timer_out(), is_just('hiding', hiding)], note('Nobody shoots before the hunt starts.'), *relate(hunting, hidden, 'enemy'))
    heights = [add_location('height-%d-%d' % (x, y), (x, y), 2) for y in range(4, SIZE, 14) for x in range(4, SIZE, 14)]
    wrecks = [(unit['type'], add_location('wreck-%d' % number, (unit['x'] / CELL, unit['y'] / CELL), 1)) for number, unit in enumerate(units, 1) if unit['type'].endswith('-wreck')]
    add_trigger([CITY], [is_just('phase', SET_UP), is_least('round', 1)], note('Wrecks rot away, so every round sets them out again.'),
                *[{'type': 'remove-units', 'player': NEUTRAL, 'unitType': kind, 'amount': -1} for kind in sorted({kind for kind, _ in wrecks})],
                *[create(kind, place, 1, NEUTRAL) for kind, place in wrecks])
    add_trigger([CITY], [is_just('phase', SET_UP)], note('Moths over the district show both crews the ground and the first banks, before anybody hides.'), put('phase', SURVEY), *[put(name, 0, 'all') for name in ('placed', 'told', 'back', 'repair')], put('out', 0), put('open', 0), put('caught', 0), put('reserve', RESERVE), put('left', RESERVE + 9),
                add('round', 1), roll('corner', 0, 3), roll('pattern', 1, len(PATTERNS)), put('lay', 1), order(SHUT, None, 'unlock', 'depot', NEUTRAL),
                *[create(SCOUT, height, 1, crew[0]) for crew in CREWS for height in heights], wait(24), *[{'type': 'remove-units', 'player': crew[0], 'amount': -1} for crew in CREWS],
                {'type': 'set-timer', 'timer': 0, 'amount': HIDE}, {'type': 'show-countdown', 'timer': 0, 'label': '@hide-time'}, put('phase', HIDING))
    for slot in PLAYERS:
        index = slot % 3; gate = add_location('gate-%d' % (slot + 1), DEPOT[index], 2)
        guard = {'type': 'modify-units', 'player': 'current', 'property': 'invincible', 'amount': 1}; pick = {'type': 'select-units', 'player': 'current'}
        for corner in range(len(CORNERS)):
            start = 'corner-%d' % ((index + corner) % len(CORNERS) + 1); view = {'type': 'center-view', 'player': 'current', 'location': start}
            add_trigger([slot], [is_just('phase', HIDING), is_set('hider'), is_clear('placed'), is_just('corner', corner)],
                        put('placed', 1), *[create(PROWLER, '%s-%d' % (start, part)) for part in (1, 2, 3)], view, wait(2), pick)
            add_trigger([slot], [is_just('phase', HUNTING), is_just('back', 1), *[has_none(WARDEN, start + '-wide', foe) for foe in CREWS[1 - slot // 3]]],
                        put('back', 0), create(PROWLER, start + '-1'), say('returned', 'current'), ping(start, 'current'))
        add_trigger([slot], [is_just('phase', HIDING), is_set('seeker'), is_clear('placed')], put('placed', 1), create(SCRUBBER, gate), create(WARDEN, gate, 2), guard,
                    {'type': 'center-view', 'player': 'current', 'location': 'depot'}, wait(2), pick)
        add_trigger([slot], [is_just('phase', HIDING), is_set('seeker'), is_set('placed'), has(None, 'depot', 2, 'at-most')], order(None, None, 'move', gate), say('wait', 'current'), wait(30))
        add_trigger([slot], [is_just('phase', HUNTING), is_just('repair', 1)], put('repair', 0), create(SCRUBBER, gate), guard, say('repaired', 'current'), ping(gate, 'current'))
    add_trigger(PLAYERS, [is_just('phase', HUNTING), is_set('hider'), is_just('back', 0), is_least('reserve', 1), has(PROWLER, None, 2, 'at-most')], take('reserve', 1), put('back', BACK))
    for name in ('back', 'repair'): add_trigger(PLAYERS, [is_least(name, 2)], wait(19), take(name, 1))
    for crew, slots in enumerate(CREWS):
        for side, unit in (('hider', PROWLER), ('seeker', WARDEN)):
            add_trigger(slots, [is_just('phase', HIDING), is_set(side), is_clear('told')], put('told', 1), {'type': 'objectives', 'player': 'current', 'text': '@%s-%d' % (side, crew + 1)},
                        tell('brief-' + side, 'current', unit, 200))
    add_trigger([CITY], [is_just('phase', HIDING), is_timer_out()], put('phase', HUNTING), put('shift', SHIFT), {'type': 'set-timer', 'timer': 0, 'amount': HUNT},
                {'type': 'show-countdown', 'timer': 0, 'label': '@hunt-time'}, play(START_SOUND, 'all'), say('hunt-starts', 'all'),
                wait(OPENING * 20), put('open', 1), say('open', 'all'), play(ALARM_SOUND, 'all'), *[ping(relay.name, 'all') for relay in relays])

def add_end():
    """How a round ends, and the game."""
    for hiding, (hiders, seekers) in SIDES:
        points = [score_points(hiding, amount) for amount in (1, WIN_POINTS)]
        add_trigger([CITY], [is_least('caught', 1), is_just('hiding', hiding)], take('caught', 1), take('left', 1), *points[0][1], say('caught', 'all'),
                    play('smogfront:combat/infantry-death', hiders))
        for reason, condition, winner, unit in (('out', is_least('out', NEEDED), 0, PROWLER), ('all-caught', is_most('left', 0), 1, WARDEN), ('time', is_timer_out(), 1, WARDEN)):
            add_trigger([CITY], [is_just('phase', HUNTING), is_just('hiding', hiding), condition], put('phase', RESTING), put('winner', winner + 1), *points[1][winner], {'type': 'hide-countdown'},
                        tell('end-' + reason, 'all', unit), play(WIN_SOUND, 'all'), wait(BREAK), put('phase', DECIDING))
    add_trigger([CITY], [is_just('phase', DECIDING), is_most('round', ROUNDS - 1)], put('phase', SWAP))
    for crew, name, condition in ((1, 'north', is_least('lead', 1)), (2, 'south', is_most('lead', -1))):
        add_trigger([CITY], [is_just('phase', DECIDING), condition], put('phase', 0), {'type': 'objectives', 'player': 'all', 'text': '@won-' + name}, say('won-%s-message' % name, 'all'),
                    {'type': 'victory', 'player': {'type': 'force', 'force': crew}}, {'type': 'defeat', 'player': {'type': 'force', 'force': 3 - crew}})
    add_trigger([CITY], [is_just('phase', DECIDING)], note('A tie is played out in one more round.'), tell('tie', 'all', SCRUBBER), add('rounds', 1), wait(80), put('phase', SWAP))

def score_points(hiding, amount):
    """The actions that give points to the hiders and to the seekers of a round; the lead is the points of the north less those of the south."""
    north, south = [add('north', amount), add('lead', amount)], [add('south', amount), take('lead', amount)]
    return (north, south) if hiding == 1 else (south, north)

def add_smog():
    """The banks: the smog of a pattern at the start of a round, and the shifts between patterns, announced on the ground and by a message."""
    add_variables('game', 'pattern', 'next', 'lay', 'shift')
    clear = [action for bank in banks for action in (put(bank.switch, 0), *[set_smog(part, 0, False) for part in bank.smog])]
    clear += [action for relay in relays for action in (put(relay.switch, 0), put(relay.name + '-held', 0), *[set_smog(part, 0, False) for part in relay.smog])]
    for number, pattern in enumerate(PATTERNS, 1):
        add_trigger([CITY], [is_just('lay', 1), is_just('pattern', number)], put('lay', 0), *clear,
                    *[action for bank in pattern for action in (put(banks[bank - 1].switch, 1), *[set_smog(part, FULL) for part in banks[bank - 1].smog])])
    add_trigger([CITY], [is_just('phase', HUNTING), is_least('shift', 1)], wait(19), take('shift', 1))
    add_trigger([CITY], [is_just('phase', HUNTING), is_just('shift', NOTICE), is_just('next', 0)], roll('next', 1, len(PATTERNS) - 1))
    for old, before in enumerate(PATTERNS, 1):
        for step in range(1, len(PATTERNS)):
            new = (old + step - 1) % len(PATTERNS) + 1; coming = [banks[bank - 1] for bank in PATTERNS[new - 1] if bank not in before]; going = [banks[bank - 1] for bank in before if bank not in PATTERNS[new - 1]]
            rise = lambda density: [set_smog(part, density) for bank in coming for part in bank.smog]
            add_trigger([CITY], [is_just('next', step), is_just('pattern', old)], put('next', -1), say('shift', 'all'), play(SHIFT_SOUND, 'all'),
                        *[mark(bank.core, 'safe', NOTICE * 20) for bank in coming], *[mark(bank.core, 'warning', NOTICE * 20) for bank in going], wait(NOTICE * 20 - 40), *rise(60), wait(20), *rise(100),
                        wait(20), *rise(FULL), *[put(bank.switch, 1) for bank in coming], *[put(bank.switch, 0) for bank in going],
                        *[set_smog(part, 0, False) for bank in going for part in bank.smog], put('pattern', new), put('shift', SHIFT), put('next', 0))

def add_relays():
    """The Observatories: a Prowler that stays beside one shuts it, and smog fills the ground about it for the rest of the round."""
    for relay in relays:
        name = relay.name; held, touched, near = name + '-held', name + '-touched', name + '-near'; hold = add_location(name + '-hold', relay.centre, 7)
        add_variables('game', held, touched, name + '-quiet'); add_variables('player', near); add_variables('game', name + '-alarm')
        add_trigger(PLAYERS, [is_set('hider'), is_clear(relay.switch), is_just('phase', HUNTING), is_just('open', 1), has(PROWLER, hold)], put(touched, 1), put(near, 1))
        add_trigger(PLAYERS, [is_set(near), is_clear(relay.switch), has_none(PROWLER, hold)], put(near, 0))
        add_trigger(PLAYERS, [is_set(near), is_set(relay.switch)], put(near, 0), add('points', SHUT_POINTS))
        for hiding, (hiders, seekers) in SIDES:
            add_trigger([CITY], [is_just('phase', HUNTING), is_just('open', 1), is_clear(relay.switch), is_just('hiding', hiding)], mark(hold, 'safe', 21, hiders), wait(19))
            add_trigger([CITY], [is_just(touched, 1), is_just(held, 0), is_just(name + '-quiet', 0), is_just('hiding', hiding)], put(name + '-quiet', 1), put(name + '-alarm', 1),
                        ping(name, seekers), play(ALARM_SOUND, seekers), say(name + '-alarm', seekers), say(name + '-start', hiders), wait(THINK['seeker'] + 5), put(name + '-alarm', 0), wait(65), put(name + '-quiet', 0))
            add_trigger([CITY], [is_least(held, HOLD), is_clear(relay.switch), is_just('hiding', hiding)], put(relay.switch, 1), put(held, 0), put(touched, 0), add('out', 1), *score_points(hiding, SHUT_POINTS)[0],
                        order(OPEN, hold, 'lock-down', name, NEUTRAL), play(SHUT_SOUND, 'all'), say(name + '-shut', 'all'), ping(name, 'all'),
                        *[set_smog(part, 100) for part in relay.smog], wait(20), *[set_smog(part, FULL) for part in relay.smog])
        add_trigger([CITY], [is_just(touched, 1)], put(touched, 2), add(held, 1), note('The time a Prowler stays counts up, and down again once it leaves.'))
        add_trigger([CITY], [is_just(touched, 0), is_least(held, 1)], take(held, 1)); add_trigger([CITY], [is_just(touched, 2)], put(touched, 0))

def add_scrubbers():
    """The working Scrubbers: the hiders hear of each, and a Prowler that stays beside one breaks it."""
    add_variables('player', 'working')
    for slot in PLAYERS:
        name = 'scrubber-%d' % (slot + 1); here = add_location(name, DEPOT[slot % 3], 5); about = add_location(name + '-about', DEPOT[slot % 3], 14)
        add_variables('game', name + '-held', name + '-touched')
        others = CREWS[1 - slot // 3]; own, foes = SIDES[slot // 3][1]
        add_trigger([slot], [is_set('seeker'), has(WORKING)], *[{'type': 'move-location', 'player': 'current', 'unitType': WORKING, 'destination': place} for place in (here, about)])
        add_trigger([slot], [is_set('seeker'), is_clear('working'), has(WORKING)], put('working', 1), ping(here, foes), play(CLEAR_SOUND, foes), say('clearing', foes))
        add_trigger([slot], [is_set('working'), has_none(WORKING)], put('working', 0))
        add_trigger(others, [is_set('hider'), is_just('phase', HUNTING), dict(is_set('working'), player=slot), has(PROWLER, here)], put(name + '-touched', 1))
        add_trigger([CITY], [is_just(name + '-touched', 1), is_just(name + '-held', 1)], mark(here, 'danger', JAM), play(ALARM_SOUND, own), say('jamming', own))
        add_trigger([CITY], [is_just(name + '-touched', 1)], put(name + '-touched', 2), add(name + '-held', 1))
        add_trigger([CITY], [is_just(name + '-touched', 0), is_least(name + '-held', 1)], put(name + '-held', 0)); add_trigger([CITY], [is_just(name + '-touched', 2)], put(name + '-touched', 0))
        add_trigger([CITY], [is_least(name + '-held', JAM)], put(name + '-held', 0), {'type': 'kill-units', 'player': slot, 'unitType': WORKING, 'amount': -1}, put('repair', REPAIR, slot),
                    *score_points(2 - slot // 3, 1)[0], say('jammed', 'all'), ping(here, 'all'), wait(40), {'type': 'remove-units', 'player': NEUTRAL, 'unitType': 'smogfront:scrubber-wreck', 'amount': -1})

def add_warnings():
    """A Prowler in smog is told when it sees a seeker in the same bank."""
    add_variables('player', 'warned')
    for bank in banks:
        for kind in (WARDEN, SCRUBBER):
            add_trigger(PLAYERS, [is_set('hider'), is_set(bank.switch), is_clear('warned'), {'type': 'controller', 'player': 'current', 'controller': 'human'}, has(PROWLER, bank.zone), sees(kind, bank.zone)],
                        put('warned', 1), play(NEAR_SOUND, 'current'), ping(bank.name, 'current'), say('near', 'current'), wait(120), put('warned', 0))


# ---- the computer players

def add_thinking():
    """Every computer player decides in steps of its own; the numbers it draws make its choices."""
    add_variables('player', 'think'); add_variables('player', 'dice', 'must', 'goal', 'state', 'patience')
    for slot in PLAYERS:
        for side, ticks in THINK.items():
            add_trigger([slot], [is_computer(), is_least('phase', HIDING), is_set(side)], wait(ticks - 1 - slot % 3 * 2), put('think', 1), roll('dice', 1, 60), wait(slot % 3 * 2))

def add_computer_hider():
    """Goes from smog to an Observatory and back, leaves a place where it sees a seeker or whose smog went, and sometimes runs for a working Scrubber."""
    mind = [is_set('think'), is_set('hider')]
    for slot in PLAYERS:
        about, here = 'scrubber-%d-about' % (slot + 1), 'scrubber-%d' % (slot + 1)
        add_trigger(CREWS[1 - slot // 3], mind + [is_most('dice', 8), has(PROWLER, about), sees(WORKING, about, players=slot)], order(PROWLER, about, 'move', here), put('think', 0))
    for corner, parts in enumerate(CORNERS, 1):
        for part, centre in enumerate(parts, 1):
            here = 'corner-%d-%d' % (corner, part)
            for index, bank in enumerate(find_near(centre, banks, 4)):
                low = (index * 15 + part * 20) % 60
                add_trigger(PLAYERS, mind + [is_set(bank.switch), is_least('dice', low - 14), is_most('dice', low + 15), has(PROWLER, here)], order(PROWLER, here, 'move', bank.spots[part - 1]))
    for place in banks + relays:
        is_bank = place in banks; own = has(PROWLER, place.zone)
        for index, relay in enumerate(find_near(place.centre, relays, 4)):
            add_trigger(PLAYERS, mind + [is_just('phase', HUNTING), is_set(place.switch), is_clear(relay.switch), is_least('dice', index * DARING + 1), is_most('dice', index * DARING + DARING), own,
                                         *[sees(kind, relay.zone, 0, 'at-most') for kind in (WARDEN, WORKING)]], order(PROWLER, place.zone, 'move', relay.name))
        if is_bank: add_trigger(PLAYERS, mind + [is_clear(place.switch), own], put('must', 1))
        for kind, range_ in ((WARDEN, place.core if is_bank else place.wide), (WORKING, place.zone)): add_trigger(PLAYERS, mind + [is_just('must', 0), own, sees(kind, range_)], put('must', 1))
        if not is_bank: add_trigger(PLAYERS, mind + [is_just('must', 0), is_clear(place.switch), own], order(PROWLER, place.zone, 'move', place.name))
        shelters = find_near(place.centre, banks + relays, 7, 6)
        for index, shelter in enumerate(shelters):
            chance = [is_most('dice', 40)] if index % 2 == 0 else []; spot = shelter.spots[(place.number + index) % len(shelter.spots)]
            add_trigger(PLAYERS, mind + [is_just('must', 1), is_set(shelter.switch), *chance, own, sees(WARDEN, shelter.zone, 0, 'at-most')], order(PROWLER, place.zone, 'move', spot), put('must', 0))
        add_trigger(PLAYERS, mind + [is_just('must', 1)], put('must', 0))

def add_computer_seeker():
    """Goes from place to place, clears the smog there with the Scrubber, answers the alarm of an Observatory near it and hunts what it sees."""
    mind = [is_set('think'), is_set('seeker'), is_just('phase', HUNTING)]; places = banks + relays
    add_trigger(PLAYERS, [is_set('think'), is_just('phase', HIDING)], put('goal', 0), put('state', 0), put('patience', 0))
    add_trigger(PLAYERS, mind + [is_least('patience', 1)], take('patience', 1))
    add_trigger(PLAYERS, mind + [is_just('state', 1), is_just('patience', 0)], put('state', 0)); add_trigger(PLAYERS, mind + [is_just('state', 3), is_just('patience', 0)], put('state', 0))
    add_trigger(PLAYERS, mind + [is_just('state', 2), is_just('patience', 0)], order(WORKING, None, 'pack', 'depot'), put('state', 3), put('patience', 2))
    for relay in relays:
        add_trigger(PLAYERS, mind + [is_set(relay.name + '-alarm'), has(WARDEN, relay.reach)], order(WARDEN, relay.reach, 'attack-move', relay.name),
                    order(WORKING, None, 'pack', 'depot'), put('goal', relay.number), put('state', 1), put('patience', 9))
    add_trigger(PLAYERS, mind + [is_just('state', 0)], roll('goal', 1, len(places) + GUARD * len(relays)))
    for _ in range(GUARD): add_trigger(PLAYERS, mind + [is_just('state', 0), is_least('goal', len(places) + 1)], take('goal', len(relays)))
    for place in places:
        smoky = [is_set(place.switch)] if place in banks else []
        add_trigger(PLAYERS, mind + [is_just('state', 0), is_just('goal', place.number), *smoky, has(None, place.reach)], order(WARDEN, None, 'attack-move', place.name), put('state', 1), put('patience', 12))
        add_trigger(PLAYERS, mind + [is_just('state', 1), is_just('goal', place.number), has(SCRUBBER, place.core), is_set(place.switch)], order(SCRUBBER, None, 'deploy', place.name), put('state', 2), put('patience', 5))
        add_trigger(PLAYERS, mind + [is_just('state', 1), is_just('goal', place.number), has(SCRUBBER, place.core)], put('state', 3), put('patience', 2))
        add_trigger(PLAYERS, mind + [is_just('state', 1), is_just('goal', place.number), has(SCRUBBER)], order(SCRUBBER, None, 'move', place.name))
        add_trigger(PLAYERS, mind + [has(WARDEN, place.wide), sees(PROWLER, place.zone)], order(WARDEN, place.wide, 'attack-move', place.name))
    add_trigger(PLAYERS, [is_set('think')], put('think', 0))


# ---- the texts

def make_texts():
    texts = {}
    texts['about'] = ('Hide and seek for two crews. Prowlers shut Observatories from the smog, Wardens and Scrubbers hunt them. Five rounds, and the sides swap every round.',
                      '두 조의 숨바꼭질. 프라울러는 스모그에 숨어 옵저버토리를 닫고, 워든과 스크러버는 프라울러를 찾습니다. 다섯 라운드 동안 매번 역할이 바뀝니다.')
    texts['north-crew'] = ('North Crew', '북쪽 조'); texts['south-crew'] = ('South Crew', '남쪽 조'); texts['district'] = ('The District', '구역')
    score = ('Round {round} of {rounds}\nNorth {north} : {south} South', '라운드 {round} / {rounds}\n북쪽 {north} : {south} 남쪽')
    count = ('Shut {out} of %d\nProwlers left {left}\nYour points {points}' % NEEDED, '닫힌 곳 {out} / %d\n남은 프라울러 {left}\n내 점수 {points}' % NEEDED)
    for number, crew in enumerate((('North Crew', '북쪽 조'), ('South Crew', '남쪽 조')), 1):
        texts['hider-%d' % number] = ('%s: you hide\n%s\n\n%s\n\nTo shut an open Observatory, keep a Prowler beside it for %d seconds.\n\nObservatory: %d points\nScrubber: 1 point\nRound: %d points' % (crew[0], score[0], count[0], HOLD // 20, SHUT_POINTS, WIN_POINTS),
                                      '%s: 숨는 쪽\n%s\n\n%s\n\n열린 옵저버토리 곁에 프라울러를 %d초 두면 닫힙니다.\n\n옵저버토리: %d점\n스크러버: 1점\n라운드: %d점' % (crew[1], score[1], count[1], HOLD // 20, SHUT_POINTS, WIN_POINTS))
        texts['seeker-%d' % number] = ('%s: you hunt\n%s\n\n%s\n\nShoot the Prowlers, or guard the Observatories until time is up.\n\nProwler: 1 point\nRound: %d points' % (crew[0], score[0], count[0], WIN_POINTS),
                                       '%s: 찾는 쪽\n%s\n\n%s\n\n프라울러를 모두 잡거나 시간이 다 될 때까지 옵저버토리를 지키세요.\n\n프라울러: 1점\n라운드: %d점' % (crew[1], score[1], count[1], WIN_POINTS))
    texts['brief-hider'] = ('You hide. Smog hides your Prowlers. Shut %d Observatories before time is up. In the open you can be shot.' % NEEDED,
                            '숨는 쪽입니다. 스모그 속 프라울러는 보이지 않습니다. 시간 안에 옵저버토리 %d개를 닫으세요. 스모그 밖에서는 총에 맞습니다.' % NEEDED)
    texts['brief-seeker'] = ('You hunt. Wait at the depot until the hiding time ends. Wardens see only 4 cells in smog. A Scrubber clears it.',
                             '찾는 쪽입니다. 숨는 시간이 끝날 때까지 차고에서 기다리세요. 워든은 스모그 속에서 4칸만 봅니다. 스크러버는 스모그를 걷어냅니다.')
    texts['hide-time'] = ('Hiding', '숨는 시간'); texts['hunt-time'] = ('Hunt', '찾는 시간'); texts['hunt-starts'] = ('The hunt starts. The Observatories can be shut in %d seconds.' % OPENING, '찾기 시작합니다. 옵저버토리는 %d초 뒤부터 닫을 수 있습니다.' % OPENING); texts['open'] = ('The Observatories can be shut now.', '이제 옵저버토리를 닫을 수 있습니다.')
    texts['wait'] = ('Wait at the depot until the hiding time ends.', '숨는 시간이 끝날 때까지 차고에서 기다리세요.')
    texts['shift'] = ('The smog shifts in %d seconds. Green ground fills, amber ground clears.' % NOTICE, '%d초 뒤 스모그가 옮겨 갑니다. 초록 바닥은 차고 노란 바닥은 걷힙니다.' % NOTICE)
    texts['caught'] = ('A Prowler is caught.', '프라울러가 잡혔습니다.'); texts['returned'] = ('A new Prowler is here for you.', '새 프라울러가 왔습니다.')
    texts['clearing'] = ('A Scrubber is clearing smog. Stay beside it for %d seconds to break it.' % (JAM // 20), '스크러버가 스모그를 걷고 있습니다. 곁에 %d초 있으면 고장 납니다.' % (JAM // 20))
    texts['jamming'] = ('A Prowler is at a Scrubber.', '프라울러가 스크러버 곁에 있습니다.')
    texts['jammed'] = ('A Scrubber is broken. The next one comes in %d seconds.' % REPAIR, '스크러버가 고장 났습니다. %d초 뒤에 새로 옵니다.' % REPAIR); texts['repaired'] = ('Your new Scrubber is at the depot.', '새 스크러버가 차고에 왔습니다.')
    texts['near'] = ('A seeker is in the smog with you.', '찾는 쪽이 같은 스모그 안에 있습니다.')
    texts['end-out'] = ('%d Observatories are shut. The hiders win the round.' % NEEDED, '옵저버토리 %d개가 닫혔습니다. 숨는 쪽이 라운드를 이겼습니다.' % NEEDED)
    texts['end-all-caught'] = ('Every Prowler is caught. The seekers win the round.', '프라울러가 모두 잡혔습니다. 찾는 쪽이 라운드를 이겼습니다.')
    texts['end-time'] = ('Time is up. The seekers win the round.', '시간이 다 됐습니다. 찾는 쪽이 라운드를 이겼습니다.')
    texts['tie'] = ('The score is tied. One more round decides.', '점수가 같습니다. 한 라운드를 더 합니다.')
    for name, crew in (('north', ('North Crew', '북쪽 조')), ('south', ('South Crew', '남쪽 조'))):
        texts['won-' + name] = ('%s wins.\nNorth {north} : {south} South\nYour points {points}' % crew[0], '%s 승리.\n북쪽 {north} : {south} 남쪽\n내 점수 {points}' % crew[1])
        texts['won-%s-message' % name] = ('%s wins the game.' % crew[0], '%s 승리입니다.' % crew[1])
    for relay, (english, korean, _) in zip(relays, BLOCKS.values()):
        texts[relay.name + '-alarm'] = ('A Prowler is at the Observatory: %s.' % english, '프라울러가 옵저버토리에 있습니다: %s.' % korean)
        texts[relay.name + '-start'] = ('Shutting the Observatory: %s.' % english, '옵저버토리를 닫는 중: %s.' % korean)
        texts[relay.name + '-shut'] = ('The Observatory is shut: %s.' % english, '옵저버토리가 닫혔습니다: %s.' % korean)
    return {key: {'en': english, 'ko': korean} for key, (english, korean) in texts.items()}


make_streets(); centres = [make_block(column, row, name, rows.split()) for (column, row), (name, _, rows) in BLOCKS.items()]; make_depot(); make_outskirts(); make_signs_of_age()
add_location('depot', (32, 32), 12)
for number, parts in enumerate(CORNERS, 1):
    add_location('corner-%d' % number, parts[0], 2); add_location('corner-%d-wide' % number, parts[0], 20)
    for part, centre in enumerate(parts, 1): add_location('corner-%d-%d' % (number, part), centre, 2)
banks = [Place(number, 'bank-%d' % number, centre, 11, 'bank-%d-smoky' % number) for number, centre in enumerate(BANKS, 1)]
relays = [Place(len(BANKS) + number, 'relay-%d' % number, centre, 9, 'relay-%d-shut' % number) for number, centre in enumerate(centres, 1)]
for place in banks + relays: add_location(place.name, place.centre, 1); add_variables('game', place.switch)
for add_rules in (add_start, add_thinking, add_computer_hider, add_computer_seeker, add_swap, add_end, add_smog, add_relays, add_scrubbers, add_warnings): add_rules()

source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
map_file = {'format': 'sc4j-map', 'version': 1, 'name': 'Smog Hunt', 'tileset': 'smogland', 'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': SIZE, 'rows': SIZE, 'walkDivisions': 4},
            'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in ground]}, 'neutralSlot': NEUTRAL,
            'startLocations': [{'slot': slot, 'x': (22 + slot % 3 * 10) * CELL, 'y': (16 + slot // 3 * 32) * CELL} for slot in PLAYERS] + [{'slot': CITY, 'x': 32 * CELL, 'y': 32 * CELL}],
            'units': units, 'resources': [], 'victory': 'none', 'locations': locations, 'triggers': triggers,
            'info': {'mode': 'custom', 'description': '@about', 'author': 'Fog of War Labs', 'economy': False}, 'texts': make_texts(),
            'forces': [{'name': '@north-crew', 'alliedVictory': True, 'sharedVision': True}, {'name': '@south-crew', 'alliedVictory': True, 'sharedVision': True},
                       {'name': '@district', 'alliedVictory': False, 'sharedVision': False}],
            'players': [{'slot': slot, 'controller': 'human-or-computer', 'faction': 'smogfront:seren', 'force': slot // 3 + 1, 'startResources': 0, 'startUnits': False} for slot in PLAYERS]
                       + [{'slot': CITY, 'controller': 'computer', 'faction': 'smogfront:seren', 'force': 3, 'name': '@district', 'startResources': 0, 'startUnits': False}],
            'variables': variables, 'counters': counters, 'decals': decals}
groundtiles.lay_tiles(map_file)
target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps', 'smog-hunt.json')
with open(target, 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=1, ensure_ascii=False) + '\n')
print('%s: %d triggers, %d locations, %d units' % (map_file['name'], len(triggers), len(locations), len(units)))
