# Makes the map file of the custom map The Long Seal: python assets/maps/long_seal.py [out.json]
# Default: src/main/resources/smogfront/maps/long-seal.json. The file is made from here only, so a change made to it by hand is lost.
#
# Places are in cells, x to the right and y down, as rectangles (left, top, width, height). Times are in ticks, 20 a second.
#
# A packed Crawler carries a pressure core from the City Lock in the north-west to the Far Lock in the south-west. The road runs east, west,
# east and west again through four strips of land; a relay lock closes each strip. The convoy drives from way to way (add_way): a way is a
# location with what happens when the core reaches it. It drives only while a unit of a person is in the location 'near', which follows it.
#
# The players: the persons in the slots 0 to 3; the Convoy, which owns the core; the Trackers, who go for the core and run every trigger that
# belongs to nobody else; the Lurkers, who lie in the smog banks until a bank wakes and then belong to the Trackers; the neutral player, who
# owns locks and ruins. What depends on the number of persons is made by a trigger of the persons, so that each of them brings his share and an
# open slot brings none.
#
# A smog bank (add_bank) has a state in a variable of its name: 0 empty, 1 asleep, 2 a unit walked in, 3 a Scrubber cleared the smog at its
# edge, 4 awake after that, 5 awake after somebody walked in. An ambush laid bare loses a part of its health and its cover; one that is not calls a
# pack.
#
# The numbers come from content.json: the Crawler drives 2.6 cells a second, here PACE percent of it, Bulwarks 2.6, Wardens 3.5, Scrubbers 3.1;
# a deployed Scrubber clears 7 cells; Prowlers see and attack what comes within 7 cells. scenario/EscortScenarios plays the map.
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

SIZE = 128; CELL = 32; PERSONS = [0, 1, 2, 3]; CONVOY = 4; TRACKERS = 5; LURKERS = 6; NEUTRAL = 7; ESCORT = {'type': 'force', 'force': 1}
CORE, WARDEN, BULWARK, SCRUBBER, WORKING, PROCTOR = ('smogfront:' + name for name in ('crawler-packed', 'warden', 'bulwark', 'scrubber', 'scrubber-deployed', 'proctor'))
PROWLER, HARPOONER, ASHHORN, MOTH, DEN = ('smogfront:' + name for name in ('prowler', 'harpooner', 'ashhorn', 'moth', 'den'))
GATE = 'smogfront:redoubt-locked'; GYRO = 'smogfront:gyro'
PACE = 45                # the speed of the core in percent
NEAR = 7                 # how far an escort may be from the core, in cells
HOLD = 260               # how long the core stands before a smog bank, for a Scrubber to get to the edge
SPARE = 240              # how long a person waits for a new Scrubber, in ticks
STEP = 5                 # the steps the health of the core is counted in, in percent
BARE_HEALTH = 50         # the health an ambush laid bare keeps, in percent
BARE_SMOG = 110          # the smog density at the check of a bank under which its ambush is laid bare
FULL = 255
ALERT = 'smogfront:abilities/rouse'; HORN = 'smogfront:mechanisms/stack-start'; LOCK = 'smogfront:mechanisms/lockdown-out'; GOOD = 'smogfront:mechanisms/stance-set'
CLEAR = 'smogfront:mechanisms/scrubber-on'; REPAIR = 'smogfront:mechanisms/repair'; BLAST = 'smogfront:combat/building-death'

ground = [['~'] * SIZE for _ in range(SIZE)]; smog = [[0] * SIZE for _ in range(SIZE)]; road = [[False] * SIZE for _ in range(SIZE)]
locations = []; triggers = []; variables = []; units = []; decals = []; texts = {}; ways = {}; banks = {}
noise = random.Random(7)


# ---- the land

def wobble(x, y): return math.sin(x * 0.42 + y * 0.17) + math.sin(y * 0.51 - x * 0.23 + 1.3) + 0.8 * math.sin((x + y) * 0.13 + 0.7)

def find_distance(x, y, line):
    """The distance of a place to a line of points."""
    best = 1e9
    for (ax, ay), (bx, by) in zip(line, line[1:]):
        length = (bx - ax) ** 2 + (by - ay) ** 2; share = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / length)) if length else 0.0
        best = min(best, math.hypot(x - ax - share * (bx - ax), y - ay - share * (by - ay)))
    return best

def lay_land(line, reach, codes):
    """Lays open land along a line, as wide as the reach and a ragged edge, with its grounds in patches."""
    for y in range(SIZE):
        for x in range(SIZE):
            if 2 <= x < SIZE - 2 and 2 <= y < SIZE - 2 and find_distance(x + 0.5, y + 0.5, line) < reach + 0.55 * wobble(x, y):
                ground[y][x] = codes[int(max(0.0, min(0.999, (wobble(x * 0.8 + 40, y * 0.8) + 2.8) / 5.6)) * len(codes))]

def lay_road(line, broken=0.0):
    """Lays the plated road along a line; a share of it is broken up."""
    for y in range(SIZE):
        for x in range(SIZE):
            if find_distance(x + 0.5, y + 0.5, line) < 2.6:
                road[y][x] = True
                if ground[y][x] == '~' or noise.random() >= broken: ground[y][x] = 'p'

def lay(rect, code):
    left, top, width, height = rect
    for y in range(top, top + height):
        for x in range(left, left + width): ground[y][x] = code

def add_smog(rect, level):
    """Fills a rectangle with standing smog that thins at a ragged edge."""
    left, top, width, height = rect
    for y in range(max(0, top - 2), min(SIZE, top + height + 2)):
        for x in range(max(0, left - 2), min(SIZE, left + width + 2)):
            inside = min(x - left, left + width - 1 - x, y - top, top + height - 1 - y) + 0.5 * wobble(x * 1.7, y * 1.7)
            smog[y][x] = max(smog[y][x], level if inside >= 0 else 5 if inside >= -1 and level > 5 else 3 if inside >= -2 else 0)

def add_prop(kind, x, y, slot=NEUTRAL): units.append({'type': 'smogfront:' + kind, 'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)})
def add_decal(picture, x, y, scale=1.0): decals.append({'picture': 'decals/' + picture, 'x': round(x * CELL), 'y': round(y * CELL), 'scale': round(scale * 100)})


# ---- locations, variables, texts and triggers

def add_location(name, rect):
    left, top, width, height = rect
    locations.append({'name': name, 'left': round(left * CELL), 'top': round(top * CELL), 'right': round((left + width) * CELL), 'bottom': round((top + height) * CELL)})
    return name

def add_spot(name, x, y, size=2): return add_location(name, (x - size / 2, y - size / 2, size, size))
def add_number(name, start=0, scope='game'): variables.append({'name': name, 'scope': scope, 'value': start}); return name
def add_switch(name): variables.append({'name': name, 'scope': 'game', 'value': 0}); return name
def add_text(key, english, korean): texts[key] = {'en': english, 'ko': korean}; return '@' + key

def add_trigger(players, conditions, actions, repeating=False, comment=None):
    trigger = {'players': players}
    if repeating: trigger['repeating'] = True
    trigger['conditions'] = conditions; trigger['actions'] = ([{'type': 'comment', 'text': comment}] if comment else []) + actions; triggers.append(trigger)

def is_set(variable, state='set'): return {'type': 'switch', 'variable': variable, 'state': state}
def is_value(variable, amount, comparison='exactly'): return {'type': 'variable', 'variable': variable, 'comparison': comparison, 'amount': amount}
def is_timer(timer): return {'type': 'timer', 'timer': timer, 'comparison': 'at-most', 'amount': 0}
def has_units(player, location=None, kind=None, comparison='at-least', amount=1):
    condition = {'type': 'unit-count', 'player': player}
    if kind: condition['unitType'] = kind
    if location: condition['location'] = location
    condition.update(comparison=comparison, amount=amount); return condition
def has_core(location): return has_units(CONVOY, location, CORE)
def has_health(comparison, percent): return {'type': 'unit-health', 'unit': 'core', 'comparison': comparison, 'amount': percent}

def wait(ticks): return {'type': 'wait', 'amount': ticks}
def set_value(variable, amount, operation='set'): return {'type': 'set-variable', 'variable': variable, 'operation': operation, 'amount': int(amount)}
def set_timer(timer, ticks): return {'type': 'set-timer', 'timer': timer, 'amount': ticks}
def say(text, players=ESCORT): return {'type': 'display-message', 'player': players, 'text': text}
def tell(text, portrait=CORE, duration=120): return {'type': 'transmission', 'player': ESCORT, 'portrait': portrait, 'text': text, 'duration': duration, 'wait': False}
def play(sound, players=ESCORT): return {'type': 'play-sound', 'player': players, 'sound': sound}
def ping(location, players=ESCORT): return {'type': 'minimap-ping', 'player': players, 'location': location}
def mark(location, kind, duration): return {'type': 'mark-ground', 'location': location, 'mark': kind, 'duration': duration, 'player': ESCORT}
def show(location, effect, sound=None):
    action = {'type': 'show-effect', 'location': location, 'effect': effect, 'player': ESCORT}
    if sound: action['sound'] = sound
    return action
def set_goal(text): return {'type': 'objectives', 'player': ESCORT, 'text': text}
def make(player, kind, location, amount): return {'type': 'create-units', 'player': player, 'unitType': kind, 'location': location, 'amount': amount}
def remove(player, location=None, kind=None):
    action = {'type': 'remove-units', 'player': player}
    if kind: action['unitType'] = kind
    if location: action['location'] = location
    action['amount'] = -1; return action
def order(player, name, destination, location=None, kind=None):
    action = {'type': 'order-units', 'player': player}
    if kind: action['unitType'] = kind
    if location: action['location'] = location
    action.update(order='smogfront:' + name, destination=destination); return action
def attack_core(location): return order(TRACKERS, 'attack-move', 'core-spot', location)
def set_smog(location, density): return {'type': 'set-smog', 'location': location, 'amount': density}


# ---- the parts of the road

def add_way(name, x, y, following, actions=(), stop=None):
    """A place the core drives to, the way that follows and what happens there. With a stop the core stands there until something drives it on,
    or as many ticks as the stop says."""
    number = ways.setdefault(name, len(ways) + 1); next_number = ways.setdefault(following, len(ways) + 1) if following else number
    add_spot('way-' + name, x, y, 5)
    add_trigger([TRACKERS], [is_value('way', number), is_set('rolling'), is_set('turn')], [set_value('turn', 0), order(CONVOY, 'move', 'way-' + name)], True)
    halt = [set_value('driving', 0)] if stop is not None else []
    go = [wait(stop), set_value('driving', 1)] if stop else []
    add_trigger([TRACKERS], [is_value('way', number), has_core('way-' + name)], [set_value('way', next_number), set_value('turn', 1)] + halt + list(actions) + go)

def add_bank(name, rect, direction, middle, spots, base, share, title, pack=3):
    """A smog bank over the road: which way the core comes in (1 east, -1 west), the middle of the road at its near and its far end, the places
    of the ambush, how many of what the Lurkers always have and how many each person adds, as (kind, spot, amount), and how large the pack is that
    an ambush calls when nobody laid it bare."""
    left, top, width, height = rect; near = left if direction > 0 else left + width; near_y, far_y = middle; add_smog(rect, 9)
    region = add_location('bank-' + name, (left - 1, top - 1, width + 2, height + 2))
    inner = add_location('inside-' + name, (left + 5 if direction > 0 else left - 1, top, width - 4, height))
    edge = add_spot('edge-' + name, near - direction * 1.5, near_y, 4); check = add_spot('check-' + name, near + direction * 3.5, near_y, 1)
    places = [add_spot('ambush-%s-%d' % (name, index), x, y) for index, (x, y) in enumerate(spots, 1)]; state = add_number('bank-' + name)
    english, korean = title; banks[name] = dict(state=state, edge=edge, region=region)
    warned = add_text('ahead-' + name, english + ' ahead. Deploy a Scrubber on the marked ground.', korean + ' 접근. 표시된 곳에 스크러버를 전개하세요.')
    add_trigger([TRACKERS], [is_value(state, 1)], [make(LURKERS, kind, places[spot], amount) for kind, spot, amount in base])
    add_trigger(PERSONS, [is_value(state, 1)], [make(LURKERS, kind, places[spot], amount) for kind, spot, amount in share])
    add_trigger(PERSONS, [is_value(state, 1), has_units('current', inner)], [set_value(state, 2)])
    add_trigger([TRACKERS], [is_value(state, 1), has_core(inner)], [set_value(state, 2)])
    add_trigger([TRACKERS], [is_value(state, 1), {'type': 'smog-level', 'location': check, 'comparison': 'at-most', 'amount': BARE_SMOG}], [set_value(state, 3)])
    give = [{'type': 'give-units', 'player': LURKERS, 'location': region, 'targetPlayer': TRACKERS, 'amount': -1}, attack_core(region), ping(region)]
    add_trigger([TRACKERS], [is_value(state, 2)], give + [set_value(state, 5), mark(region, 'danger', 30), play(ALERT), say('@ambush')])
    if pack:
        for players, amount in ((PERSONS, 1), ([TRACKERS], pack)):
            add_trigger(players, [is_value(state, 5)], [wait(60), make(TRACKERS, PROWLER, places[0], amount), make(TRACKERS, PROWLER, places[1], amount), attack_core(region)])
    add_trigger([TRACKERS], [is_value(state, 3)], [{'type': 'modify-units', 'player': LURKERS, 'location': region, 'property': 'health', 'amount': BARE_HEALTH}, set_smog(region, 60)]
                + give + [set_value(state, 4), play(CLEAR), say('@bare'), set_value('bared', 1, 'add')])
    return [ping(edge), mark(edge, 'safe', 200), play(HORN), say(warned)]

def lay_bank(name): return set_value('bank-' + name, 1)

def add_relay(number, x, y, gate, title, goal, opening, first, delay=500, camp=(0, -3)):
    """A lock where the convoy rests: its place, the row of its gate (left, top, count of posts, across x or y), its name, the objective of the
    stretch behind it, what opens with it and when the first raid of the stretch comes. Returns the actions of the arrival."""
    english, korean = title; left, top, count, across = gate; relay = add_location('relay-%d' % number, (x - 8, y - 8, 16, 16)); add_spot('camp-%d' % number, x + camp[0], y + camp[1], 3)
    door = add_location('gate-%d' % number, (left - 0.5, top - 0.5, 2 * count + 1 if across else 3, 3 if across else 2 * count + 1))
    for index in range(count): add_prop('redoubt-locked', left + 1 + (2 * index if across else 0), top + 1 + (0 if across else 2 * index))
    english_rest, korean_rest = ('The convoy rests. The core is repaired.', '호송대가 쉽니다. 코어를 수리합니다.') if number > 1 else ('Get ready. The road is long.', '준비하세요. 길이 멉니다.')
    rest = add_text('rest-%d' % number, english + '\n' + english_rest + '\nEnemies down {kills}', korean + '\n' + korean_rest + '\n쓰러뜨린 적 {kills}')
    add_trigger([TRACKERS], [is_value('relay', number), is_timer(0)],
                [set_value('relay', 0), {'type': 'hide-countdown'}, remove(NEUTRAL, door, GATE), show(door, 'dust', LOCK), set_value('tier', 0), set_value('loss', 0), set_value('raids', 0),
                 set_value('stretch', number), set_timer(1, first), set_goal(goal)] + opening + [set_value('driving', 1)])
    return [set_value('stretch', 0), set_value('relay', number), set_value('people', 0), set_timer(0, delay), {'type': 'show-countdown', 'timer': 0, 'label': '@opens'}, set_goal(rest),
            remove(LURKERS), order(TRACKERS, 'move', 'gone'), play(GOOD), ping(relay)]

def add_reinforcements(number, best, good, poor, bonus=()):
    """What each person gets at a relay, by how much of the core the last stretch cost."""
    camp = 'camp-%d' % number; heal = {'type': 'modify-units', 'player': 'current', 'location': 'relay-%d' % number, 'property': 'health', 'amount': 100}
    add_trigger(PERSONS, [is_value('relay', number)], [set_value('people', 1, 'add'), wait(40), heal, wait(360), heal])
    add_trigger(PERSONS, [is_value('relay', number), has_units('current', comparison='at-most', amount=0)], [make('current', WARDEN, camp, 3), make('current', BULWARK, camp, 1), say('@fresh', 'current')])
    add_trigger(PERSONS, [is_value('relay', number), has_units('current', None, SCRUBBER, 'at-most', 0), has_units('current', None, WORKING, 'at-most', 0)], [wait(20), make('current', SCRUBBER, camp, 1)])
    for people, group in ((1, ((WARDEN, 2), (BULWARK, 1))), (2, ((WARDEN, 1), (BULWARK, 1))), (3, ((WARDEN, 1),)), (4, ((WARDEN, 1),))):
        add_trigger(PERSONS, [is_value('relay', number), is_value('people', people), is_value('tier', 1, 'at-least')], [wait(60)] + [make('current', kind, camp, amount) for kind, amount in group])
    for tier, group in ((3, best), (2, good), (1, poor)):
        add_trigger(PERSONS, [is_value('relay', number), is_value('tier', tier)], [wait(30)] + [make('current', kind, camp, amount) for kind, amount in group + tuple(bonus)])

def add_patrol(name, x, y):
    """A lost patrol on a short road: every person gets a part of it when the core comes by."""
    found = add_number('patrol-' + name); spot = add_spot('patrol-' + name, x, y, 3)
    add_trigger(PERSONS, [is_value(found, 1)], [make('current', WARDEN, spot, 2), make('current', BULWARK, spot, 1)])
    return [set_value(found, 1), ping(spot), play(GOOD), say('@patrol')]

SIDES = {'rear-2': 'rear', 'rear-3': 'rear', 'rear-4': 'rear', 'north': 'north', 'south': 'south', 'east': 'east'}

def add_raid(stretch, number, base, share, last=False):
    """A raid on the core: which stretch, which raid of it, and the places and kinds of its units, as (kind, spot, amount)."""
    code = stretch * 10 + number; places = sorted({spot for _, spot, _ in base + share}); air = all(kind == MOTH for kind, _, _ in base + share)
    add_trigger(PERSONS, [is_value('raid', code)], [make(TRACKERS, kind, spot, amount) for kind, spot, amount in share] + [attack_core(spot) for spot in places], True)
    add_trigger([TRACKERS], [is_value('raid', code)], [make(TRACKERS, kind, spot, amount) for kind, spot, amount in base] + [attack_core(spot) for spot in places]
                + [ping(places[0]), play(ALERT), say('@' + SIDES.get(places[0], 'flight' if air else 'raid'))], True)

def add_raid_end():
    """The order of a raid lasts one pass of the triggers. What gives the order stands behind this trigger, what obeys it before."""
    add_trigger([TRACKERS], [is_value('raid', 1, 'at-least')], [set_value('raid', 0)], True)

def add_raid_timer(stretch, interval, count):
    """The raids of a stretch come one after the other at an interval, the last one again and again."""
    for number in range(1, count + 1):
        add_trigger([TRACKERS], [is_value('stretch', stretch), is_timer(1), is_value('raids', number - 1, 'exactly' if number < count else 'at-least')],
                    [set_timer(1, interval), set_value('raids', number), set_value('raid', stretch * 10 + number)], True)


# ---- the rules of the convoy

def add_convoy_rules():
    """The core drives while an escort is near and nothing holds it."""
    for name in ('way', 'escort', 'loss', 'repair', 'people', 'relay', 'tier', 'stretch', 'raid', 'raids', 'fork', 'bared'): add_number(name)
    add_number('health', 100); add_number('kills', 0, 'player')
    for name in ('driving', 'rolling', 'turn', 'alone', 'hurt', 'over'): add_switch(name)
    add_location('near', (4, 8, 2 * NEAR, 2 * NEAR)); add_location('core-spot', (10, 14, 2, 2))
    follow = [{'type': 'move-location', 'player': CONVOY, 'unitType': CORE, 'destination': name} for name in ('near', 'core-spot')]
    add_trigger([TRACKERS], [is_set('over', 'cleared')], follow, True, 'The locations near and core-spot follow the core.')
    add_trigger(PERSONS, [has_units('current', 'near')], [set_value('escort', 4)], True, 'A unit of a person near the core keeps it going.')
    add_trigger([TRACKERS], [is_value('escort', 1, 'at-least')], [set_value('escort', 1, 'subtract')], True)
    add_trigger([TRACKERS], [has_units(slot, comparison='at-most', amount=0) for slot in PERSONS] + [is_set('alone', 'cleared'), is_value('stretch', 1, 'at-least')],
                [set_value('alone', 1), tell('@alone'), play(ALERT)], True, 'Without any escort left the driver goes on alone.')
    for slot in PERSONS: add_trigger([TRACKERS], [is_set('alone'), has_units(slot)], [set_value('alone', 0)], True)
    add_trigger([TRACKERS], [is_set('alone')], [set_value('escort', 4)], True)
    add_trigger([TRACKERS], [is_set('driving'), is_set('rolling', 'cleared'), is_value('escort', 1, 'at-least')], [set_value('rolling', 1), set_value('turn', 1)], True)
    add_trigger([TRACKERS], [is_set('rolling'), is_value('escort', 0)], [set_value('rolling', 0), order(CONVOY, 'stop', 'core-spot')], True)
    add_trigger([TRACKERS], [is_set('rolling'), is_set('driving', 'cleared')], [set_value('rolling', 0), order(CONVOY, 'stop', 'core-spot')], True)
    add_trigger([TRACKERS], [is_set('driving'), is_value('escort', 0)], [say('@waits'), mark('near', 'warning', 40), wait(160)], True)
    add_trigger([TRACKERS], [has_units(TRACKERS), is_set('over', 'cleared')], [order(TRACKERS, 'attack-move', 'core-spot', None, kind) for kind in (PROWLER, HARPOONER, ASHHORN, MOTH)] + [wait(100)], True, 'The Trackers go where the core is.')
    add_trigger([TRACKERS], [is_set('rolling')], [wait(100), set_value('turn', 1)], True, 'The order is given again, should something have been in the way.')

def add_spare_scrubbers():
    """A person without a Scrubber gets one from the core after a while, so that every bank can be met prepared."""
    add_trigger(PERSONS, [is_value('stretch', 1, 'at-least'), has_units('current', None, SCRUBBER, 'at-most', 0), has_units('current', None, WORKING, 'at-most', 0), has_units('current')],
                [wait(SPARE), make('current', SCRUBBER, 'core-spot', 1), say('@spare', 'current'), wait(20)], True, 'The core carries spare Scrubbers.')

def add_core_health():
    """The health of the core in steps, for the panels, the reinforcements and the repair, and its end."""
    for percent in range(100, 0, -STEP):
        add_trigger([TRACKERS], [is_value('health', percent), has_health('at-most', percent - STEP)],
                    [set_value('health', percent - STEP), set_value('loss', STEP, 'add'), set_value('hurt', 1)], True)
    for percent in range(100 - STEP, 0, -STEP):
        add_trigger([TRACKERS], [is_value('health', percent), has_health('at-least', percent + STEP)], [set_value('health', percent + STEP)], True)
        add_trigger([TRACKERS], [is_value('health', percent), is_value('repair', 1, 'at-least'), is_value('relay', 1, 'at-least')],
                    [wait(20), {'type': 'modify-units', 'unit': 'core', 'property': 'health', 'amount': min(100, percent + STEP + 1)}, set_value('repair', 1, 'subtract'), play(REPAIR)], True)
    add_trigger([TRACKERS], [is_set('hurt')], [set_value('hurt', 0), ping('core-spot'), say('@hurt'), play(HORN), wait(240)], True)
    for percent, key in ((50, 'half'), (25, 'low')): add_trigger([TRACKERS], [is_value('health', percent, 'at-most'), is_value('health', 1, 'at-least')], [tell('@' + key), play(ALERT)])
    add_trigger([TRACKERS], [has_health('at-most', 0), is_set('over', 'cleared')],
                [set_value('over', 1), set_value('driving', 0), show('core-spot', 'explosion-large', BLAST), set_goal('@lost'), say('@lost-message'), wait(60), {'type': 'defeat', 'player': ESCORT}])

def add_tiers():
    for tier, comparison, loss in ((3, 'at-most', 10), (2, 'at-most', 30), (1, 'at-least', 0)):
        add_trigger([TRACKERS], [is_value('relay', 2, 'at-least'), is_value('people', 1, 'at-least'), is_value('tier', 0), is_value('loss', loss, comparison)], [set_value('tier', tier), wait(30), say('@tier-%d' % tier)], True)
    add_trigger([TRACKERS], [is_value('relay', 2, 'at-least')], [wait(100), remove(TRACKERS)], True)

def add_fork(number, name, x, y, plates, choices):
    """A fork: the core waits until a person moves a unit to the sign of a road. A choice is a way with what happens when it is taken."""
    signs = [add_spot('sign-%d-%d' % (number, index), sign_x, sign_y, 4) for index, (sign_x, sign_y) in enumerate(plates, 1)]
    for index, (sign, (following, actions)) in enumerate(zip(signs, choices), 1):
        ways.setdefault(following, len(ways) + 1)
        add_trigger(PERSONS, [is_value('fork', number), has_units('current', sign)], [set_value('fork', number * 10 + index)])
        add_trigger([TRACKERS], [is_value('fork', number * 10 + index)], [set_value('fork', 0), set_value('way', ways[following]), set_value('turn', 1), play(GOOD)] + actions + [set_value('driving', 1)])
    add_trigger([TRACKERS], [is_value('fork', number)], [mark(sign, 'safe', 40) for sign in signs] + [wait(40)], True)
    add_trigger([TRACKERS], [is_value('fork', number), is_timer(2)], [set_timer(2, 500), say('@fork-%d' % number)] + [ping(sign) for sign in signs], True)
    add_trigger([TRACKERS], [is_value('fork', number), is_set('alone')], [set_value('fork', number * 10 + 2)])
    return [set_value('fork', number), set_timer(2, 500), say('@fork-%d' % number), set_goal('@goal-fork'), play(HORN)] + [ping(sign) for sign in signs]


# ---- the road

GATE_ROAD = [(9, 14), (22, 12), (36, 17), (48, 17), (62, 13), (76, 13), (90, 17), (104, 16), (113, 20), (116, 28), (116, 38), (108, 43)]
SUMP = [(108, 43), (100, 41), (84, 40), (66, 42), (48, 40), (34, 42), (22, 43), (13, 47)]
DIKE = [(108, 43), (103, 52), (92, 59), (74, 58), (56, 61), (42, 58), (32, 52), (28, 44), (22, 43)]
HARPOON_ROW = [(13, 47), (12, 54), (12, 64), (18, 75), (30, 79), (46, 77), (60, 80), (76, 78), (92, 77), (106, 80), (114, 85), (116, 93)]
CUT = [(116, 93), (116, 102), (108, 106), (96, 106), (88, 107)]
GLASSWORKS = [(88, 107), (78, 103), (64, 104), (52, 104), (44, 109), (36, 111)]
ASH_ROAD = [(88, 107), (82, 116), (70, 119), (56, 118), (46, 114), (36, 111)]
FAR_LOCK = [(36, 111), (26, 111), (16, 110), (4, 110)]

def make_land():
    """The four strips of land with the road on them, the plazas of the locks and the sludge between them."""
    lay_land(GATE_ROAD[:9], 9, 'pp.r.h'); lay_land(GATE_ROAD[8:], 6.5, '.rh.'); lay_land(SUMP, 6.2, 'mr.m'); lay_land(DIKE, 6, '..r.'); lay_land(HARPOON_ROW[:4], 6.5, 'r.m'); lay_land(HARPOON_ROW[3:11], 8.5, 'hr.rh')
    lay_land(HARPOON_ROW[10:], 6.5, 'rh.'); lay_land(CUT, 6, 'mhr'); lay_land(GLASSWORKS, 6, 'hhpr'); lay_land(ASH_ROAD, 5.6, 'm.m'); lay_land([(36, 111), (30, 111)], 6, 'm.r'); lay_land([(20, 104), (20, 116)], 11.5, 'm.rh')
    lay_land([(18, 110), (4, 110)], 6, 'p.')
    for line, broken in ((GATE_ROAD, 0), (SUMP, 0.25), (DIKE, 0.05), (HARPOON_ROW, 0.1), (CUT, 0.1), (GLASSWORKS, 0.2), (ASH_ROAD, 0.3), (FAR_LOCK, 0.1)): lay_road(line, broken)
    for x, y in ((9, 14), (116, 27), (12, 52), (116, 92), (38, 111)):
        for row in range(y - 5, y + 6):
            for column in range(x - 5, x + 6):
                if 2 <= column < SIZE - 2: ground[row][column] = 'p'

def make_neck(left, top, width, height, across):
    """Narrows the land beside a gate to the gate's posts, by sludge on both sides."""
    if across: lay((max(0, left - 6), top - 1, 6, height + 2), '~'); lay((left + width, top - 1, min(6, SIZE - left - width), height + 2), '~')
    else: lay((left - 1, top - 6, width + 2, 6), '~'); lay((left - 1, top + height, width + 2, 6), '~')
    lay((left, top, width, height), 'p')

def make_road():
    """Every way of the core from the City Lock to the Far Lock, with the banks, forks and locks on it."""
    for number, title in enumerate((('City Lock', '도시 수문'), ('Weir Lock', '둑 수문'), ('Rust Lock', '녹슨 수문'), ('Deep Lock', '깊은 수문'), ('Ash Lock', '재 수문')), 1): titles[number] = title
    panel = '\nKeep a unit near the core. It drives only with an escort.\nEnemies down {kills}', '\n코어 가까이에 유닛을 두세요. 호위가 있어야 움직입니다.\n쓰러뜨린 적 {kills}'
    def goal(key, english, korean): return add_text('goal-' + key, english + panel[0], korean + panel[1])

    first = [tell(add_text('leave-1', 'Gate Road. Smog banks hide ambushes. A Scrubber at the edge lays them bare.', '성문 길입니다. 스모그 안에 매복이 있습니다. 가장자리에서 스크러버를 전개하면 드러납니다.'), WARDEN, 160), lay_bank('weir'), lay_bank('yard')]
    second = [tell(add_text('leave-2', 'Weir Road. Moths hunt over the open road. Only Wardens hit them.', '둑 길입니다. 트인 길 위로 모스가 옵니다. 워든만 모스를 맞힙니다.'), WARDEN, 160)]
    third = [tell(add_text('leave-3', 'Harpoon Row. Harpooners slow the core. Watch the road behind us too.', '작살 거리입니다. 하푸너가 코어를 느리게 합니다. 뒤쪽 길도 살피세요.'), WARDEN, 160), lay_bank('row'), lay_bank('kiln')]
    fourth = [tell(add_text('leave-4', 'The Cut. They blocked the road. Tear the barricade down.', '절개로입니다. 길이 막혔습니다. 바리케이드를 부수세요.'), WARDEN, 160), lay_bank('cut')]
    fifth = [tell(add_text('leave-5', 'The Far Lock. It takes 90 seconds to open. Hold until then.', '먼 수문입니다. 열리는 데 90초가 걸립니다. 그때까지 버티세요.'), PROCTOR, 160)]
    start = add_relay(1, 9, 14, (17, 7, 6, False), titles[1], goal('1', 'Gate Road', '성문 길'), first, 1500, 400, (5, 1))
    weir = add_relay(2, 116, 27, (110, 34, 6, True), titles[2], goal('2', 'Weir Road', '둑 길'), second, 700)
    rust = add_relay(3, 12, 52, (6, 59, 6, True), titles[3], goal('3', 'Harpoon Row', '작살 거리'), third, 1200)
    deep = add_relay(4, 116, 92, (110, 99, 6, True), titles[4], goal('4', 'The Cut', '절개로'), fourth, 900)
    ash = add_relay(5, 38, 111, (29, 105, 6, False), titles[5], goal('5', 'The Far Lock', '먼 수문'), fifth, 12000)
    for gate in ((17, 7, 2, 12, False), (110, 34, 12, 2, True), (6, 59, 12, 2, True), (110, 99, 12, 2, True), (29, 105, 2, 12, False)): make_neck(*gate)

    ways['road-1'] = 1; add_spot('way-start', 11, 14)
    add_way('road-1', 25, 13, 'weir-hold')
    add_way('weir-hold', 40, 17, 'road-2', add_bank('weir', (46, 6, 16, 20), 1, (17, 13), [(56, 9), (57, 21), (60, 14)],
            [(PROWLER, 0, 2), (PROWLER, 1, 2)], [(PROWLER, 2, 1)], ('The Low Weir', '낮은 둑'), 0), HOLD)
    add_way('road-2', 68, 13, 'yard-hold')
    add_way('yard-hold', 80, 14, 'road-3', add_bank('yard', (86, 7, 17, 19), 1, (16, 16), [(96, 10), (97, 23), (101, 16)],
            [(PROWLER, 0, 3), (PROWLER, 1, 2), (HARPOONER, 2, 1)], [(PROWLER, 0, 1), (PROWLER, 1, 1)], ('The Soot Yard', '검댕 마당'), 1), HOLD)
    add_way('road-3', 107, 17, 'weir-lock'); add_way('weir-lock', 116, 27, 'fork-1', weir + [set_value('repair', 4)], 0)

    add_text('fork-1', 'Fork. Short road: the Sump, two smog banks and a lost patrol. Long road: the Dike, open to raids. Move a unit onto a marked sign.',
             '갈림길입니다. 짧은 길은 스모그가 짙고 길 잃은 정찰대가 있는 웅덩이길, 긴 길은 습격에 트인 둑길입니다. 표시된 곳에 유닛을 보내 고르세요.')
    short = [lay_bank('sump'), lay_bank('mire'), set_goal(goal('sump', 'The Sump', '웅덩이길'))]; long = [set_goal(goal('dike', 'The Dike', '둑길')), set_timer(1, 100)]
    add_way('fork-1', 108, 43, None, add_fork(1, 'fork-1', 108, 43, [(100, 41), (103, 53)], [('sump-hold', short), ('dike-1', long)]), 0)
    add_way('sump-hold', 97, 41, 'sump-1', add_bank('sump', (73, 33, 17, 15), -1, (40, 41), [(80, 36), (79, 46), (75, 41)],
            [(PROWLER, 0, 3), (PROWLER, 1, 3), (HARPOONER, 2, 2)], [(PROWLER, 0, 1), (PROWLER, 1, 1)], ('The Sump', '웅덩이')), HOLD)
    add_way('sump-1', 68, 42, 'mire-hold', add_patrol('sump', 66, 38))
    add_way('mire-hold', 66, 42, 'mire-1', add_bank('mire', (41, 33, 18, 15), -1, (41, 41), [(48, 36), (48, 46), (43, 41)],
            [(PROWLER, 0, 3), (PROWLER, 1, 3), (ASHHORN, 2, 1)], [(PROWLER, 0, 1), (PROWLER, 1, 1)], ('The Mire', '수렁')), HOLD)
    add_way('mire-1', 34, 42, 'join-1'); add_way('dike-1', 92, 59, 'dike-2'); add_way('dike-2', 74, 58, 'dike-3'); add_way('dike-3', 56, 61, 'dike-4'); add_way('dike-4', 40, 57, 'dike-5')
    add_way('dike-5', 30, 48, 'join-1'); add_way('join-1', 21, 43, 'rust-lock'); add_way('rust-lock', 12, 51, 'road-4', rust + [set_value('repair', 4)], 0)

    add_way('road-4', 13, 66, 'row-hold')
    add_way('row-hold', 29, 79, 'row-1', add_bank('row', (36, 69, 18, 18), 1, (78, 78), [(47, 71), (47, 85), (52, 78)],
            [(HARPOONER, 0, 2), (HARPOONER, 1, 2), (PROWLER, 2, 4)], [(HARPOONER, 0, 1), (PROWLER, 2, 2)], ('Harpoon Row', '작살 거리')), HOLD)
    add_way('row-1', 64, 80, 'kiln-hold', [set_value('raid', 39), set_timer(1, 1400), tell(add_text('behind', 'They come from behind.', '뒤에서 옵니다.'), WARDEN)])
    add_way('kiln-hold', 80, 78, 'row-2', add_bank('kiln', (87, 69, 17, 18), 1, (77, 79), [(98, 71), (98, 86), (101, 78)],
            [(HARPOONER, 0, 2), (PROWLER, 1, 3), (ASHHORN, 2, 1)], [(PROWLER, 1, 2)], ('The Old Kiln', '옛 가마')), HOLD)
    add_way('row-2', 108, 81, 'deep-lock'); add_way('deep-lock', 116, 92, 'cut-hold', deep + [set_value('repair', 4), say(add_text('proctor', 'A Proctor joins each of you. It can repair the core.', '프록터가 한 기씩 합류합니다. 프록터는 코어를 수리할 수 있습니다.'))], 0)

    blocked = [say(add_text('blocked', 'The road is blocked. Destroy the three Dens.', '길이 막혔습니다. 덴 세 채를 부수세요.')), set_value('cut', 1), ping('barricade')]; add_number('cut')
    add_location('barricade', (92, 98, 8, 17))
    add_way('cut-hold', 109, 106, 'fork-2', add_bank('cut', (90, 98, 13, 17), -1, (106, 106), [(94, 101), (94, 112), (92, 106)],
            [(HARPOONER, 0, 2), (HARPOONER, 1, 1), (PROWLER, 2, 2)], [(PROWLER, 1, 1), (PROWLER, 2, 1)], ('The Cut', '절개로')) + blocked, 0)
    for index, y in enumerate((102, 106, 110), 1): add_spot('den-%d' % index, 97.5, y, 2)
    add_trigger([TRACKERS], [is_value('bank-cut', 1)], [make(LURKERS, DEN, 'den-%d' % index, 1) for index in (1, 2, 3)])
    add_trigger([TRACKERS], [is_value('cut', 1), has_units(LURKERS, None, DEN, 'at-most', 0), has_units(TRACKERS, None, DEN, 'at-most', 0)],
                [set_value('cut', 0), set_value('driving', 1), play(GOOD), say(add_text('cleared', 'The road is clear.', '길이 열렸습니다.'))])
    add_trigger([TRACKERS], [is_value('cut', 1), is_set('alone')], [{'type': 'kill-units', 'player': player, 'unitType': DEN, 'amount': -1} for player in (LURKERS, TRACKERS)])
    add_text('fork-2', 'Fork. Short road: the Glassworks, thick smog and a lost patrol. Long road: the Ash Road, open to raids. Move a unit onto a marked sign.',
             '갈림길입니다. 짧은 길은 스모그가 짙고 길 잃은 정찰대가 있는 유리 공장, 긴 길은 습격에 트인 재의 길입니다. 표시된 곳에 유닛을 보내 고르세요.')
    short = [lay_bank('glass'), set_goal(goal('glass', 'The Glassworks', '유리 공장'))]; long = [set_goal(goal('ash', 'The Ash Road', '재의 길')), set_timer(1, 100)]
    add_way('fork-2', 88, 107, None, add_fork(2, 'fork-2', 88, 107, [(80, 103), (82, 116)], [('glass-hold', short), ('ash-1', long)]), 0)
    add_way('glass-hold', 79, 103, 'glass-1', add_bank('glass', (52, 96, 21, 16), -1, (104, 104), [(60, 98), (60, 109), (55, 104)],
            [(HARPOONER, 0, 3), (PROWLER, 1, 5), (ASHHORN, 2, 2)], [(HARPOONER, 0, 1), (PROWLER, 1, 2)], ('The Glassworks', '유리 공장')), HOLD)
    add_way('glass-1', 48, 106, 'ash-lock', add_patrol('glass', 49, 103)); add_way('ash-1', 72, 118, 'ash-2'); add_way('ash-2', 54, 118, 'ash-lock'); add_way('ash-lock', 38, 111, 'stand', ash + [set_value('repair', 4)], 0)

    add_way('stand', 17, 110, 'through', stand(), 0); add_way('through', 4.5, 110, None)
    add_trigger([TRACKERS], [has_core('way-through'), is_set('over', 'cleared')], [set_value('over', 1), set_goal('@won'), say('@won-message'), play(GOOD), {'type': 'hide-leaderboard'}, wait(40), {'type': 'victory', 'player': ESCORT}])
    return start

def stand():
    """The last stand: the Far Lock opens in 90 seconds, a wave comes every 12, and the smog closes in."""
    door = add_location('far-gate', (8, 103, 4, 15)); actions = [set_timer(0, 1800), {'type': 'show-countdown', 'timer': 0, 'label': '@far-opens'}, set_goal('@goal-stand'), say('@stand'), play(HORN), set_value('stand', 1)]; add_number('stand')
    for index in range(7): add_prop('redoubt-locked', 10, 104 + 2 * index)
    for name, rect in (('smog-north', (10, 91, 22, 8)), ('smog-south', (10, 121, 22, 6)), ('smog-close', (14, 99, 18, 5)), ('smog-low', (14, 116, 18, 5))): add_location(name, rect)
    waves = [set_smog('smog-north', FULL), set_smog('smog-south', FULL)]
    for wave in range(7): waves += [set_value('raid', 51 + wave), wait(240)] + ([set_smog('smog-close', 200), set_smog('smog-low', 200), say('@closing')] if wave == 2 else [])
    add_trigger([TRACKERS], [is_value('stand', 1)], waves)
    add_trigger([TRACKERS], [is_value('stand', 1), is_timer(0)], [set_value('stand', 2), {'type': 'hide-countdown'}, remove(NEUTRAL, door, GATE), show(door, 'dust', LOCK), say('@open'), set_goal('@goal-through'), set_value('driving', 1)])
    return actions

def add_all_raids():
    """The raids of every stretch, their places and how often they come."""
    for name, x, y in (('ahead', 113, 20), ('sky-west', 60, 50), ('sky-east', 122, 50), ('rear-3', 12, 64), ('rear-4', 116, 102), ('sky-4', 60, 124), ('rear-2', 108, 44), ('north', 20, 95), ('south', 20, 122), ('east', 33, 111), ('sky-5', 40, 98)): add_spot(name, x, y)
    add_raid(1, 1, [(PROWLER, 'ahead', 2)], [(PROWLER, 'ahead', 1)])
    add_raid(2, 1, [(MOTH, 'sky-east', 2)], [(MOTH, 'sky-west', 1)]); add_raid(2, 2, [(PROWLER, 'rear-2', 3)], [(PROWLER, 'rear-2', 2)])
    add_raid(2, 3, [(MOTH, 'sky-east', 4)], [(MOTH, 'sky-west', 1)])
    add_raid(3, 1, [(PROWLER, 'rear-3', 3)], [(PROWLER, 'rear-3', 1)]); add_raid(3, 9, [(PROWLER, 'rear-3', 4)], [(PROWLER, 'rear-3', 2)])
    add_raid(4, 1, [(PROWLER, 'rear-4', 2), (HARPOONER, 'rear-4', 1)], [(PROWLER, 'rear-4', 2)]); add_raid(4, 2, [(MOTH, 'sky-4', 3)], [(MOTH, 'sky-4', 2)])
    add_raid(4, 3, [(PROWLER, 'rear-4', 3), (ASHHORN, 'rear-4', 1)], [(PROWLER, 'rear-4', 1), (HARPOONER, 'rear-4', 1)])
    for wave, base, share in ((1, [(PROWLER, 'north', 5)], [(PROWLER, 'north', 2)]), (2, [(PROWLER, 'south', 4), (HARPOONER, 'south', 1)], [(HARPOONER, 'south', 1)]),
                              (3, [(MOTH, 'sky-5', 4)], [(MOTH, 'sky-5', 2)]), (4, [(PROWLER, 'east', 4), (ASHHORN, 'north', 1)], [(PROWLER, 'north', 2)]),
                              (5, [(HARPOONER, 'north', 3), (PROWLER, 'south', 4)], [(HARPOONER, 'north', 1), (PROWLER, 'south', 1)]), (6, [(MOTH, 'sky-5', 4), (PROWLER, 'east', 4)], [(MOTH, 'sky-5', 2), (PROWLER, 'east', 1)]),
                              (7, [(ASHHORN, 'south', 2), (ASHHORN, 'north', 2), (PROWLER, 'east', 3)], [(HARPOONER, 'north', 1), (PROWLER, 'south', 2)])):
        add_raid(5, wave, base, share)
    add_raid_end()
    for stretch, interval, count in ((1, 1200, 1), (2, 550, 3), (3, 1300, 1), (4, 800, 3)): add_raid_timer(stretch, interval, count)


# ---- the start, the escorts and the look

def add_start(actions):
    relations = [{'type': 'computer', 'player': slot, 'state': 'off'} for slot in (CONVOY, TRACKERS, LURKERS)]
    look = [make(CONVOY, GYRO, place['name'], 1) for place in locations if place['name'].startswith(('way-', 'relay-', 'bank-', 'sign-')) or place['name'] in ('north', 'south', 'rear-2')]
    add_trigger([TRACKERS], [{'type': 'always'}], look + [wait(12), remove(CONVOY, None, GYRO)], False, 'The convoy knows the road: a look at all of it lets everybody see it on the small map.')
    add_trigger([TRACKERS], [{'type': 'always'}], relations + [{'type': 'modify-units', 'player': NEUTRAL, 'unitType': GATE, 'property': 'invincible', 'amount': 1},
                {'type': 'modify-units', 'unit': 'core', 'property': 'speed', 'amount': PACE}, {'type': 'modify-units', 'unit': 'core', 'property': 'passing', 'amount': 1}, set_value('way', ways['road-1']), {'type': 'leaderboard', 'title': '@core', 'source': 'variable', 'variable': 'health', 'goal': 100, 'player': CONVOY},
                tell('@intro', CORE, 200)] + [action for action in actions if action['type'] not in ('play-sound', 'remove-units', 'order-units', 'minimap-ping')], False, 'The convoy waits in the City Lock.')
    add_trigger(PERSONS, [{'type': 'always'}], [make('current', kind, 'camp-1', amount) for kind, amount in ((WARDEN, 4), (BULWARK, 1), (SCRUBBER, 1))] + [{'type': 'center-view', 'player': 'current', 'location': 'way-start'}])
    add_trigger(PERSONS, [is_value('relay', 1)], [set_value('people', 1, 'add')])
    add_trigger(PERSONS, [is_value('relay', 1), is_value('people', 1), {'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 20}], [make('current', WARDEN, 'camp-1', 2), make('current', BULWARK, 'camp-1', 1)])

def add_escorts():
    add_reinforcements(2, ((WARDEN, 3), (BULWARK, 1)), ((WARDEN, 3),), ((WARDEN, 2),)); add_reinforcements(3, ((WARDEN, 3), (BULWARK, 1)), ((WARDEN, 2), (BULWARK, 1)), ((WARDEN, 2),))
    add_reinforcements(4, ((WARDEN, 3), (BULWARK, 1)), ((WARDEN, 3),), ((WARDEN, 2),), ((PROCTOR, 1),)); add_reinforcements(5, ((WARDEN, 4), (BULWARK, 1)), ((WARDEN, 3), (BULWARK, 1)), ((WARDEN, 3),))

RUIN_SIZES = {'habitat-locked': 1.5, 'garrison-locked': 1.5, 'observatory-locked': 1.5, 'dome-locked': 2.5, 'purifier-locked': 1.5, 'extractor-locked': 1, 'arsenal-locked': 1.5, 'foundry-locked': 3, 'airdock-locked': 2, 'stack-stopped': 1.5}
RUINS = ((GATE_ROAD, ('habitat-locked', 'dome-locked', 'garrison-locked', 'habitat-locked', 'observatory-locked'), 14), (SUMP, ('extractor-locked', 'stack-stopped', 'purifier-locked'), 6),
         (DIKE, ('extractor-locked', 'purifier-locked'), 4), (HARPOON_ROW, ('stack-stopped', 'foundry-locked', 'arsenal-locked', 'extractor-locked', 'airdock-locked'), 15),
         (GLASSWORKS, ('foundry-locked', 'stack-stopped', 'purifier-locked'), 7), (ASH_ROAD, ('extractor-locked', 'stack-stopped'), 4), (FAR_LOCK, ('garrison-locked', 'arsenal-locked'), 4))

def add_look():
    """Closed buildings beside the road, off everything the triggers use, and stains, craters and debris on it."""
    kept = [((place['left'] + place['right']) / 2 / CELL, (place['top'] + place['bottom']) / 2 / CELL) for place in locations if place['right'] - place['left'] <= 5 * CELL and place['name'] not in ('core-spot',)]
    kept += [(unit['x'] / CELL, unit['y'] / CELL) for unit in units]; placed = []; everything = [GATE_ROAD, SUMP, DIKE, HARPOON_ROW, CUT, GLASSWORKS, ASH_ROAD, FAR_LOCK]
    for line, kinds, count in RUINS:
        done = 0
        for _ in range(4000):
            if done == count: break
            index = noise.randrange(len(line) - 1); share = noise.random(); (ax, ay), (bx, by) = line[index], line[index + 1]; kind = noise.choice(kinds); half = RUIN_SIZES[kind]
            x = round(ax + share * (bx - ax) + noise.uniform(-9, 9)) + (0 if half % 1 == 0 else 0.5); y = round(ay + share * (by - ay) + noise.uniform(-9, 9)) + (0 if half % 1 == 0 else 0.5)
            if min(find_distance(x, y, other) for other in everything) < half + 3.1 or any(math.hypot(x - px, y - py) < half + 2.6 for px, py in kept) or any(math.hypot(x - px, y - py) < half + size + 1.8 for px, py, size in placed): continue
            cells = [(column, row) for row in range(math.floor(y - half) - 1, math.ceil(y + half) + 1) for column in range(math.floor(x - half) - 1, math.ceil(x + half) + 1)]
            if any(not (0 <= column < SIZE and 0 <= row < SIZE) or ground[row][column] == '~' for column, row in cells): continue
            for column, row in cells: ground[row][column] = 'h'
            add_prop(kind, x, y); add_decal('stain-rust', x, y + half * 0.6, 0.7); placed.append((x, y, half)); done += 1
    for line, step, pictures in ((GATE_ROAD, 5, ('stain-oil', 'debris', 'crater-1')), (SUMP, 4, ('stain-rust', 'crater-2', 'debris')), (DIKE, 6, ('stain-oil', 'scorch-small-1', 'crater-3')),
                                 (HARPOON_ROW, 5, ('scorch-small-2', 'crater-1', 'stain-oil', 'debris')), (CUT, 3, ('scorch-large-1', 'crater-2', 'debris')), (GLASSWORKS, 4, ('debris', 'stain-rust', 'scorch-small-3')),
                                 (ASH_ROAD, 3, ('scorch-large-2', 'crater-3', 'scorch-large-3')), (FAR_LOCK, 4, ('crater-1', 'scorch-small-1', 'stain-oil'))):
        for (ax, ay), (bx, by) in zip(line, line[1:]):
            for index in range(int(math.hypot(bx - ax, by - ay) / step)):
                share = (index + noise.random()) * step / math.hypot(bx - ax, by - ay); x = ax + share * (bx - ax) + noise.uniform(-4.5, 4.5); y = ay + share * (by - ay) + noise.uniform(-4.5, 4.5)
                if 0 <= x < SIZE and 0 <= y < SIZE and ground[int(y)][int(x)] != '~': add_decal(noise.choice(pictures), x, y, noise.uniform(0.6, 1.2))

def make_texts():
    add_text('about', 'Escort a pressure core through the smog to the Far Lock. One to four players, together.', '압력 코어를 스모그 너머 먼 수문까지 호위하세요. 한 명에서 네 명까지 함께합니다.')
    for key, english, korean in (('escort', 'Escort', '호위대'), ('caligo', 'Caligo', '칼리고'), ('convoy', 'Core', '코어'), ('trackers', 'Trackers', '추격대'), ('lurkers', 'Lurkers', '매복대'), ('core', 'Pressure core', '압력 코어'),
                                 ('opens', 'The lock opens', '수문 개방'), ('far-opens', 'The Far Lock opens', '먼 수문 개방'),
                                 ('intro', 'This core keeps a city breathing. Bring it through. I drive only while one of you is near.', '이 코어가 있어야 도시가 숨을 쉽니다. 무사히 데려가 주세요. 가까이에 호위가 있을 때만 움직입니다.'),
                                 ('ambush', 'Ambush! They call the pack.', '매복입니다! 무리를 부릅니다.'), ('bare', 'The Scrubber lays the ambush bare. They are weak and call nobody.', '스크러버가 매복을 드러냈습니다. 약해졌고 무리를 부르지 못합니다.'),
                                 ('raid', 'Trackers go for the core.', '추격대가 코어를 노립니다.'), ('flight', 'Moths go for the core.', '모스가 코어를 노립니다.'), ('rear', 'Trackers come from behind.', '추격대가 뒤에서 옵니다.'), ('north', 'Trackers come from the north.', '추격대가 북쪽에서 옵니다.'), ('south', 'Trackers come from the south.', '추격대가 남쪽에서 옵니다.'),
                                 ('east', 'Trackers come from the east.', '추격대가 동쪽에서 옵니다.'), ('waits', 'The core waits for an escort.', '코어가 호위를 기다립니다.'),
                                 ('hurt', 'The core is under attack.', '코어가 공격받고 있습니다.'), ('half', 'The core is down to half.', '코어가 절반만 남았습니다.'), ('low', 'The core is about to break.', '코어가 곧 부서집니다.'),
                                 ('alone', 'No escort left. I run for the next lock.', '호위가 없습니다. 다음 수문까지 달립니다.'), ('spare', 'The core unloads a new Scrubber for you.', '코어가 새 스크러버를 내려 줍니다.'), ('patrol', 'The lost patrol joins you.', '길 잃은 정찰대가 합류합니다.'), ('fresh', 'A fresh squad joins you.', '새 분대가 합류합니다.'),
                                 ('tier-3', 'The core is almost unhurt. Strong reinforcements.', '코어가 거의 멀쩡합니다. 증원이 많이 옵니다.'), ('tier-2', 'The core took some hits. Reinforcements arrive.', '코어가 조금 맞았습니다. 증원이 옵니다.'),
                                 ('tier-1', 'The core was hit hard. Few reinforcements.', '코어가 크게 다쳤습니다. 증원이 적습니다.'),
                                 ('stand', 'Hold here. The Far Lock opens in 90 seconds.', '여기서 버티세요. 먼 수문이 90초 뒤에 열립니다.'), ('closing', 'The smog closes in.', '스모그가 다가옵니다.'), ('open', 'The Far Lock is open. Bring the core through.', '먼 수문이 열렸습니다. 코어를 들여보내세요.'),
                                 ('goal-fork', 'Fork\nThe core waits. Move a unit onto a marked sign to choose the road.\nEnemies down {kills}', '갈림길\n코어가 기다립니다. 표시된 곳에 유닛을 보내 길을 고르세요.\n쓰러뜨린 적 {kills}'),
                                 ('goal-stand', 'The Far Lock\nHold until the lock opens.\nEnemies down {kills}', '먼 수문\n수문이 열릴 때까지 버티세요.\n쓰러뜨린 적 {kills}'),
                                 ('goal-through', 'The Far Lock\nEscort the core through.\nEnemies down {kills}', '먼 수문\n코어를 호위해 지나가세요.\n쓰러뜨린 적 {kills}'),
                                 ('won', 'The core is through.\nCore {health}%\nAmbushes laid bare {bared}\nEnemies down {kills}', '코어가 지나갔습니다.\n코어 {health}%\n드러낸 매복 {bared}\n쓰러뜨린 적 {kills}'), ('won-message', 'The core is safe.', '코어가 안전합니다.'),
                                 ('lost', 'The core is lost.\nAmbushes laid bare {bared}\nEnemies down {kills}', '코어를 잃었습니다.\n드러낸 매복 {bared}\n쓰러뜨린 적 {kills}'), ('lost-message', 'The core broke.', '코어가 부서졌습니다.')):
        add_text(key, english, korean)


titles = {}
make_texts(); make_land(); add_convoy_rules(); add_spare_scrubbers(); add_core_health(); add_all_raids(); opening = make_road(); add_tiers(); add_start(opening); add_escorts(); add_look()
add_spot('gone', 64, 78)
source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
starts = [(6, 11), (6, 17), (12, 9), (12, 19), (9, 14), (64, 78), (64, 104)]
map_file = {'format': 'sc4j-map', 'version': 1, 'name': 'The Long Seal', 'tileset': 'smogland', 'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': SIZE, 'rows': SIZE, 'walkDivisions': 4},
            'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in ground]}, 'neutralSlot': NEUTRAL,
            'startLocations': [{'slot': slot, 'x': x * CELL + 16, 'y': y * CELL + 16} for slot, (x, y) in enumerate(starts)],
            'units': units, 'resources': [], 'victory': 'none', 'locations': locations, 'triggers': triggers,
            'info': {'mode': 'custom', 'description': '@about', 'author': 'Fog of War Labs', 'economy': False}, 'texts': texts,
            'forces': [{'name': '@escort', 'alliedVictory': True, 'sharedVision': True}, {'name': '@caligo', 'alliedVictory': True, 'sharedVision': True}],
            'players': [{'slot': slot, 'controller': 'human', 'faction': 'smogfront:seren', 'force': 1, 'startResources': 0, 'startUnits': False} for slot in PERSONS]
                       + [{'slot': slot, 'controller': 'computer', 'faction': 'smogfront:' + faction, 'force': force, 'name': '@' + name, 'startResources': 0, 'startUnits': False}
                          for slot, faction, force, name in ((CONVOY, 'seren', 1, 'convoy'), (TRACKERS, 'caligo', 2, 'trackers'), (LURKERS, 'caligo', 2, 'lurkers'))],
            'variables': variables, 'counters': [{'variable': 'kills', 'event': 'kills', 'slot': slot} for slot in PERSONS],
            'namedUnits': [{'name': 'core', 'type': CORE, 'slot': CONVOY, 'x': 9 * CELL, 'y': 14 * CELL}],
            'smog': {'rows': [''.join(map(str, row)) for row in smog]}, 'decals': decals}
groundtiles.lay_tiles(map_file)
target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps', 'long-seal.json')
with open(target, 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2, ensure_ascii=False) + '\n')
print('%s: %d triggers, %d locations, %d units, %d ways' % (map_file['name'], len(triggers), len(locations), len(units), len(ways)))
