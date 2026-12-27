# Makes the map file of the custom map Stack Barons: python assets/maps/stack_barons.py [out.json]
# Default: src/main/resources/smogfront/maps/stack-barons.json. The file is made from here only, so a change made to it by hand is lost.
#
# Four barons race to bank GOAL. The player of slot 4, the Works, has no units: it keeps the clock, the storm and the courier. Places are in cells,
# x to the right and y down, as rectangles (left, top, width, height). Only the corner of slot 0 is laid out; the others are its mirrors.
#
# The clock: the Works counts the variable beat from 0 to 9, one a tick, and its triggers run after those of the barons, so all barons see the same
# beat in the same tick. What belongs together runs on fixed beats, twice a second:
#   1  every baron with units in the ring of a Stack is counted there      5  the pads count how long a Gleaner stands on them
#   2  the baron that is alone in a ring goes on with its claim            6  pads sell, the pay comes in, the leader is found
#   3  a full claim hands the Stack over                                   7  computers choose what to buy and where to go
#   4  the old holder gives it up, the counts are cleared                  8  computers give their orders
#
# A Stack is a stopped stack that belongs to its holder, which the minimap shows too; the ring about it is marked in the holder's colour.
# Computers are played by the triggers with the condition "controller": they pay the same prices and walk their Gleaner to the same pads.
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

SIZE = 96; HALF = SIZE // 2; CELL = 32
BARONS = [0, 1, 2, 3]; WORKS = 4; NEUTRAL = 5
NAMES = [('Rook', '룩'), ('Ash', '애시'), ('Vane', '베인'), ('Cinder', '신더')]
GOAL = 3300; START_CASH = 120; ARMY_LIMIT = 24; SQUAD = 3; BASE_PAY = 10
DEPOSIT = 10; BOUNTY = 25; LEADER_BOUNTY = 75; COURIER_CASH = 250; LEAD_FROM = 200
CLAIM = 16                                 # half seconds a baron must be alone in a ring; a storm counts twice
RAM_OPENS = 6 * 60; BELL = 20 * 60        # seconds
STORM_FIRST = 180; STORM_LENGTH = 45; STORM_PAUSE = 195
GLEANER = 'smogfront:gleaner'; STACK = 'smogfront:stack-stopped'; COURIER = 'smogfront:skyhook-wreck'
ARMY = ['runt', 'jack', 'hauler', 'ram']; MAIN = ARMY[1:]

# number, English and Korean name, centre, pay every five seconds
STACKS = [(1, 'northwest', '북서쪽', (33, 33), 10), (2, 'northeast', '북동쪽', (63, 33), 10),
          (3, 'southeast', '남동쪽', (63, 63), 10), (4, 'southwest', '남서쪽', (33, 63), 10),
          (5, 'north', '북쪽', (48, 13), 10), (6, 'east', '동쪽', (83, 48), 10),
          (7, 'south', '남쪽', (48, 83), 10), (8, 'west', '서쪽', (13, 48), 10), (9, 'middle', '가운데', (48, 48), 25)]
HOMES = {0: 1, 1: 2, 2: 3, 3: 4}; SIDES = {0: (5, 8), 1: (5, 6), 2: (7, 6), 3: (7, 8)}; RIVALS = {0: (1, 3), 1: (0, 2), 2: (3, 1), 3: (2, 0)}
COURIER_GOAL = 10

# pad, English and Korean name, price, place in the market of slot 0
PADS = [('runt', 'Runt', '런트', 40, (4, 4, 3, 3)), ('jack', 'Jack', '잭', 80, (9, 4, 3, 3)), ('hauler', 'Hauler', '홀러', 150, (14, 4, 3, 3)),
        ('ram', 'Ram', '램', 220, (19, 4, 3, 3)), ('pumps', 'Pumps', '펌프', 0, (4, 10, 3, 3)), ('repair', 'Repair', '수리', 100, (9, 10, 3, 3)),
        ('bank', 'Bank', '은행', 0, (14, 10, 8, 3))]
PAD = {name: number for number, (name, *_) in enumerate(PADS, 1)}
PUMP_PRICES = [150, 300, 450]; PUMP_PAY = 10

ground = [['~'] * SIZE for _ in range(SIZE)]; fixed = [[False] * SIZE for _ in range(SIZE)]
locations = []; triggers = []; variables = []; units = []; decals = []; texts = {}
noise = random.Random(41)


# ---- the ground

def mirror(slot, rect):
    """A rectangle of the corner of slot 0 in the corner of a slot."""
    left, top, width, height = rect
    return (SIZE - left - width if slot in (1, 2) else left, SIZE - top - height if slot in (2, 3) else top, width, height)

def put(x, y, code, keep=True):
    """Lays the ground of a cell of the corner of slot 0 in all four corners."""
    if 0 <= x < HALF and 0 <= y < HALF:
        for column in (x, SIZE - 1 - x):
            for row in (y, SIZE - 1 - y): ground[row][column] = code; fixed[row][column] |= keep

def lay(rect, code, border=None):
    left, top, width, height = rect
    for y in range(top, top + height):
        for x in range(left, left + width):
            edge = x in (left, left + width - 1) or y in (top, top + height - 1); put(x, y, border if border and edge else code)

def lay_disc(center, radius, code):
    for y in range(HALF):
        for x in range(HALF):
            if math.hypot(x + 0.5 - center[0], y + 0.5 - center[1]) <= radius: put(x, y, code)

def lay_road(points, width=4, code='r'):
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        steps = int(math.hypot(x1 - x0, y1 - y0) * 3) + 1
        for step in range(steps + 1):
            x = x0 + (x1 - x0) * step / steps; y = y0 + (y1 - y0) * step / steps
            for row in range(round(y - width / 2), round(y + width / 2)):
                for column in range(round(x - width / 2), round(x + width / 2)): put(column, row, code)

def add_unit(kind, slot, x, y): units.append({'type': 'smogfront:' + kind, 'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)})

def add_prop(kind, x, y):
    for column, row in {(x, y), (SIZE - x, y), (x, SIZE - y), (SIZE - x, SIZE - y)}: add_unit(kind, NEUTRAL, column, row)

def add_decal(picture, x, y, scale=1.0):
    for column, row in {(x, y), (SIZE - x, y), (x, SIZE - y), (SIZE - x, SIZE - y)}:
        decals.append({'picture': 'decals/' + picture, 'x': round(column * CELL), 'y': round(row * CELL), 'scale': round(scale * 100)})

def is_field(x, y):
    """Whether a cell of the corner of slot 0 lies on the open field: inside a coast from the north plaza round the muster yard to the west plaza."""
    wave = 1.3 * math.sin(x * 0.7 + 1) + 1.1 * math.sin(y * 0.6)
    return x + y > 46 + wave and x > 5 + wave * 0.5 and y > 5 + wave * 0.5 and not (x < 26 and y < 17) and not (x < 16 and y < 29)

def make_ground():
    for y in range(HALF):
        for x in range(HALF):
            if is_field(x, y):
                value = math.sin(x * 0.42 + 1.3) + math.sin(y * 0.37) + math.sin((x + y) * 0.23 + 2) + noise.random() * 0.5
                put(x, y, 'm' if value > 1.5 else 'h' if value < -1.5 else '.', False)
    # sludge ponds that split the field into ways
    for center, radius in (((38.5, 24.5), 3.3), ((40.5, 22.5), 2.6), ((24.5, 38.5), 3.3), ((22.5, 40.5), 2.6), ((42.5, 34.5), 2.6), ((34.5, 42.5), 2.6)): lay_disc(center, radius, '~')
    # dry land out of reach beside the market, with the remains of an older one
    for rect in ((29, 4, 7, 6), (4, 19, 8, 9)): lay(rect, 'h', 'm')
    # roads, then the plazas on them
    lay_road([(23, 23), (33, 33), (48, 48)]); lay_road([(25, 21), (32, 17), (39, 13), (48, 13)]); lay_road([(21, 25), (17, 32), (13, 39), (13, 48)])
    lay_road([(48, 13), (48, 48)]); lay_road([(13, 48), (48, 48)])
    lay((17, 18, 12, 11), 'p', 'h'); lay((20, 21, 6, 5), 'r')
    for number, _, _, (x, y), _ in STACKS:
        if x <= HALF and y <= HALF:
            reach = 7 if number == 9 else 6
            lay((x - reach, y - reach, 2 * reach, 2 * reach), 'h'); lay((x - 5, y - 5, 10, 10), 'p')
    lay((3, 3, 20, 11), 'p', 'h')

def clear_strips():
    """Fills strips of sludge one cell wide, which the ground's tiles cannot draw, and drops single cells of land."""
    for _ in range(3):
        for y in range(1, HALF):
            for x in range(1, HALF):
                across = ground[y][x - 1] != '~' and ground[y][x + 1] != '~'; down = ground[y - 1][x] != '~' and ground[y + 1][x] != '~'
                if ground[y][x] == '~' and (across or down): put(x, y, 'h', False)
                if ground[y][x] != '~' and not fixed[y][x] and sum(ground[y + b][x + a] == '~' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) >= 3: put(x, y, '~', False)

def dress():
    for kind, x, y in (('gantry-wreck', 39.3, 23.8), ('gantry-wreck', 23.8, 39.3), ('smelter-wreck', 43.6, 29.6), ('workshop-wreck', 29.8, 44), ('bulwark-wreck', 35.2, 13.4), ('gyro-wreck', 13, 35.6),
                       ('yard-wreck', 32, 6.6), ('crawler-wreck', 8, 23), ('caravan-wreck', 34.4, 8), ('tap-wreck', 6, 26.4), ('picket-wreck', 10.5, 20.5)): add_prop(kind, x, y)
    for picture, x, y, scale in (('crater-1', 40, 28, 1), ('crater-2', 28, 41, 1), ('crater-3', 44, 41.5, 1.1), ('crater-1', 41.5, 45, .8), ('scorch-large-1', 48, 26, 1), ('scorch-large-2', 26, 48, 1),
                                 ('scorch-small-1', 30, 28.5, 1), ('scorch-small-2', 37, 37.5, 1.2), ('scorch-small-3', 36, 15, 1), ('scorch-small-1', 15, 35, 1), ('debris', 30, 37, 1), ('debris', 44.5, 21, 1),
                                 ('debris', 20, 45, 1), ('stain-oil', 22, 23, 1.2), ('stain-oil', 24.6, 24, .8), ('stain-oil', 10.5, 8.6, .8), ('stain-oil', 17.4, 8.3, .7), ('stain-rust', 33, 36, 1.1),
                                 ('stain-rust', 48, 16, 1.1), ('stain-rust', 13, 51, 1.1), ('stain-rust', 46, 51, 1.2), ('stain-oil', 36, 30.5, 1), ('scorch-large-3', 41, 48, 1), ('scorch-large-3', 48, 41, 1),
                                 ('debris', 33.5, 5.4, 1), ('stain-rust', 9, 26, 1.2), ('crater-2', 7, 21, .8)): add_decal(picture, x, y, scale)


# ---- locations, variables, texts and triggers

def add_location(name, rect):
    left, top, width, height = rect
    locations.append({'name': name, 'left': round(left * CELL), 'top': round(top * CELL), 'right': round((left + width) * CELL), 'bottom': round((top + height) * CELL)})

def around(center, reach): return (center[0] - reach, center[1] - reach, 2 * reach, 2 * reach)

def number(name, scope='player', start=0): variables.append({'name': name, 'scope': scope, 'value': start}); return name
def switch(name, scope='player'): variables.append({'name': name, 'scope': scope, 'value': 0}); return name
def text(key, english, korean): texts[key] = {'en': english, 'ko': korean}; return '@' + key

def add(players, conditions, actions, repeating=True):
    trigger = {'players': players}
    if repeating: trigger['repeating'] = True
    trigger['conditions'] = conditions; trigger['actions'] = actions; triggers.append(trigger)

def compare(name, comparison, amount): return {'type': 'variable', 'variable': name, 'comparison': comparison, 'amount': amount}
def least(name, amount): return compare(name, 'at-least', amount)
def most(name, amount): return compare(name, 'at-most', amount)
def exact(name, amount): return compare(name, 'exactly', amount)
def beat(tick): return exact('beat', tick)
def on(name): return {'type': 'switch', 'variable': name, 'state': 'set'}
def off(name): return {'type': 'switch', 'variable': name, 'state': 'cleared'}
def timer(index, seconds): return {'type': 'timer', 'timer': index, 'comparison': 'at-most', 'amount': seconds * 20}
def count(comparison, amount, location=None, kind=None):
    condition = {'type': 'unit-count', 'player': 'current'}
    if kind: condition['unitType'] = kind if ':' in kind else 'smogfront:' + kind
    if location: condition['location'] = location
    condition.update(comparison=comparison, amount=amount); return condition
IS_COMPUTER = {'type': 'controller', 'player': 'current', 'controller': 'computer'}

def change(name, operation, amount, players=None): return {'type': 'set-variable', 'variable': name, **({'player': players} if players is not None else {}), 'operation': operation, 'amount': amount}
def put_to(name, amount, players=None): return change(name, 'set', amount, players)
def raise_by(name, amount, players=None): return change(name, 'add', amount, players)
def lower_by(name, amount, players=None): return change(name, 'subtract', amount, players)
def roll(name, highest, lowest=0): return {'type': 'randomize-variable', 'variable': name, 'minimum': lowest, 'maximum': highest}
def wait(seconds): return {'type': 'wait', 'amount': round(seconds * 20)}
def tell(message, players='current'): return {'type': 'display-message', 'player': players, 'text': message}
def sound(name, players='current'): return {'type': 'play-sound', 'player': players, 'sound': 'smogfront:' + name}
def ping(location, players='current'): return {'type': 'minimap-ping', 'player': players, 'location': location}
def effect(location, name): return {'type': 'show-effect', 'location': location, 'effect': name, 'player': 'all'}
def mark(location, kind, ticks, players='all'): return {'type': 'mark-ground', 'location': location, 'mark': kind, 'duration': ticks, 'player': players}
def label(location, message, players='all'): return {'type': 'show-label', 'player': players, 'location': location, 'text': message}
def create(kind, location, amount=1, player='current'): return {'type': 'create-units', 'player': player, 'unitType': kind if ':' in kind else 'smogfront:' + kind, 'location': location, 'amount': amount}
def order(kind, destination, name='attack-move'): return {'type': 'order-units', 'player': 'current', 'unitType': kind if ':' in kind else 'smogfront:' + kind, 'order': 'smogfront:' + name, 'destination': destination}
def yard(slot): return 'yard-%d' % slot
def pad(slot, name): return 'pad-%s-%d' % (name, slot)
def sign(slot, name): return 'sign-%s-%d' % (name, slot)


def add_places():
    for slot in BARONS:
        add_location(yard(slot), mirror(slot, (20, 20, 6, 6))); add_location('home-%d' % slot, mirror(slot, (12, 8, 2, 2)))
        for name, _, _, _, rect in PADS:
            add_location(pad(slot, name), mirror(slot, rect)); left, top, width, height = rect
            add_location(sign(slot, name), mirror(slot, (left + width / 2 - 1, top + 1.55 if top < 8 else top - 0.55, 2, 2)))
        add_unit('gleaner', slot, *mirror_point(slot, 13, 8.5)); add_unit('redoubt', slot, *mirror_point(slot, 27, 19)); add_unit('redoubt', slot, *mirror_point(slot, 19, 27))
        for index in range(SQUAD): add_unit('runt', slot, *mirror_point(slot, 22 + index, 24 - index))
    for index, _, _, center, _ in STACKS:
        add_unit('stack-stopped', NEUTRAL, *center); add_location('ring-%d' % index, around(center, 5)); add_location('name-%d' % index, (center[0] - 1, center[1] + 2.5, 2, 2))
        add_location('top-%d' % index, (center[0] - 1, center[1] - 2.5, 2, 2))
    for index, (x, y) in enumerate(((48, 30), (66, 48), (48, 66), (30, 48)), 1): add_location('drop-%d' % index, around((x, y), 1))
    add_location('ring-10', around((48, 30), 3)); add_location('arena', (5, 5, SIZE - 10, SIZE - 10))

def mirror_point(slot, x, y): return (SIZE - x if slot in (1, 2) else x, SIZE - y if slot in (2, 3) else y)


# ---- the rules

def add_start():
    add([WORKS], [{'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 2}],
        [{'type': 'computer', 'player': 'current', 'state': 'off'}, {'type': 'reveal-map', 'player': 'all', 'state': 'on', 'units': 'detected'},
         {'type': 'set-timer', 'timer': 1, 'amount': STORM_FIRST * 20}, {'type': 'set-timer', 'timer': 2, 'amount': BELL * 20}, {'type': 'set-timer', 'timer': 3, 'amount': RAM_OPENS * 20},
         {'type': 'show-countdown', 'timer': 1, 'label': text('storm-in', 'Smog storm', '스모그 폭풍')},
         {'type': 'leaderboard', 'title': text('banked', 'Banked', '저금'), 'source': 'variable', 'variable': 'banked', 'goal': GOAL, 'player': {'type': 'force', 'force': 1}},
         *[label('name-%d' % index, text('stack-%d' % index, '%s\n+%d' % (english.capitalize(), pay), '%s\n+%d' % (korean, pay))) for index, english, korean, _, pay in STACKS]], False)
    for slot in BARONS:
        invincible = [{'type': 'modify-units', 'player': 'current', 'unitType': kind, 'property': 'invincible', 'amount': 1} for kind in (GLEANER, 'smogfront:redoubt')]
        english, korean = NAMES[slot]
        panel = text('panel-%d' % slot, 'You are %s\nCash {cash}\nPay {pay} every 5 s\nStacks {stacks} of 9\nBanked {banked} of %d\nArmy {army} of %d' % (english, GOAL, ARMY_LIMIT),
                     '당신은 %s\n현금 {cash}\n수입 5초마다 {pay}\n스택 {stacks} / 9\n저금 {banked} / %d\n부대 {army} / %d' % (korean, GOAL, ARMY_LIMIT))
        labels = [{'type': 'set-relation', 'player': 'current', 'otherPlayer': other, 'relation': 'enemy'} for other in BARONS if other != slot] + [{'type': 'share-vision', 'player': {'type': 'force', 'force': 1}, 'state': 'off'}]
        for name, title, korean_title, price, _ in PADS:
            words = {'ram': ('%s\nopens at 6:00' % title, '%s\n6:00부터' % korean_title), 'pumps': ('%s\n{pump-price}' % title, '%s\n{pump-price}' % korean_title),
                     'bank': ('%s\n{banked} of %d' % (title, GOAL), '%s\n{banked} / %d' % (korean_title, GOAL))}.get(name, ('%s\n%d' % (title, price), '%s\n%d' % (korean_title, price)))
            labels.append(label(sign(slot, name), text('pad-' + name, *words), slot))
        add([slot], [{'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 1}],
            invincible + labels + [{'type': 'center-view', 'player': 'current', 'location': 'home-%d' % slot}, {'type': 'objectives', 'player': 'current', 'text': panel},
             put_to('think', slot * 3), put_to('shop', slot), roll('want', 10, 7), roll('mix', 9),
             {'type': 'select-units', 'player': 'current', 'unitType': 'smogfront:runt'}, wait(1), tell(text('intro-1', 'Hold Stacks for pay. Bank %d first to win.' % GOAL, '스택을 차지하면 돈이 들어옵니다. 먼저 %d을 저금하면 이깁니다.' % GOAL)), wait(5),
             tell(text('intro-2', 'Your Gleaner buys what it stands on in the market.', '시장에서 글리너가 올라선 칸의 물건을 삽니다.')), wait(5),
             tell(text('intro-3', 'Only banked money counts, and nobody can take it.', '저금한 돈만 점수가 되고, 아무도 빼앗지 못합니다.'))], False)
        add([slot], [timer(3, 0), {'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 100}],
            [label(sign(slot, 'ram'), text('pad-ram-open', 'Ram\n%d' % PADS[3][3], '램\n%d' % PADS[3][3]), slot), put_to('ram-open', 1), tell(text('ram-opens', 'The market now sells Rams.', '이제 시장에서 램을 팝니다.')), sound('mechanisms/tap-on')], False)

def add_clock():
    """The beat, and the pay every tenth round of it."""
    add([WORKS], [least('beat', 9)], [put_to('beat', -1), raise_by('halves', 1), put_to('payday', 0)])
    add([WORKS], [least('halves', 10)], [put_to('halves', 0), put_to('payday', 1)])
    add([WORKS], [{'type': 'always'}], [raise_by('beat', 1)])

def add_stacks():
    for index, english, korean, _, pay in STACKS + [(COURIER_GOAL, None, None, None, 0)]:
        ring = 'ring-%d' % index; own = 'own-%d' % index; here = 'here-%d' % index; inside = 'in-%d' % index; claim = 'claim-%d' % index; flip = 'flip-%d' % index; led = 'led-%d' % index; held = 'held-%d' % index
        cache = index == COURIER_GOAL; ready = [on('courier')] if cache else []
        number(here, 'game'); switch(inside); number(claim)
        add(BARONS, [beat(1), *ready, *([] if cache else [off(own)]), count('at-least', 1, ring)], [raise_by(here, 1), put_to(inside, 1)])
        if not cache: add(BARONS, [beat(1), on(own), count('at-least', 2, ring)], [raise_by(here, 1), put_to(inside, 1)])
        alone = [beat(2), *([] if cache else [off(own)]), on(inside), exact(here, 1)]
        add(BARONS, alone, [raise_by(claim, 1), mark(ring, 'warning', 10)])
        if not cache: add(BARONS, alone + [on('storm')], [raise_by(claim, 1)])
        add(BARONS, [beat(2), off(inside), least(claim, 1)], [put_to(claim, 0)])
        add([WORKS], [beat(4)], [put_to(here, 0)]); add(BARONS, [beat(4), on(inside)], [put_to(inside, 0)])
        if cache: continue
        switch(own); switch(flip, 'game'); switch(led, 'game'); switch(held, 'game')
        took = '%s Stack' % english; took_korean = '%s 스택' % korean
        hand_over = [put_to('fresh', index), put_to(claim, 0), put_to(flip, 1), *[{'type': 'give-units', 'player': owner, 'unitType': STACK, 'location': ring, 'targetPlayer': 'current'} for owner in BARONS + [NEUTRAL]],
                     effect('top-%d' % index, 'dust'), sound('mechanisms/stack-start'), raise_by('pay', pay), raise_by('stacks', 1)]
        full = [beat(3), off(own), least(claim, CLAIM)]
        add(BARONS, full + [off(held)], hand_over + [tell(text('took-%d' % index, 'The %s is yours: +%d.' % (took, pay), '%s을 차지했습니다: +%d.' % (took_korean, pay)))])
        add(BARONS, full + [on(held), off(led)], hand_over + [raise_by('cash', BOUNTY), tell(text('beat-%d' % index, 'You took the %s. Bounty %d.' % (took, BOUNTY), '%s을 빼앗았습니다. 현상금 %d.' % (took_korean, BOUNTY)))])
        add(BARONS, full + [on(held), on(led)], hand_over + [raise_by('cash', LEADER_BOUNTY), tell(text('led-%d' % index, "You took the leader's %s. Bounty %d." % (took, LEADER_BOUNTY), '선두의 %s을 빼앗았습니다. 현상금 %d.' % (took_korean, LEADER_BOUNTY)))])
        add(BARONS, [beat(4), on(flip), on(own)], [put_to(own, 0), lower_by('pay', pay), lower_by('stacks', 1), tell(text('lost-%d' % index, 'You lost the %s.' % took, '%s을 빼앗겼습니다.' % took_korean)), sound('mechanisms/stack-stop'), ping(ring)])
        add(BARONS, [beat(4), on(flip), least('fresh', index), most('fresh', index)], [put_to(own, 1), put_to('fresh', 0)])
        add([WORKS], [beat(4), on(flip)], [put_to(flip, 0), put_to(held, 1)])
        add(BARONS, [beat(2), on(own), off(inside), least(here, 1), off('told')], [put_to('told', 1), put_to('alarm', index), tell(text('raid-%d' % index, 'The %s is being taken.' % took, '%s이 공격받고 있습니다.' % took_korean)), ping(ring), wait(6), put_to('told', 0), put_to('alarm', 0)])
        add(BARONS, [beat(6), on(own), on('leader')], [put_to(led, 1)]); add(BARONS, [beat(6), on(own), off('leader')], [put_to(led, 0)])
        add(BARONS, [beat(6), on(own)], [mark(ring, 'held', 11)])
        add(BARONS, [beat(6), on(own), on('payday')], [raise_by('cash', pay), effect('top-%d' % index, 'smoke')])

def add_market():
    for slot in BARONS:
        add([slot], [beat(5)], [mark(pad(slot, name), 'held', 11, slot) for name, *_ in PADS])
        for name, *_ in PADS:
            add([slot], [beat(5), count('at-least', 1, pad(slot, name), GLEANER)], [raise_by('on-' + name, 1), mark(pad(slot, name), 'safe', 11, slot)])
            add([slot], [beat(5), count('at-most', 0, pad(slot, name), GLEANER), compare('on-' + name, 'at-least', 1)], [put_to('on-' + name, 0), put_to('short-told', 0)])
            add([slot], [beat(5), count('at-most', 0, pad(slot, name), GLEANER), compare('on-' + name, 'at-most', -1)], [put_to('on-' + name, 0), put_to('short-told', 0)])
    bought = [sound('mechanisms/deploy'), raise_by('army', 1), roll('mix', 9)]
    for name, title, korean, price, _ in PADS[:4]:
        standing = [beat(6), least('on-' + name, 2)] + ([on('ram-open')] if name == 'ram' else [])
        for slot in BARONS:
            add([slot], standing + [least('cash', price), most('army', ARMY_LIMIT - 1)],
                [lower_by('cash', price), create(name, yard(slot)), put_to('on-' + name, -1), *bought, tell(text('bought-' + name, title + ' bought. Cash {cash}.', korean + '을 샀습니다. 현금 {cash}.' if name in ('jack', 'ram') else korean + '를 샀습니다. 현금 {cash}.'))])
        add(BARONS, standing + [exact('on-' + name, 2), most('cash', price - 1), off('short-told')], [put_to('short-told', 1), tell(text('short-' + name, 'Not enough cash for a %s: %d.' % (title, price), '%s 값이 모자랍니다: %d.' % (korean, price)))])
        add(BARONS, standing + [exact('on-' + name, 2), least('army', ARMY_LIMIT)], [tell(text('full', 'Your army is full: %d units.' % ARMY_LIMIT, '부대가 가득 찼습니다: %d.' % ARMY_LIMIT))])
    add(BARONS, [beat(6), exact('on-ram', 2), off('ram-open')], [tell(text('ram-shut', 'Rams are sold from 6:00.', '램은 6:00부터 팝니다.'))])
    for level, price in enumerate(PUMP_PRICES):
        last = level + 1 == len(PUMP_PRICES); standing = [beat(6), least('on-pumps', 2), exact('pumps', level)]
        add(BARONS, standing + [least('cash', price)], [lower_by('cash', price), raise_by('pumps', 1), raise_by('pay', PUMP_PAY), put_to('on-pumps', -4), put_to('pump-price', 0 if last else PUMP_PRICES[level + 1]), sound('mechanisms/tap-on'),
                                                        tell(text('bought-pumps', 'Better pumps: +%d pay.' % PUMP_PAY, '펌프를 고쳤습니다: 수입 +%d.' % PUMP_PAY))])
        add(BARONS, standing + [exact('on-pumps', 2), most('cash', price - 1), off('short-told')], [put_to('short-told', 1), tell(text('short-pumps', 'Not enough cash for the pumps: {pump-price}.', '펌프 값이 모자랍니다: {pump-price}.'))])
    for slot in BARONS:
        add([slot], [beat(6), exact('pumps', len(PUMP_PRICES))], [label(sign(slot, 'pumps'), text('pumps-done', 'Pumps\nat their best', '펌프\n최고 단계'), slot)], False)
    price = PADS[5][3]
    add(BARONS, [beat(6), least('on-repair', 2), least('cash', price)], [lower_by('cash', price), put_to('on-repair', -8), sound('mechanisms/repair'), tell(text('repaired', 'Your whole army is repaired. Cash {cash}.', '부대를 모두 수리했습니다. 현금 {cash}.')),
         *[{'type': 'modify-units', 'player': 'current', 'unitType': 'smogfront:' + kind, 'property': 'health', 'amount': 100} for kind in ARMY]])
    add(BARONS, [beat(6), exact('on-repair', 2), most('cash', price - 1), off('short-told')], [put_to('short-told', 1), tell(text('short-repair', 'Not enough cash for repairs: %d.' % price, '수리 값이 모자랍니다: %d.' % price))])
    add(BARONS, [beat(6), exact('on-bank', 1)], [tell(text('banking', 'Banking %d a second.' % DEPOSIT, '1초마다 %d씩 저금합니다.' % DEPOSIT))])
    add(BARONS, [beat(6), least('on-bank', 3), least('cash', DEPOSIT)], [lower_by('cash', DEPOSIT), raise_by('banked', DEPOSIT), put_to('on-bank', 1), sound('mechanisms/drop-off')])
    for name, *_ in PADS[:6]: add(BARONS, [beat(7), least('on-' + name, 12)], [put_to('on-' + name, 3)])

def add_army():
    """Pay, losses and the free squad of a baron without units."""
    add(BARONS, [beat(6), on('payday')], [raise_by('cash', BASE_PAY)])
    for level in range(1, len(PUMP_PRICES) + 1): add(BARONS, [beat(6), on('payday'), least('pumps', level)], [raise_by('cash', PUMP_PAY)])
    add(BARONS, [least('lost', 1)], [lower_by('lost', 1), lower_by('army', 1)])
    for slot in BARONS:
        add([slot], [beat(8), {'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 100}] + [count('at-most', 0, None, kind) for kind in ARMY],
            [tell(text('no-army', 'You have no units. A free squad comes in 10 seconds.', '부대가 없습니다. 10초 뒤에 공짜 분대가 옵니다.')), wait(10), create('runt', yard(slot), SQUAD), raise_by('army', SQUAD), sound('mechanisms/deploy'), tell(text('squad', 'A free squad is in your yard.', '공짜 분대가 마당에 도착했습니다.'))])
    add([WORKS], [{'type': 'always'}], [wait(60), *[{'type': 'remove-units', 'player': NEUTRAL, 'unitType': 'smogfront:%s-wreck' % kind} for kind in ARMY]])

def add_bank():
    """The leader, the news of the race and its end."""
    for slot, (english, korean) in enumerate(NAMES):
        first = [beat(6), least('banked', LEAD_FROM), {'type': 'variable-most', 'variable': 'banked', 'player': 'all'}]
        add([slot], first + [off('leader')], [put_to('leader', 1), tell(text('lead', 'You lead. Your Stacks now carry a bounty.', '선두입니다. 이제 당신의 스택에 현상금이 붙습니다.')), sound('abilities/rouse', 'all'),
                                              tell(text('leads-%d' % slot, '%s leads the bank. Bounty %d for its Stacks.' % (english, LEADER_BOUNTY), '%s: 저금 선두. 스택마다 현상금 %d.' % (korean, LEADER_BOUNTY)), 'enemies')])
        for share in (50, 75, 90):
            add([slot], [beat(6), least('banked', GOAL * share // 100)], [tell(text('share-%d-%d' % (share, slot), '%s has banked %d of %d.' % (english, GOAL * share // 100, GOAL), '%s: %d / %d 저금.' % (korean, GOAL * share // 100, GOAL)), 'all'), sound('abilities/rouse', 'all')], False)
        add([slot], [least('banked', GOAL)], [tell(text('wins-%d' % slot, '%s has banked %d and wins.' % (english, GOAL), '%s: %d 저금. 승리.' % (korean, GOAL)), 'all'), {'type': 'defeat', 'player': 'enemies'}, {'type': 'victory', 'player': 'current'}], False)
        add([slot], [on('bell'), beat(8), on('top'), exact('tops', 1)], [tell(text('bell-%d' % slot, '%s has the highest bank and wins.' % english, '%s: 저금 1위. 승리.' % korean), 'all'), {'type': 'defeat', 'player': 'enemies'}, {'type': 'victory', 'player': 'current'}], False)
    add(BARONS, [beat(6), least('banked', GOAL * 3 // 4)], [put_to('close', 1)], False)
    add([WORKS], [timer(2, 120), on('started')], [put_to('closing', 1), tell(text('closing', 'The race ends in 2 minutes. The highest bank wins.', '2분 뒤에 경주가 끝납니다. 가장 많이 저금한 쪽이 이깁니다.'), 'all'), sound('abilities/rouse', 'all'), {'type': 'show-countdown', 'timer': 2, 'label': text('ends-in', 'Race ends', '경주 끝')}], False)
    add([WORKS], [timer(2, 0), on('started')], [put_to('bell', 1), {'type': 'hide-countdown'}], False)
    add(BARONS, [on('bell'), beat(7), {'type': 'variable-most', 'variable': 'banked', 'player': 'all'}], [raise_by('tops', 1), put_to('top', 1)])
    add(BARONS, [on('bell'), beat(9), on('top')], [put_to('top', 0)]); add([WORKS], [on('bell'), beat(9)], [put_to('tops', 0)])

def add_storm():
    add([WORKS], [{'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': 10}], [put_to('started', 1)], False)
    calm = [on('started'), off('storm'), off('closing')]
    add([WORKS], calm + [timer(1, 30), off('warned')], [put_to('warned', 1), sound('abilities/deep-smog', 'all'), tell(text('storm-soon', 'A smog storm comes in 30 seconds. A courier will crash in it.', '30초 뒤에 스모그 폭풍이 옵니다. 폭풍 속에 수송선이 떨어집니다.'), 'all')])
    smog = lambda density: {'type': 'set-smog', 'location': 'arena', 'amount': density, 'instant': True}
    add([WORKS], calm + [timer(1, 0)], [put_to('storm', 1), put_to('warned', 0), {'type': 'set-timer', 'timer': 1, 'amount': STORM_LENGTH * 20}, {'type': 'show-countdown', 'timer': 1, 'label': text('storm-ends', 'Storm passes', '폭풍 끝')},
         tell(text('storm', 'The storm hides units. Stacks change hands twice as fast.', '폭풍이 유닛을 가립니다. 스택을 두 배 빨리 차지합니다.'), 'all'), sound('abilities/choke', 'all'), smog(70), wait(1), smog(150), wait(1), smog(220), wait(5),
         {'type': 'remove-units', 'player': NEUTRAL, 'unitType': COURIER}, roll('drop', 4, 1), wait(0.1), put_to('courier', 1)])
    add([WORKS], [on('storm'), beat(0), timer(1, STORM_LENGTH - 3)], [smog(220), wait(1)])
    add([WORKS], [on('storm'), timer(1, 0), off('closing')], [{'type': 'show-countdown', 'timer': 1, 'label': '@storm-in'}])
    add([WORKS], [on('storm'), timer(1, 0)], [put_to('storm', 0), smog(0), {'type': 'set-timer', 'timer': 1, 'amount': STORM_PAUSE * 20}, tell(text('storm-over', 'The storm has passed.', '폭풍이 지나갔습니다.'), 'all')])
    for index in range(1, 5):
        drop = 'drop-%d' % index
        add([WORKS], [on('courier'), exact('drop', index)], [put_to('drop', 0), create(COURIER, drop, 1, NEUTRAL), {'type': 'move-location', 'player': NEUTRAL, 'unitType': COURIER, 'location': drop, 'destination': 'ring-10'},
             effect(drop, 'explosion-large'), sound('combat/vehicle-death-large', 'all'), ping(drop, 'all'), tell(text('courier', 'A courier has crashed. The first to hold the wreck gets %d.' % COURIER_CASH, '수송선이 떨어졌습니다. 잔해를 먼저 차지하면 %d을 받습니다.' % COURIER_CASH), 'all')])
    add([WORKS], [on('courier'), beat(6), exact('drop', 0)], [mark('ring-10', 'safe', 11)])
    add(BARONS, [beat(3), on('courier'), least('claim-10', CLAIM)], [put_to('claim-10', 0), put_to('courier', 0), raise_by('cash', COURIER_CASH), {'type': 'remove-units', 'player': NEUTRAL, 'unitType': COURIER}, effect('ring-10', 'sparks'), sound('mechanisms/salvage', 'all'),
         tell(text('courier-yours', "The courier's %d is yours." % COURIER_CASH, '수송선의 %d을 얻었습니다.' % COURIER_CASH)), tell(text('courier-gone', "A rival took the courier's cash.", '다른 쪽이 수송선의 돈을 가져갔습니다.'), 'enemies')])


# ---- the computer barons

def add_computers():
    """What a computer does: it shops every three seconds and orders its Runts and its heavier units every seven, each to one Stack. A later rule wins over an earlier one."""
    think = [IS_COMPUTER, beat(7), on('deciding')]; shop = [IS_COMPUTER, beat(7), on('shopping')]
    add(BARONS, [IS_COMPUTER, beat(6)], [raise_by('think', 1), raise_by('shop', 1), roll('roll', 99), roll('roll-2', 99), roll('roll-3', 9, 1)])
    add(BARONS, [IS_COMPUTER, beat(6), least('think', 14)], [put_to('think', 0), put_to('deciding', 1)]); add(BARONS, [IS_COMPUTER, beat(6), least('shop', 6)], [put_to('shop', 0), put_to('shopping', 1)])
    add(BARONS, [IS_COMPUTER, on('close'), off('leader')], [raise_by('want', 3)], False)
    plan = lambda conditions, name: add(BARONS, shop + conditions, [put_to('plan', PAD[name])])
    plan([], 'bank')
    for low, high, name in ((0, 2, 'runt'), (3, 6, 'jack'), (7, 9, 'hauler')): plan([least('mix', low), most('mix', high), on('short'), least('roll-2', 35)], name)
    plan([on('short'), least('mix', 8), on('ram-open'), least('roll-2', 35)], 'ram')
    plan([exact('pumps', 0), least('army', 5)], 'pumps'); plan([exact('pumps', 1), least('army', 8), least('cash', 120)], 'pumps'); plan([exact('pumps', 2), least('army', 10), least('cash', 250), most('banked', GOAL // 2)], 'pumps')
    for low, high, name in ((0, 4, 'jack'), (5, 9, 'hauler')): plan([least('cash', 250), most('army', ARMY_LIMIT - 4), least('mix', low), most('mix', high)], name)
    plan([least('cash', 320), most('army', ARMY_LIMIT - 4), on('ram-open')], 'ram')
    plan([least('army', 10), least('cash', 200), most('roll', 6)], 'repair')
    plan([least('banked', GOAL * 8 // 10)], 'bank'); plan([most('army', 4), least('cash', 80)], 'jack'); plan([most('army', 4), most('cash', 79)], 'runt')
    for slot in BARONS:
        for name in PAD: add([slot], [IS_COMPUTER, beat(8), on('shopping'), exact('plan', PAD[name])], [order(GLEANER, pad(slot, name), 'move')])
    add(BARONS, [IS_COMPUTER, beat(9)], [put_to('shopping', 0), put_to('deciding', 0), put_to('short', 0)])
    for low in range(7, 14): add(BARONS, [IS_COMPUTER, beat(5), exact('want', low), most('army', low - 1)], [put_to('short', 1)])
    raid = lambda slot, conditions, goal: add([slot], think + conditions, [put_to('raid', goal)])
    send = lambda slot, conditions, goal: add([slot], think + conditions, [put_to('main', goal)])
    for slot in BARONS:
        home = HOMES[slot]; sides = SIDES[slot]; rivals = [HOMES[rival] for rival in RIVALS[slot]]
        raid(slot, [], rivals[0]); raid(slot, [least('roll', 50)], rivals[1]); raid(slot, [off('own-9'), least('roll', 75)], 9)
        for first, second, band in ((0, 1, least('roll-2', 50)), (1, 0, most('roll-2', 49))): raid(slot, [off('own-%d' % sides[first]), band], sides[first]); raid(slot, [off('own-%d' % sides[second]), band, on('own-%d' % sides[first])], sides[second])
        raid(slot, [off('own-%d' % home)], home)
        send(slot, [], 9)
        for goal, low, high in ((sides[0], 40, 54), (sides[1], 55, 69), (rivals[0], 70, 82), (rivals[1], 83, 95)): send(slot, [least('roll', low), most('roll', high)], goal)
        for goal in range(1, 10): send(slot, [on('led-%d' % goal), off('own-%d' % goal), least('roll-3', goal), most('roll-3', goal + 1), least('army', 5)], goal)
        for goal in (home, *sides, 9): send(slot, [exact('alarm', goal), most('roll-2', 74)], goal)
        send(slot, [most('army', 6), least('roll', 50)], sides[0]); send(slot, [most('army', 6), most('roll', 49)], sides[1])
        send(slot, [off('own-%d' % home), most('roll-2', 79)], home)
    for goal in ('raid', 'main'): add(BARONS, think + [on('courier'), least('roll-2', 35)], [put_to(goal, COURIER_GOAL)])
    for goal in range(1, 11):
        ring = 'ring-%d' % goal; ready = [IS_COMPUTER, beat(8), on('deciding')]
        add(BARONS, ready + [exact('raid', goal)], [order('runt', ring)]); add(BARONS, ready + [exact('main', goal)], [order(kind, ring) for kind in MAIN])


for name, start in (('cash', START_CASH), ('banked', 0), ('pay', BASE_PAY), ('stacks', 0), ('army', SQUAD), ('lost', 0), ('pumps', 0), ('pump-price', PUMP_PRICES[0]), ('fresh', 0), ('alarm', 0), ('think', 0), ('shop', 0), ('want', 12), ('mix', 0),
                    ('plan', 0), ('raid', 0), ('main', 0), ('roll', 0), ('roll-2', 0), ('roll-3', 0)): number(name, start=start)
for name, *_ in PADS: number('on-' + name)
for name in ('leader', 'told', 'ram-open', 'short-told', 'top', 'deciding', 'shopping', 'short'): switch(name)
for name in ('beat', 'halves', 'drop', 'tops'): number(name, 'game')
for name in ('payday', 'storm', 'warned', 'closing', 'bell', 'started', 'courier', 'close'): switch(name, 'game')
make_ground(); clear_strips(); dress(); add_places()
add_start(); add_stacks(); add_market(); add_army(); add_bank(); add_storm(); add_computers(); add_clock()
text('about', 'Four barons race for a ring of Stacks. Hold them for pay, buy an army, and be the first to bank %d.' % GOAL, '네 배런이 스택을 두고 다툽니다. 스택으로 돈을 벌어 부대를 사고, 먼저 %d을 저금하면 이깁니다.' % GOAL)
text('barons', 'Barons', '배런'); text('works', 'The Works', '공장')
for slot, (english, korean) in enumerate(NAMES): text('baron-%d' % slot, english, korean)

source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
map_file = {'format': 'sc4j-map', 'version': 1, 'name': 'Stack Barons', 'tileset': 'smogland', 'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': SIZE, 'rows': SIZE, 'walkDivisions': 4},
            'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in ground]}, 'neutralSlot': NEUTRAL,
            'startLocations': [dict(slot=slot, x=round(mirror_point(slot, 13, 8.5)[0] * CELL), y=round(mirror_point(slot, 13, 8.5)[1] * CELL)) for slot in BARONS] + [{'slot': WORKS, 'x': HALF * CELL, 'y': 40 * CELL}],
            'units': units, 'resources': [], 'victory': 'none', 'locations': locations, 'triggers': triggers,
            'info': {'mode': 'custom', 'description': '@about', 'author': 'Fog of War Labs', 'economy': False}, 'texts': texts,
            'forces': [{'name': '@barons', 'alliedVictory': False, 'sharedVision': False}, {'name': '@works', 'alliedVictory': False, 'sharedVision': False}],
            'players': [{'slot': slot, 'controller': 'human-or-computer', 'faction': 'smogfront:faber', 'force': 1, 'name': '@baron-%d' % slot, 'startResources': 0, 'startUnits': False} for slot in BARONS]
                       + [{'slot': WORKS, 'controller': 'computer', 'faction': 'smogfront:seren', 'force': 2, 'name': '@works', 'startResources': 0, 'startUnits': False}],
            'variables': variables, 'counters': [{'variable': 'lost', 'event': 'deaths', 'slot': slot} for slot in BARONS], 'decals': decals}
groundtiles.lay_tiles(map_file)
target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps', 'stack-barons.json')
with open(target, 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2, ensure_ascii=False) + '\n')
print('%s: %d triggers, %d locations, %d variables, %d units' % (map_file['name'], len(triggers), len(locations), len(variables), len(units)))
