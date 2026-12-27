# The parts the missions of the campaign are made of: land, buildings, people who speak, steps, raids and the map file. act_one.py uses it.
#
# Places are in cells, x to the right and y down. A building is placed by its left and top cell, everything else by its middle. Times are in ticks,
# 20 a second. A number that depends on the difficulty is a tuple of three: easy, normal and hard.
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

CELL = 32; PERSON = 0; NEUTRAL = 7; SECOND = 20
LEVELS = ('easy', 'normal', 'hard')
SEREN, FABER, CALIGO = ('smogfront:' + name for name in ('seren', 'faber', 'caligo'))
HORN = 'mechanisms/stack-start'; ALERT = 'abilities/rouse'; GOOD = 'mechanisms/stance-set'; LOCK = 'mechanisms/lockdown-out'; SILENCE = 'mechanisms/stack-stop'
UNITS = json.load(open(os.path.join(groundtiles.RESOURCES, 'pack', 'content.json'), encoding='utf-8'))['units']
HUSKS = ((0, -8), (-4, -8), (-8, -6), (-8, -2), (-8, 2))          # the husks of a start, from the middle of its town hall
PEOPLE = {'marr': ('Captain Marr', '마르 대장'), 'venn': ('Proctor Venn', '프록터 벤'), 'brack': ('Tolla Brack', '톨라 브랙'), 'voice': ('A voice in the smog', '스모그 속 목소리')}
RUINS = ('habitat-locked', 'garrison-locked', 'purifier-locked', 'observatory-locked', 'arsenal-locked')


def find_distance(x, y, line):
    """The distance of a place to a line of points."""
    best = 1e9
    for (ax, ay), (bx, by) in zip(line, line[1:]):
        length = (bx - ax) ** 2 + (by - ay) ** 2; share = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / length)) if length else 0.0
        best = min(best, math.hypot(x - ax - share * (bx - ax), y - ay - share * (by - ay)))
    return best

def wobble(x, y): return math.sin(x * 0.42 + y * 0.17) + math.sin(y * 0.51 - x * 0.23 + 1.3) + 0.8 * math.sin((x + y) * 0.13 + 0.7)
def smogfront(name): return name if ':' in name else 'smogfront:' + name


# ---- conditions

def has(player, kind=None, amount=1, location=None, comparison='at-least', tag=None):
    condition = {'type': 'unit-count', 'player': player}
    if kind: condition['unitType'] = smogfront(kind)
    if tag: condition['unitTag'] = smogfront(tag)
    if location: condition['location'] = location
    condition.update(comparison=comparison, amount=amount); return condition

def has_no(player, kind=None, location=None, tag=None): return has(player, kind, 0, location, 'at-most', tag)
def is_set(name): return {'type': 'switch', 'variable': name, 'state': 'set'}
def is_clear(name): return {'type': 'switch', 'variable': name, 'state': 'cleared'}
def is_value(name, amount, comparison='exactly'): return {'type': 'variable', 'variable': name, 'comparison': comparison, 'amount': amount}
def is_least(name, amount): return is_value(name, amount, 'at-least')
def is_level(level): return {'type': 'difficulty', 'comparison': 'exactly', 'level': level}
def is_later(ticks): return {'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': ticks}
def is_timer(timer): return {'type': 'timer', 'timer': timer, 'comparison': 'at-most', 'amount': 0}
def is_smog(location, density): return {'type': 'smog-level', 'location': location, 'comparison': 'at-most', 'amount': density}
def is_dead(name): return {'type': 'unit-health', 'unit': name, 'comparison': 'at-most', 'amount': 0}
def is_at(name, location, player=PERSON): return {'type': 'owner-of', 'unit': name, 'player': player, 'location': location}


# ---- actions

def wait(ticks): return {'type': 'wait', 'amount': ticks}
def set_value(name, amount=1, operation='set'): return {'type': 'set-variable', 'variable': name, 'operation': operation, 'amount': amount}
def set_timer(timer, ticks): return {'type': 'set-timer', 'timer': timer, 'amount': ticks}
def show_timer(timer, label): return {'type': 'show-countdown', 'timer': timer, 'label': label}
def hide_timer(): return {'type': 'hide-countdown'}
def play(sound): return {'type': 'play-sound', 'player': PERSON, 'sound': smogfront(sound)}
def ping(location): return {'type': 'minimap-ping', 'player': PERSON, 'location': location}
def look(location): return {'type': 'center-view', 'player': PERSON, 'location': location}
def mark(location, kind='safe', duration=200): return {'type': 'mark-ground', 'player': PERSON, 'location': location, 'mark': kind, 'duration': duration}
def show(location, effect, sound=None): return {'type': 'show-effect', 'player': PERSON, 'location': location, 'effect': effect, **({'sound': smogfront(sound)} if sound else {})}
def say(text): return {'type': 'display-message', 'player': PERSON, 'text': text}
def make(player, kind, location, amount=1): return {'type': 'create-units', 'player': player, 'unitType': smogfront(kind), 'location': location, 'amount': amount}
def order(player, name, destination, location=None): return {'type': 'order-units', 'player': player, **({'location': location} if location else {}), 'order': smogfront(name), 'destination': destination}
def attack(player, destination, location=None): return order(player, 'attack-move', destination, location)
def give(player, target, location=None): return {'type': 'give-units', 'player': player, **({'location': location} if location else {}), 'targetPlayer': target, 'amount': -1}
def heal(player, location, percent=100): return {'type': 'modify-units', 'player': player, 'location': location, 'property': 'health', 'amount': percent}
def set_smog(location, density): return {'type': 'set-smog', 'location': location, 'amount': density}
def add_alloy(amount, operation='add', kind='alloy'): return {'type': 'set-resource', 'player': PERSON, 'resourceKind': smogfront(kind), 'operation': operation, 'amount': amount}
def turn_computer(player, state): return {'type': 'computer', 'player': player, 'state': state}
def end(outcome): return {'type': outcome, 'player': PERSON}


class Mission:
    """One mission: its land, its units, its people and its triggers. The triggers run for the player OWNER, who takes no other part in the rules."""

    OWNER = 1

    def __init__(self, file, name, size, seed, about_english, about_korean):
        self.file = file; self.name = name; self.size = size; self.noise = random.Random(seed)
        self.ground = [['~'] * size for _ in range(size)]; self.smog = [[0] * size for _ in range(size)]; self.roads = []
        self.units = []; self.resources = []; self.decals = []; self.named = []; self.locations = []; self.taken = []
        self.triggers = []; self.variables = []; self.carried = []; self.counters = []; self.briefing = []; self.texts = {}; self.players = []; self.starts = {}; self.forces = []
        self.about = self.text('about', about_english, about_korean)
        for key, (english, korean) in PEOPLE.items(): self.text(key, english, korean)
        self.switch('over')

    # ---- texts

    def text(self, key, english, korean): self.texts[key] = {'en': english, 'ko': korean}; return '@' + key
    def new_text(self, english, korean): return self.text('text-%d' % len(self.texts), english, korean)

    def talk(self, person, english, korean, sound=None):
        """One line of a person: shown as long as it takes to read, and the trigger waits for it."""
        duration = max(70, int(len(english) * 1.25) + 34)
        return {'type': 'transmission', 'player': PERSON, 'picture': 'ui/face-' + person, 'speaker': '@' + person, 'text': self.new_text(english, korean),
                **({'sound': smogfront(sound)} if sound else {}), 'duration': duration}

    def brief(self, person, english, korean, goals=(), sound=None):
        self.briefing.append({'portrait': 'ui/person-' + person, 'speaker': '@' + person, 'text': self.new_text(english, korean), **({'sound': smogfront(sound)} if sound else {}),
                              **({'objectives': [self.new_text(*goal) for goal in goals]} if goals else {})})

    # ---- the land

    def lay_land(self, line, reach, codes='.r.h'):
        """Lays open land along a line, as wide as the reach with a ragged edge, its grounds in patches."""
        for y in range(2, self.size - 2):
            for x in range(2, self.size - 2):
                if find_distance(x + 0.5, y + 0.5, line) < reach + 0.55 * wobble(x, y):
                    self.ground[y][x] = codes[int(max(0.0, min(0.999, (wobble(x * 0.8 + 40, y * 0.8) + 2.8) / 5.6)) * len(codes))]

    def lay_place(self, x, y, reach, codes='.r..'): self.lay_land([(x, y), (x + 0.1, y)], reach, codes)

    def lay_road(self, line, broken=0.15):
        self.roads.append(line)
        for y in range(2, self.size - 2):
            for x in range(2, self.size - 2):
                if find_distance(x + 0.5, y + 0.5, line) < 2.2 and self.ground[y][x] != '~' and self.noise.random() >= broken: self.ground[y][x] = 'p'

    def level(self, left, top, width, height, code='p'):
        for y in range(top, top + height):
            for x in range(left, left + width): self.ground[y][x] = code

    def lay_smog(self, left, top, width, height, level=9):
        """Fills a rectangle with standing smog that thins at a ragged edge."""
        for y in range(max(0, top - 2), min(self.size, top + height + 2)):
            for x in range(max(0, left - 2), min(self.size, left + width + 2)):
                inside = min(x - left, left + width - 1 - x, y - top, top + height - 1 - y) + 0.5 * wobble(x * 1.7, y * 1.7)
                self.smog[y][x] = max(self.smog[y][x], level if inside >= 0 else 5 if inside >= -1 and level > 5 else 3 if inside >= -2 else 0)

    # ---- units and places

    def unit(self, kind, slot, x, y, name=None):
        unit = {'type': smogfront(kind), 'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)}
        if name: self.named.append({'name': name, **unit})
        else: self.units.append(unit)

    def group(self, kinds, slot, x, y, columns=3):
        for index, kind in enumerate(kinds): self.unit(kind, slot, x + (index % columns - (columns - 1) / 2) * 1.4, y + index // columns * 1.4)

    def build(self, kind, slot, left, top, name=None):
        """Places a building on level ground by its left and top cell."""
        foot = UNITS[kind]['footprint']; width, height = foot['width'], foot['height']; self.level(left - 1, top - 1, width + 2, height + 2)
        self.taken.append((left + width / 2, top + height / 2, max(width, height) / 2 + 1)); self.unit(kind, slot, left + width / 2, top + height / 2, name)

    def husks(self, x, y, offsets=HUSKS, amount=3000):
        for right, down in offsets:
            self.resources.append({'type': smogfront('husk'), 'kind': smogfront('alloy'), 'amount': amount, 'x': round((x + right) * CELL), 'y': round((y + down) * CELL)})
            self.taken.append((x + right, y + down, 2)); self.level(int(x + right - 2), int(y + down - 2), 4, 4, 'r')

    def device(self, kind, left, top):
        foot = UNITS[kind]['footprint']; self.level(left - 1, top - 1, foot['width'] + 2, foot['height'] + 2, '.'); self.taken.append((left + foot['width'] / 2, top + foot['height'] / 2, 3))
        self.unit(kind, NEUTRAL, left + foot['width'] / 2, top + foot['height'] / 2)

    def place(self, name, x, y, width, height=None):
        """A named place around a middle."""
        height = height or width
        self.locations.append({'name': name, 'left': max(0, round((x - width / 2) * CELL)), 'top': max(0, round((y - height / 2) * CELL)),
                               'right': min(self.size * CELL - 1, round((x + width / 2) * CELL)), 'bottom': min(self.size * CELL - 1, round((y + height / 2) * CELL))})
        return name

    # ---- players and values

    def player(self, slot, faction, force, controller='computer', name=None, alloy=0, start=None):
        self.players.append({'slot': slot, 'controller': controller, 'faction': faction, 'force': force, **({'name': name} if name else {}), 'startResources': alloy, 'startUnits': False})
        self.starts[slot] = start

    def force(self, english, korean): self.forces.append({'name': self.new_text(english, korean), 'alliedVictory': True, 'sharedVision': True})
    def number(self, name, start=0, carried=False): self.variables.append({'name': name, 'scope': 'game', 'value': start}); self.carried += [name] * carried; return name
    def switch(self, name, carried=False): return self.number(name, 0, carried)
    def count(self, name, event, kind=None, slot=PERSON): self.number(name); self.counters.append({'variable': name, 'event': event, **({'unitType': smogfront(kind)} if kind else {}), 'slot': slot}); return name

    # ---- triggers

    def when(self, conditions, actions, repeating=False, comment=None):
        self.triggers.append({'players': [self.OWNER], **({'repeating': True} if repeating else {}), 'conditions': conditions, 'actions': ([{'type': 'comment', 'text': comment}] if comment else []) + actions})

    def when_level(self, conditions, create, repeating=False):
        """A trigger for each difficulty; what it does is made from the index of the difficulty."""
        for index, level in enumerate(LEVELS):
            actions = create(index)
            if actions: self.when(conditions + [is_level(level)], actions, repeating)

    def send(self, conditions, player, groups, destination):
        """Units that appear at places and attack: groups of (place, kind, amounts by difficulty)."""
        def create(level):
            made = [make(player, kind, place, amounts[level]) for place, kind, amounts in groups if amounts[level] > 0]; places = sorted({action['location'] for action in made})
            return made + [wait(2)] + [attack(player, destination, place) for place in places]
        self.when_level(conditions, create)

    def steps(self, steps, extras=((), ('', ''))):
        """The main objectives one after the other, each as (goal, conditions that finish it, what happens then), with a line about an optional
        objective: its variable, which counts from 0, and the line for each of its values."""
        variable, lines = extras if extras[0] else (None, (('', ''),)); self.number('step'); self.number('shown', -1)
        for number, (goal, conditions, actions) in enumerate(steps):
            for value, line in enumerate(lines):
                shown = number * len(lines) + value; text = self.new_text(goal[0] + ('\n' + line[0] if line[0] else ''), goal[1] + ('\n' + line[1] if line[1] else ''))
                self.when([is_value('step', number), is_clear('over')] + ([is_value(variable, value)] if variable else []) + [{'type': 'variable', 'variable': 'shown', 'comparison': 'at-most', 'amount': shown - 1}],
                          [set_value('shown', shown), {'type': 'objectives', 'player': PERSON, 'text': text}], True)
            if conditions is not None: self.when([is_value('step', number), is_clear('over')] + conditions, [set_value('step', number + 1), play(GOOD)] + actions)

    def lose(self, conditions, english, korean, person, line):
        """The mission is lost: the text of the objectives and the last line of a person."""
        self.when([is_later(40), is_clear('over')] + conditions, [set_value('over'), hide_timer(), {'type': 'objectives', 'player': PERSON, 'text': self.new_text(english, korean)}, self.talk(person, *line, sound=ALERT), wait(20), end('defeat')])

    def win(self, actions): return [set_value('over'), hide_timer()] + actions + [wait(20), end('victory')]

    # ---- the look

    def scatter(self, lines, ruins=0, step=5, kinds=RUINS, clear=()):
        """Closed old buildings beside the roads, off everything the mission uses, and stains, craters and debris on the ground. The
        buildings stay off the circles of clear, each (x, y, reach), such as the bases of a computer that builds."""
        kept = [((place['left'] + place['right']) / 2 / CELL, (place['top'] + place['bottom']) / 2 / CELL, 2.5) for place in self.locations if place['right'] - place['left'] <= 9 * CELL]
        kept += [(unit['x'] / CELL, unit['y'] / CELL, 2) for unit in self.units + self.named] + self.taken + [(*self.starts[PERSON], 12), *clear]; done = 0
        for _ in range(6000):
            if done == ruins: break
            line = self.noise.choice(lines); index = self.noise.randrange(len(line) - 1); share = self.noise.random(); (ax, ay), (bx, by) = line[index], line[index + 1]; kind = self.noise.choice(kinds)
            foot = UNITS[kind]['footprint']; half = max(foot['width'], foot['height']) / 2; left = round(ax + share * (bx - ax) + self.noise.uniform(-11, 11)); top = round(ay + share * (by - ay) + self.noise.uniform(-11, 11))
            x, y = left + foot['width'] / 2, top + foot['height'] / 2
            if min(find_distance(x, y, other) for other in self.roads) < half + 3.4 or any(math.hypot(x - px, y - py) < half + reach + 2.4 for px, py, reach in kept): continue
            cells = [(column, row) for row in range(top - 1, top + foot['height'] + 1) for column in range(left - 1, left + foot['width'] + 1)]
            if any(not (0 <= column < self.size and 0 <= row < self.size) or self.ground[row][column] == '~' for column, row in cells): continue
            for column, row in cells: self.ground[row][column] = 'h'
            self.unit(kind, NEUTRAL, x, y); self.decal('stain-rust', x, y + half * 0.6, 0.7); kept.append((x, y, half)); done += 1
        for line in lines:
            for (ax, ay), (bx, by) in zip(line, line[1:]):
                for index in range(int(math.hypot(bx - ax, by - ay) / step)):
                    share = (index + self.noise.random()) * step / math.hypot(bx - ax, by - ay); x = ax + share * (bx - ax) + self.noise.uniform(-5, 5); y = ay + share * (by - ay) + self.noise.uniform(-5, 5)
                    if 0 <= x < self.size and 0 <= y < self.size and self.ground[int(y)][int(x)] != '~':
                        self.decal(self.noise.choice(('stain-oil', 'debris', 'crater-1', 'stain-rust', 'scorch-small-1', 'crater-3', 'scorch-small-3')), x, y, self.noise.uniform(0.6, 1.1))

    def decal(self, picture, x, y, scale=1.0): self.decals.append({'picture': 'decals/' + picture, 'x': round(x * CELL), 'y': round(y * CELL), 'scale': round(scale * 100)})

    # ---- the file

    def write(self, folder):
        source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
        map_file = {'format': 'sc4j-map', 'version': 1, 'name': self.name, 'tileset': 'smogland',
                    'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': self.size, 'rows': self.size, 'walkDivisions': 4},
                    'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in self.ground]}, 'neutralSlot': NEUTRAL,
                    'startLocations': [{'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)} for slot, (x, y) in sorted(self.starts.items())],
                    'units': self.units, 'resources': self.resources, 'victory': 'none', 'locations': self.locations, 'triggers': self.triggers,
                    'info': {'mode': 'custom', 'description': self.about, 'author': 'Fog of War Labs', 'economy': True}, 'texts': self.texts, 'forces': self.forces, 'players': self.players,
                    'variables': self.variables, 'carried': self.carried, 'counters': self.counters, 'namedUnits': self.named, 'briefing': self.briefing,
                    'smog': {'rows': [''.join(map(str, row)) for row in self.smog]}, 'decals': self.decals}
        groundtiles.lay_tiles(map_file)
        with open(os.path.join(folder, self.file), 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2, ensure_ascii=False) + '\n')
        print('%s: %d triggers, %d places, %d units' % (self.name, len(self.triggers), len(self.locations), len(self.units) + len(self.named)))
