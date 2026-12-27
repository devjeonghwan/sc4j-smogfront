# Makes the map file of the custom map Pall Runner: python assets/maps/pall_runner.py [out.json]
# Default: src/main/resources/smogfront/maps/pall-runner.json. The file is made from here only, so a change made to it by hand is lost.
#
# Places are in cells, x to the right and y down, as rectangles (left, top, width, height). Times are in ticks, 20 a second.
#
# The course runs once round the map and ends in the middle: rooms 1 to 3 along the top, 4 to 6 down the right side, 7 and 8 along the bottom,
# 9 to 11 up the left side, 12 round the heart. Every room starts at a checkpoint of plating and fits the screen at the usual zoom.
#
# The dangers of a room are the events of one timeline (Timeline) that one trigger of the plant plays over and over, so what belongs together
# never drifts apart. A zone (add_zone) is a location with a switch: while the switch is set, a runner whose Runt is in the location loses it.
# Every zone is announced on the ground before its switch is set.
#
# The numbers the timings come from (content.json): the Runt drives 2510 / 256 = 9.8 world units a tick, 0.306 cells, and is at full speed after 5
# ticks; its box reaches 11 units from its centre. Four cells take 13 ticks from full speed and 16 from a stand. Ram and Scrubber drive half as
# fast, 0.155 cells a tick. scenario/RunnerScenarios proves with a driver of 80 percent of the speed that every room can be passed.
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

SIZE = 96; CELL = 32; PLANT = 6; NEUTRAL = 7; RUNNERS = list(range(6)); LIVES = 20
RUNT = 'smogfront:runt'; RAM = 'smogfront:ram'; SCRUBBER = 'smogfront:scrubber'
FULL = 230             # the density of a deadly zone
LEAD = 6               # smog is let out this many ticks before it is deadly, as the haze takes that long to show
SHELL_SOUND = 'smogfront:weapons/zenith-impact'; STACK_SOUND = 'smogfront:mechanisms/stack-start'

ROOMS = [('First Breath', '첫 숨'), ('Shellfall', '포탄밭'), ('Drift', '흐름'), ('Two Ways', '두 갈래'), ('The Yard', '차량 기지'),
         ('Clean Air', '맑은 공기'), ('Burst Main', '터진 배관'), ('Shelter', '대피소'), ('Four Lanes', '네 갈래 길'), ('Late Shift', '야간 근무'),
         ('The Flue', '굴뚝길'), ('The Heart', '심장부')]

ground = [['~'] * SIZE for _ in range(SIZE)]; path = [[False] * SIZE for _ in range(SIZE)]
locations = []; triggers = []; variables = []; units = []; decals = []; checkpoints = {}; views = {}
noise = random.Random(12)


# ---- the ground

def lay(rect, codes='r', course=True):
    """Lays ground on a rectangle: one code, or several that take turns in patches."""
    left, top, width, height = rect
    for y in range(top, top + height):
        for x in range(left, left + width):
            ground[y][x] = codes[int((math.sin(x * 0.9 + y * 0.35) + math.sin(y * 1.1 - x * 0.4) + 2) / 4.001 * len(codes))]
            path[y][x] |= course

def add_decal(picture, x, y, scale=1.0):
    decals.append({'picture': 'decals/' + picture, 'x': round(x * CELL), 'y': round(y * CELL), 'scale': round(scale * 100)})

def add_prop(kind, x, y, slot=NEUTRAL):
    units.append({'type': 'smogfront:' + kind, 'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)})

def add_stack(left, top):
    """A dead smokestack on its own footing beside the course."""
    lay((left, top, 3, 3), 'h', False); add_prop('stack-stopped', left + 1.5, top + 1.5); add_decal('stain-rust', left + 1.5, top + 2.3, 0.6)


# ---- locations, variables and triggers

def add_location(name, rect):
    left, top, width, height = rect
    locations.append({'name': name, 'left': round(left * CELL), 'top': round(top * CELL), 'right': round((left + width) * CELL),
                      'bottom': round((top + height) * CELL)})
    return name

def add_switch(name): variables.append({'name': name, 'scope': 'game', 'value': 0}); return name

def add_trigger(players, conditions, actions, repeating=False):
    trigger = {'players': players}
    if repeating: trigger['repeating'] = True
    trigger['conditions'] = conditions; trigger['actions'] = actions; triggers.append(trigger)

def is_set(variable, state='set'): return {'type': 'switch', 'variable': variable, 'state': state}
def is_value(variable, comparison, amount): return {'type': 'variable', 'variable': variable, 'comparison': comparison, 'amount': amount}
def has_units(comparison, amount, location=None, player='current', kind=RUNT):
    condition = {'type': 'unit-count', 'player': player, 'unitType': kind}
    if location: condition['location'] = location
    condition.update(comparison=comparison, amount=amount); return condition
def wait(ticks): return {'type': 'wait', 'amount': ticks}
def set_switch(variable, state): return {'type': 'set-variable', 'variable': variable, 'operation': 'set', 'amount': int(state)}
def set_smog(location, density): return {'type': 'set-smog', 'location': location, 'amount': density, 'instant': True}
def mark(location, kind, duration): return {'type': 'mark-ground', 'location': location, 'mark': kind, 'duration': duration, 'player': 'all'}
def show(location, effect, sound=None):
    action = {'type': 'show-effect', 'location': location, 'effect': effect}
    if sound: action['sound'] = sound
    action['player'] = 'all'; return action

def add_kill(conditions, location):
    """A runner whose Runt is in the location while the conditions hold loses it and a life."""
    add_trigger(RUNNERS, conditions + [has_units('at-least', 1, location)],
                [{'type': 'kill-units', 'player': 'current', 'unitType': RUNT, 'location': location, 'amount': -1},
                 {'type': 'set-variable', 'variable': 'lives', 'operation': 'subtract', 'amount': 1}], True)

def add_zone(name, rect, shelters=()):
    """A location that is deadly while the switch of its name is set, but not in the shelters."""
    add_location(name, rect); add_switch(name)
    add_kill([is_set(name)] + [has_units('at-most', 0, shelter) for shelter in shelters], name)
    return name

def add_checkpoint(room, pad, spawn, view):
    """The start of a room: its plating, where its Runts come in, and the middle of the view of the room."""
    lay(pad, 'p'); left, top, width, height = pad
    checkpoints[room] = add_location('checkpoint-%d' % room, pad); add_location('start-%d' % room, (spawn[0] - 1, spawn[1] - 1, 2, 2))
    views[room] = add_location('view-%d' % room, (view[0] - 1, view[1] - 1, 2, 2))


class Timeline:
    """The events of one trigger of the plant that starts over after a number of ticks."""
    def __init__(self, period): self.period = period; self.events = []

    def at(self, tick, *actions):
        for action in actions: self.events.append((tick % self.period, len(self.events), action))

    def smoke(self, zone, tick, hot, sound=None, parts=()):
        """Lets smoke billow over a zone as long as it is deadly, only over its parts if it has shelters, and sounds once."""
        areas = [add_location('%s-smoke-%d' % (zone, index), part) for index, part in enumerate(parts, 1)] or [zone]
        for start in range(0, hot, 16): self.at(tick + start, *[show(area, 'smoke', sound if not start and area == areas[0] else None) for area in areas])

    def pulse(self, zone, tick, warning, hot, sound=None):
        """Announces a zone at a tick, makes it deadly after the warning and clear again after the hot time."""
        self.at(tick, mark(zone, 'warning', warning)); self.at(tick + warning, set_switch(zone, True), mark(zone, 'danger', hot))
        self.smoke(zone, tick + warning, hot, sound); self.at(tick + warning - LEAD, set_smog(zone, FULL)); self.at(tick + warning + hot, set_smog(zone, 0))
        self.at(tick + warning + hot, set_switch(zone, False))

    def shell(self, zone, tick, fall, sound=True):
        """Marks a zone at a tick and lets a shell fall on it."""
        self.at(tick, mark(zone, 'shell', fall)); self.at(tick + fall, set_switch(zone, True), show(zone, 'explosion-large', SHELL_SOUND if sound else None))
        self.at(tick + fall + 2, set_switch(zone, False))

    def add(self):
        actions = []; now = 0
        for tick, _, action in sorted(self.events, key=lambda event: event[:2]):
            if tick > now: actions.append(wait(tick - now)); now = tick
            actions.append(action)
        if self.period - now > 1: actions.append(wait(self.period - now - 1))
        add_trigger([PLANT], [is_set('running')], actions, True)


# ---- the rooms

def make_first_breath():
    """One: wait for a gap. Two wide bands of smog in turn, with room to stand between them."""
    lay((3, 6, 7, 9), 'p'); lay((10, 7, 20, 7), 'r.'); add_checkpoint(1, (4, 7, 6, 7), (7, 10.5), (17, 10.5))
    line = Timeline(130)
    for index, left in enumerate((14, 23)):
        zone = add_zone('breath-%d' % (index + 1), (left, 7, 4, 7)); lay((left, 7, 4, 7), 'h'); add_stack(left, 2); add_stack(left + 1, 18)
        line.pulse(zone, index * 65, 40, 45, STACK_SOUND)
    line.add()

def make_shellfall():
    """Two: read the marks. Shells fall on the cells of a chequered floor, the light ones and the dark ones in turn."""
    lay((30, 7, 38, 7), 'r.'); add_checkpoint(2, (31, 7, 5, 7), (33.5, 10.5), (46, 10.5)); lay((38, 6, 18, 9), 'm.')
    line = Timeline(72)
    for column in range(6):
        for row in range(3):
            zone = add_zone('shell-%d-%d' % (column + 1, row + 1), (38 + column * 3, 6 + row * 3, 3, 3)); odd = (column + row) % 2
            if odd: lay((38 + column * 3, 6 + row * 3, 3, 3), 'h')
            line.shell(zone, odd * 36, 30, sound=(column + row) % 4 < 2); add_decal('crater-%d' % (1 + (column + row * 2) % 3), 39.5 + column * 3, 7.5 + row * 3, 0.8)
    line.add(); add_prop('zenith-wreck', 43, 3.5); add_prop('hauler-wreck', 52, 17.4); lay((41, 2, 4, 3), 'h', False); lay((50, 16, 4, 3), 'm', False)

def make_drift():
    """Three: walk in the lee. Bands of smog drift along the way at half the speed of a Runt; the clean air between them drifts too."""
    lay((61, 8, 28, 5), 'r'); add_checkpoint(3, (60, 7, 5, 7), (62.5, 10.5), (76, 10.5)); line = Timeline(72)
    for index in range(11):
        zone = add_zone('drift-%d' % (index + 1), (66 + index * 2, 8, 2, 5)); lay((66 + index * 2, 8, 2, 5), 'hm'[index % 2])
        line.pulse(zone, index * 12, 12, 24)
    line.add()
    for left in (68, 73, 79, 85): add_stack(left, 3)
    lay((74, 15, 5, 2), 'm', False); add_prop('gantry-wreck', 76.5, 15.8)

def make_two_ways():
    """Four: choose. A short way through three quick bands, or a long way round with one slow one."""
    lay((88, 7, 5, 7), 'p'); lay((89, 14, 3, 9), 'r'); add_checkpoint(4, (87, 22, 6, 6), (90, 25), (79, 27.5))
    lay((68, 23, 19, 3), 'p'); lay((88, 28, 4, 5), '.r'); lay((69, 30, 23, 4), '.rm'); lay((64, 23, 5, 11), 'r.'); line = Timeline(56)
    for index, left in enumerate((82, 77, 72)):
        zone = add_zone('short-%d' % (index + 1), (left, 23, 3, 3)); lay((left, 23, 3, 3), 'h'); line.pulse(zone, index * 20, 14, 22); add_stack(left, 18)
    line.add(); slow = Timeline(150); zone = add_zone('long', (77, 30, 4, 4)); lay((77, 30, 4, 4), 'h'); slow.pulse(zone, 0, 40, 40); slow.add()
    add_prop('caravan-wreck', 81, 28); add_prop('smelter-wreck', 75.8, 28); lay((82, 27, 5, 2), 'h', False); lay((71, 27, 4, 2), 'h', False)

def add_ram(name, lane, first, last):
    """A Ram that drives up and down its lane; whoever it touches is crushed. The lane is wide enough for its box."""
    add_location(name + '-lane', lane); add_location(name + '-end', (last[0] - 0.5, last[1] - 0.5, 1, 1)); add_location(name, (first[0] - 1.5, first[1] - 1.5, 3, 3))
    add_prop('ram', first[0], first[1], PLANT); add_kill([], name); ram = {'player': 'current', 'unitType': RAM, 'location': name + '-lane'}
    opening.append(dict(type='order-units', **ram, order='smogfront:patrol', destination=name + '-end'))
    add_trigger([PLANT], [is_set('running')], [dict(type='move-location', **ram, destination=name), mark(name, 'danger', 1)], True)

def make_yard():
    """Five: slip past what moves. Three Rams drive up and down the yard, each in its own lane."""
    lay((64, 34, 3, 9), 'r'); add_checkpoint(5, (63, 42, 6, 6), (65.5, 45), (78, 45.5)); lay((69, 40, 21, 12), 'r.'); lay((89, 43, 5, 6), 'p')
    for index, left in enumerate((71, 77, 83)):
        lay((left, 40, 4, 12), 'm'); ends = [(left + 2, 41.6), (left + 2, 50.4)]
        if index % 2: ends.reverse()
        add_ram('ram-%d' % (index + 1), (left, 39, 4, 14), ends[0], ends[1])
        for y in (42, 46, 50): add_decal('stain-oil', left + 2, y, 0.8)
    add_prop('yard-wreck', 71, 37); add_prop('ram-wreck', 79.5, 37.2); add_prop('hauler-wreck', 85.5, 54.4); add_prop('workshop-wreck', 76, 55)
    for left, top in ((69, 35), (78, 35), (84, 53), (74, 53)): lay((left, top, 4, 4), 'h', False)

def make_clean_air():
    """Six: ride a moving safe spot. Two Scrubbers go round a ring full of smog and keep the air about them clean."""
    lay((90, 49, 3, 10), 'r'); add_checkpoint(6, (89, 58, 5, 5), (91.5, 60.5), (79, 64.5)); field = (70, 58, 19, 13)
    lay((70, 58, 19, 5), 'm'); lay((70, 66, 19, 5), 'm'); lay((70, 63, 5, 3), 'm'); lay((84, 63, 5, 3), 'm'); add_location('ring', field)
    corners = [(87.3, 60.5), (71.7, 60.5), (71.7, 68.5), (87.3, 68.5)]
    for index, (x, y) in enumerate(corners): add_location('corner-%d' % (index + 1), (x - 0.3, y - 0.3, 0.6, 0.6))
    bubbles = []; steps = [mark('ring', 'danger', 1)]
    for name, slot, corner in (('bubble-1', PLANT, 0), ('bubble-2', NEUTRAL, 2)):
        x, y = corners[corner]; add_location(name, (x - 4, y - 4, 8, 8)); add_prop('scrubber', x, y, slot); bubbles.append(name)
        steps += [{'type': 'move-location', 'player': slot, 'unitType': SCRUBBER, 'location': 'ring', 'destination': name}, mark(name, 'safe', 1)]
        for index in range(4):
            add_trigger([PLANT], [is_set('running'), has_units('at-least', 1, 'corner-%d' % (index + 1), slot, SCRUBBER)],
                        [{'type': 'order-units', 'player': slot, 'unitType': SCRUBBER, 'location': 'corner-%d' % (index + 1), 'order': 'smogfront:move',
                          'destination': 'corner-%d' % ((index + 1) % 4 + 1)}], True)
    add_trigger([PLANT], [is_set('running')], steps, True)
    add_trigger([PLANT], [is_set('running')], [set_smog('ring', FULL)] + [set_smog(name, 0) for name in bubbles] + [wait(2)], True)
    add_kill([has_units('at-most', 0, name) for name in bubbles], 'ring'); lay((75, 63, 9, 3), 'h', False); add_prop('scrubber-wreck', 77, 64.5); add_prop('gyro-wreck', 81.5, 64.5)

def make_burst_main():
    """Seven: outrun it. A burst pipe fills the way from behind, a little slower than a Runt drives."""
    lay((65, 66, 5, 5), 'p'); lay((65, 71, 3, 10), 'r'); add_checkpoint(7, (62, 80, 6, 6), (65, 83), (52.5, 84.5)); lay((46, 80, 16, 4), 'r'); lay((46, 84, 4, 6), 'r')
    lay((37, 86, 9, 4), 'r'); line = Timeline(168); strips = [(58, 80, 4, 4), (54, 80, 4, 4), (50, 80, 4, 4), (46, 80, 4, 4), (46, 84, 4, 6), (42, 86, 4, 4), (38, 86, 4, 4)]
    for index, strip in enumerate(strips):
        zone = add_zone('main-%d' % (index + 1), strip); start = 12 + index * 17; lay(strip, 'hm'[index % 2]); line.pulse(zone, start, 18, 160 - start - 18, STACK_SOUND)
    line.add(); add_stack(58, 88); add_stack(53, 88); add_stack(41, 81); add_prop('crawler-wreck', 38, 81.5); lay((35, 79, 6, 5), 'h', False)

def make_shelter():
    """Eight: run from shelter to shelter. The whole floor fills with smog in a steady beat; three plates stay clean."""
    add_checkpoint(8, (32, 85, 6, 5), (34.5, 87.5), (21.5, 84.5)); lay((9, 80, 23, 10), 'r.m'); lay((4, 79, 5, 6), 'p'); shelters = []
    for index, rect in enumerate(((21, 80, 3, 3), (13, 86, 4, 4))): lay(rect, 'p'); shelters.append(add_location('shelter-%d' % (index + 1), rect))
    zone = add_zone('floor', (9, 80, 23, 10), shelters); line = Timeline(110)
    line.at(0, mark(zone, 'warning', 26)); line.at(20, set_smog(zone, FULL), *[set_smog(shelter, 0) for shelter in shelters])
    line.at(26, set_switch(zone, True), mark(zone, 'danger', 40)); line.smoke(zone, 26, 40, STACK_SOUND, ((9, 80, 12, 6), (24, 80, 8, 6), (17, 86, 15, 4))); line.at(66, set_switch(zone, False), set_smog(zone, 0))
    line.at(0, *[mark(shelter, 'safe', 66) for shelter in shelters]); line.add()
    for left in (11, 17, 26): add_stack(left, 75)
    lay((9, 92, 24, 3), 'h', False); add_prop('crawler-wreck', 31, 93.5); add_prop('tap-wreck', 18, 93.2); add_prop('smelter-wreck', 24.5, 93.2)

def make_four_lanes():
    """Nine: be in the right lane. Rows of shells come down the way; each row leaves one of four lanes open."""
    lay((4, 68, 3, 11), 'r'); add_checkpoint(9, (3, 60, 6, 8), (5.5, 64), (17, 64)); lay((9, 58, 18, 12), '.r'); lay((27, 60, 6, 8), 'p'); gaps = (1, 3, 0, 2); line = Timeline(256)
    for column in range(6):
        for row in range(4):
            zone = add_zone('lane-%d-%d' % (row + 1, column + 1), (9 + column * 3, 58 + row * 3, 3, 3))
            if row % 2: lay((9 + column * 3, 58 + row * 3, 3, 3), 'm')
            for wave, gap in enumerate(gaps):
                if gap != row: line.shell(zone, wave * 64 + (5 - column) * 14, 24, sound=(row + wave) % 3 == 0)
            if (row + column) % 2: add_decal('scorch-small-%d' % (1 + (row + column) % 3), 10.5 + column * 3, 59.5 + row * 3)
    line.add(); add_prop('zenith-wreck', 12, 55.5); add_prop('garrison-locked', 21.5, 73.5); lay((10, 54, 4, 3), 'h', False); lay((19, 72, 5, 3), 'h', False)

def make_late_shift():
    """Ten: both at once. A Ram before and a Ram behind, and two quick bands between them."""
    lay((29, 53, 3, 7), 'r'); add_checkpoint(10, (27, 43, 6, 6), (30, 46), (17.5, 46)); lay((8, 41, 19, 10), 'r.'); lay((3, 43, 5, 6), 'p'); lay((29, 49, 3, 4), 'r'); line = Timeline(60)
    for index, (left, width) in enumerate(((18, 3), (14, 2))):
        zone = add_zone('shift-%d' % (index + 1), (left, 41, width, 10)); lay((left, 41, width, 10), 'h'); line.pulse(zone, index * 30, 14, 22); add_stack((20, 13)[index], 36)
    line.add(); lay((13, 53, 9, 3), 'm', False); add_prop('ram-wreck', 19.5, 54); add_prop('picket-wreck', 15, 54)
    for index, left in enumerate((23, 8)):
        lay((left, 40, 4, 12), 'm'); ends = [(left + 2, 41.6), (left + 2, 50.4)]
        if index: ends.reverse()
        add_ram('ram-%d' % (index + 4), (left, 39, 4, 14), ends[0], ends[1])
        for y in (43, 48): add_decal('stain-oil', left + 2, y, 0.8)

def make_flue():
    """Eleven: step aside. Bursts of smog come down a narrow flue; the bays beside it are safe until a shell falls on them."""
    lay((3, 32, 3, 11), 'r'); add_checkpoint(11, (3, 26, 6, 6), (6, 29), (19, 29)); lay((9, 27, 22, 4), 'm'); lay((31, 26, 5, 6), 'p'); line = Timeline(70)
    for index in range(11):
        zone = add_zone('flue-%d' % (index + 1), (9 + index * 2, 27, 2, 4)); lay((9 + index * 2, 27, 2, 4), 'hm'[index % 2]); line.pulse(zone, (10 - index) * 4, 14, 14)
    for index, (left, top) in enumerate(((12, 24), (17, 31), (22, 24))):
        lay((left, top, 3, 3), 'r'); zone = add_zone('bay-%d' % (index + 1), (left, top, 3, 3)); line.shell(zone, (10 - (left - 9) // 2) * 4 + 14 + 14 + 8, 20)
    line.add(); add_stack(17, 22); add_prop('gleaner-wreck', 13.5, 33); add_prop('jack-wreck', 24.5, 33); add_stack(27, 22)

def make_heart():
    """Twelve: all of it, round the heart. Drifting bands with shells in their lee, a floor that fills in a beat, and the last door."""
    lay((36, 28, 4, 9), 'r'); add_checkpoint(12, (35, 35, 6, 5), (38, 37.5), (48.5, 42.5)); lay((35, 40, 26, 4), 'r'); lay((58, 40, 3, 17), 'p'); lay((40, 53, 18, 4), 'r')
    drift = Timeline(80)
    for index in range(9):
        zone = add_zone('heart-%d' % (index + 1), (40 + index * 2, 40, 2, 4)); lay((40 + index * 2, 40, 2, 4), 'hm'[index % 2]); drift.pulse(zone, index * 10, 14, 24)
    for index in range(3):
        for side in range(2):
            zone = add_zone('heart-shell-%d-%d' % (index + 1, side + 1), (42 + index * 6, 40 + side * 2, 2, 2))
            drift.shell(zone, index * 30 + (52 if side == index % 2 else 88), 20)
    drift.add(); beat = Timeline(96); shelter = add_location('heart-shelter', (50, 53, 2, 4)); lay((50, 53, 2, 4), 'p'); zone = add_zone('heart-floor', (43, 53, 15, 4), [shelter])
    beat.at(0, mark(zone, 'warning', 22), mark(shelter, 'safe', 56)); beat.at(16, set_smog(zone, FULL), set_smog(shelter, 0))
    beat.at(22, set_switch(zone, True), mark(zone, 'danger', 34)); beat.smoke(zone, 22, 34, STACK_SOUND, ((43, 53, 7, 4), (52, 53, 6, 4))); beat.at(56, set_switch(zone, False), set_smog(zone, 0))
    door = add_zone('heart-door', (40, 49, 3, 4)); lay((40, 46, 3, 7), 'h'); beat.pulse(door, 40, 14, 30)
    lay((43, 46, 6, 5), 'p'); add_location('goal', (45, 46, 4, 5)); beat.at(0, mark('goal', 'safe', 96)); beat.add()
    add_location('heart-turn', (58, 46, 3, 2)); add_location('heart-view', (48, 49.5, 2, 2))
    add_trigger(RUNNERS, [has_units('at-least', 1, 'heart-turn')], [{'type': 'center-view', 'player': 'current', 'location': 'heart-view'}, wait(40)], True)
    lay((49, 46, 6, 5), 'h'); add_prop('dome-locked', 51.5, 48.5)


# ---- the rules of the race

def add_rules():
    for name, scope, start in (('room', 'player', 1), ('lives', 'player', LIVES), ('time', 'player', 0)): variables.append({'name': name, 'scope': scope, 'value': start})
    for name, scope in (('running', 'game'), ('racing', 'player')): variables.append({'name': name, 'scope': scope, 'value': 0})
    relations = [{'type': 'set-relation', 'player': 'current', 'otherPlayer': other, 'relation': 'neutral'} for other in RUNNERS + [PLANT]]
    add_trigger(RUNNERS + [PLANT], [{'type': 'always'}], [{'type': 'comment', 'text': 'Nobody fights: the race is decided by the course.'}] + relations)
    add_trigger([PLANT], [{'type': 'always'}], [{'type': 'comment', 'text': 'The plant drives every danger, so all runners meet the same ones.'}, {'type': 'computer', 'player': PLANT, 'state': 'off'}]
                + opening + [{'type': 'leaderboard', 'title': '@progress', 'source': 'variable', 'variable': 'room', 'goal': 12, 'player': {'type': 'force', 'force': 1}}, set_switch('running', True)])
    add_trigger(RUNNERS, [{'type': 'always'}], [{'type': 'reveal-map', 'player': 'current', 'state': 'on'}, {'type': 'objectives', 'player': 'current', 'text': '@room-1'}]
                + enter(1) + [{'type': 'transmission', 'player': 'current', 'portrait': RUNT, 'text': '@intro', 'duration': 160, 'wait': False},
                              {'type': 'set-variable', 'variable': 'racing', 'operation': 'set', 'amount': 1}])
    add_trigger(RUNNERS, [is_set('racing')], [wait(19), {'type': 'set-variable', 'variable': 'time', 'operation': 'add', 'amount': 1}], True)
    add_trigger([PLANT], [is_set('running')], [wait(300), {'type': 'remove-units', 'player': NEUTRAL, 'unitType': 'smogfront:runt-wreck', 'amount': -1}], True)
    for room in range(1, 13):
        add_trigger(RUNNERS, [is_set('racing'), is_value('room', 'exactly', room), is_value('lives', 'at-least', 1), has_units('at-most', 0)], [wait(20)] + enter(room), True)
    for room in range(2, 13):
        add_trigger(RUNNERS, [is_value('room', 'at-most', room - 1), has_units('at-least', 1, checkpoints[room])],
                    [{'type': 'set-variable', 'variable': 'room', 'operation': 'set', 'amount': room}, {'type': 'objectives', 'player': 'current', 'text': '@room-%d' % room},
                     {'type': 'center-view', 'player': 'current', 'location': views[room]}, {'type': 'mark-ground', 'location': checkpoints[room], 'mark': 'safe', 'duration': 40, 'player': 'current'},
                     {'type': 'play-sound', 'player': 'current', 'sound': 'smogfront:mechanisms/deploy'}, {'type': 'display-message', 'player': 'current', 'text': '@reached'}])
    add_trigger(RUNNERS, [is_set('racing'), is_value('lives', 'at-most', 0)],
                [{'type': 'set-variable', 'variable': 'racing', 'operation': 'set', 'amount': 0}, {'type': 'objectives', 'player': 'current', 'text': '@out'},
                 {'type': 'display-message', 'player': 'current', 'text': '@out-message'}, {'type': 'defeat', 'player': 'current'}])
    add_trigger(RUNNERS, [is_value('room', 'exactly', 12), has_units('at-least', 1, 'goal')],
                [{'type': 'set-variable', 'variable': 'racing', 'player': {'type': 'force', 'force': 1}, 'operation': 'set', 'amount': 0}, {'type': 'objectives', 'player': {'type': 'force', 'force': 1}, 'text': '@over'},
                 {'type': 'display-message', 'player': {'type': 'force', 'force': 1}, 'text': '@over-message'}, {'type': 'objectives', 'player': 'current', 'text': '@won'},
                 {'type': 'display-message', 'player': 'current', 'text': '@won-message'}, {'type': 'victory', 'player': 'current'}, {'type': 'defeat', 'player': {'type': 'force', 'force': 1}}])

def enter(room):
    """Puts a new Runt of the current runner on a checkpoint, selected and in view."""
    return [{'type': 'create-units', 'player': 'current', 'unitType': RUNT, 'location': 'start-%d' % room, 'amount': 1}, {'type': 'center-view', 'player': 'current', 'location': views[room]},
            {'type': 'mark-ground', 'location': checkpoints[room], 'mark': 'safe', 'duration': 30, 'player': 'current'}, {'type': 'select-units', 'player': 'current', 'unitType': RUNT}]


# ---- the land about the course

def make_land():
    """Dry ground that nobody reaches, where the course leaves room for it: the course keeps a moat of sludge."""
    def hills(x, y): return math.sin(x * 0.31 + 1) + math.sin(y * 0.27 + 2) + math.sin((x + y) * 0.19) + 0.7 * math.sin((x - 2 * y) * 0.23)
    near = [[any(path[row][column] for row in range(max(0, y - 2), min(SIZE, y + 3)) for column in range(max(0, x - 2), min(SIZE, x + 3))) for x in range(SIZE)] for y in range(SIZE)]
    for y in range(SIZE):
        for x in range(SIZE):
            if ground[y][x] == '~' and not near[y][x] and hills(x, y) > -0.6: ground[y][x] = 'h' if hills(x, y) < 0.3 else 'm' if hills(x, y) < 1.2 else 'r'


def clear_moats():
    """Leaves no strip of sludge that is one cell wide, which the ground's tiles cannot draw: a footing or dry ground beside a way draws back."""
    def is_way(x, y): return 0 <= x < SIZE and 0 <= y < SIZE and path[y][x]
    for y in range(SIZE):
        for x in range(SIZE):
            if ground[y][x] != '~' and not path[y][x] and any(is_way(x + step, y) or is_way(x, y + step) for step in range(-2, 3)): ground[y][x] = '~'
    for y in range(1, SIZE - 1):
        for x in range(1, SIZE - 1):
            for dx, dy in ((1, 0), (0, 1)):
                if ground[y][x] == '~' and ground[y - dy][x - dx] != '~' and ground[y + dy][x + dx] != '~':
                    if path[y - dy][x - dx] and path[y + dy][x + dx]: print('two ways are one cell apart at', x, y)
                    else: ground[y][x] = 'h'


def make_texts():
    panel = ('{name}\nRoom %d of 12\nLives {lives}\nTime {time:time}', '{name}\n방 %d / 12\n목숨 {lives}\n시간 {time:time}'); texts = {}
    texts['about'] = ('Drive one Runt through twelve rooms of a dead plant. The first one through wins.', '런트 한 대로 멈춘 공장의 방 열두 개를 지나세요. 먼저 끝까지 가면 이깁니다.')
    texts['runners'] = ('Runners', '주자'); texts['plant'] = ('The Plant', '공장'); texts['progress'] = ('Room', '방')
    texts['intro'] = ('Twelve rooms. Marked ground kills when its time is up. Plating is safe.', '방은 열두 개입니다. 표시된 바닥은 시간이 다 되면 위험합니다. 철판 위는 안전합니다.')
    texts['reached'] = ('Checkpoint reached. Time {time:time}', '체크포인트 도착. 시간 {time:time}')
    texts['out'] = ('Out of lives.\nYou reached room {room}.\nTime {time:time}', '목숨을 다 썼습니다.\n방 {room}까지 갔습니다.\n시간 {time:time}')
    texts['out-message'] = ('You are out of lives.', '목숨을 다 썼습니다.')
    texts['over'] = ('The race is over.\nYou reached room {room}.', '경주가 끝났습니다.\n방 {room}까지 갔습니다.'); texts['over-message'] = ('A runner reached the heart.', '한 주자가 심장부에 도착했습니다.')
    texts['won'] = ('You made it.\nTime {time:time}\nLives left {lives}', '통과했습니다.\n시간 {time:time}\n남은 목숨 {lives}'); texts['won-message'] = ('All twelve rooms in {time:time}.', '방 열두 개를 {time:time}에 지났습니다.')
    for room, (english, korean) in enumerate(ROOMS, 1): texts['room-%d' % room] = (panel[0].replace('{name}', english) % room, panel[1].replace('{name}', korean) % room)
    return {key: {'en': english, 'ko': korean} for key, (english, korean) in texts.items()}


opening = []
for make in (make_first_breath, make_shellfall, make_drift, make_two_ways, make_yard, make_clean_air, make_burst_main, make_shelter, make_four_lanes, make_late_shift, make_flue, make_heart): make()
add_rules(); make_land(); clear_moats()
source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
map_file = {'format': 'sc4j-map', 'version': 1, 'name': 'Pall Runner', 'tileset': 'smogland', 'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': SIZE, 'rows': SIZE, 'walkDivisions': 4},
            'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in ground]}, 'neutralSlot': NEUTRAL,
            'startLocations': [{'slot': slot, 'x': round((5.5 + slot % 3 * 1.5) * CELL), 'y': round((9.5 + slot // 3 * 2) * CELL)} for slot in RUNNERS] + [{'slot': PLANT, 'x': 49 * CELL, 'y': 46 * CELL}],
            'units': units, 'resources': [], 'victory': 'none', 'locations': locations, 'triggers': triggers,
            'info': {'mode': 'custom', 'description': '@about', 'author': 'Fog of War Labs', 'economy': False}, 'texts': make_texts(),
            'forces': [{'name': '@runners', 'alliedVictory': False, 'sharedVision': True}, {'name': '@plant', 'alliedVictory': False, 'sharedVision': False}],
            'players': [{'slot': slot, 'controller': 'human', 'faction': 'smogfront:faber', 'force': 1, 'startResources': 0, 'startUnits': False} for slot in RUNNERS]
                       + [{'slot': PLANT, 'controller': 'computer', 'faction': 'smogfront:seren', 'force': 2, 'name': '@plant', 'startResources': 0, 'startUnits': False}],
            'variables': variables, 'decals': decals}
groundtiles.lay_tiles(map_file)
target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps', 'pall-runner.json')
with open(target, 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2, ensure_ascii=False) + '\n')
print('%s: %d triggers, %d locations, %d units' % (map_file['name'], len(triggers), len(locations), len(units)))
