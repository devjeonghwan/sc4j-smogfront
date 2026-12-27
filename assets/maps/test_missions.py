# TEST CONTENT, not missions of the game. Makes the maps of the test campaign (campaigns/test.json), two small missions that only prove that the
# campaign works: python assets/maps/test_missions.py [folder]. The game shows them only when it is started with the campaign "test".
# Default folder: src/main/resources/smogfront/maps. The files are made from here only, so a change made to them by hand is lost.
#
# Test Mission 1: bring a squad past two enemy groups to a marked place; lost when the squad is. It carries on how many units are left (strength,
# 1 to 3) and whether the squad took the depot beside the road (depot), which also chooses Test Mission 3 as the next one.
# Test Mission 2: hold a place for 90 seconds. The squad is as large as the carried strength says, the depot adds a Bulwark, and the difficulty says how
# many enemies come. Test Mission 3 is the same map.
#
# Places are in cells, x to the right and y down. Times are in ticks, 20 a second.
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import groundtiles

SIZE = 64; CELL = 32; PERSON = 0; ENEMY = 1; NEUTRAL = 7
WARDEN, BULWARK, PROCTOR, PROWLER, HARPOONER = ('smogfront:' + name for name in ('warden', 'bulwark', 'proctor', 'prowler', 'harpooner'))
HORN = 'smogfront:mechanisms/stack-start'; ALERT = 'smogfront:abilities/rouse'; GOOD = 'smogfront:mechanisms/stance-set'
HOLD_TICKS = 1800        # how long Test Mission 2 has to be held
WAVE_TICKS = 400         # the time between two waves


class Mission:
    """One map with its land, its units and its triggers."""

    def __init__(self, name, about_english, about_korean):
        self.name = name; self.ground = [['~'] * SIZE for _ in range(SIZE)]; self.units = []; self.locations = []; self.triggers = []; self.variables = []
        self.carried = []; self.briefing = []; self.texts = {}; self.starts = []; self.noise = random.Random(3)
        self.about = self.add_text('about', about_english, about_korean)

    def add_text(self, key, english, korean): self.texts[key] = {'en': english, 'ko': korean}; return '@' + key

    def lay_land(self, line, reach, codes):
        for y in range(2, SIZE - 2):
            for x in range(2, SIZE - 2):
                wobble = math.sin(x * 0.42 + y * 0.17) + math.sin(y * 0.51 - x * 0.23 + 1.3) + 0.8 * math.sin((x + y) * 0.13 + 0.7)
                if find_distance(x + 0.5, y + 0.5, line) < reach + 0.5 * wobble: self.ground[y][x] = codes[int(max(0.0, min(0.999, (wobble + 2.8) / 5.6)) * len(codes))]

    def lay_road(self, line):
        for y in range(2, SIZE - 2):
            for x in range(2, SIZE - 2):
                if find_distance(x + 0.5, y + 0.5, line) < 2.2 and self.noise.random() > 0.15: self.ground[y][x] = 'p'

    def add_unit(self, kind, slot, x, y): self.units.append({'type': kind, 'slot': slot, 'x': round(x * CELL), 'y': round(y * CELL)})

    def add_group(self, kinds, slot, x, y):
        for index, kind in enumerate(kinds): self.add_unit(kind, slot, x + index % 3 * 1.4 - 1.4, y + index // 3 * 1.4)

    def add_location(self, name, x, y, size):
        self.locations.append({'name': name, 'left': round((x - size / 2) * CELL), 'top': round((y - size / 2) * CELL), 'right': round((x + size / 2) * CELL), 'bottom': round((y + size / 2) * CELL)})

    def add_variable(self, name, carried=False):
        self.variables.append({'name': name, 'scope': 'game', 'value': 0}); self.carried += [name] * carried

    def add_trigger(self, conditions, actions, players=(PERSON,), repeating=False):
        self.triggers.append({'players': list(players), **({'repeating': True} if repeating else {}), 'conditions': conditions, 'actions': actions})

    def add_step(self, speaker, text, portrait=None, sound=None, objectives=()):
        self.briefing.append({**({'portrait': portrait} if portrait else {}), 'speaker': speaker, 'text': text, **({'sound': sound} if sound else {}), **({'objectives': list(objectives)} if objectives else {})})

    def write(self, folder, file):
        source = json.load(open(os.path.join(groundtiles.RESOURCES, 'maps', 'last-vent.json'), encoding='utf-8'))
        players = [{'slot': PERSON, 'controller': 'human', 'faction': 'smogfront:seren', 'force': 1, 'startResources': 0, 'startUnits': False},
                   {'slot': ENEMY, 'controller': 'computer', 'faction': 'smogfront:caligo', 'force': 2, 'name': self.add_text('enemy', 'Caligo', '칼리고'), 'startResources': 0, 'startUnits': False}]
        map_file = {'format': 'sc4j-map', 'version': 1, 'name': self.name, 'tileset': 'smogland',
                    'grid': {'shape': 'square', 'cellWidth': CELL, 'cellHeight': CELL, 'columns': SIZE, 'rows': SIZE, 'walkDivisions': 4},
                    'terrain': {'legend': source['terrain']['legend'], 'rows': [''.join(row) for row in self.ground]}, 'neutralSlot': NEUTRAL,
                    'startLocations': [{'slot': slot, 'x': x * CELL + 16, 'y': y * CELL + 16} for slot, (x, y) in enumerate(self.starts)],
                    'units': self.units, 'resources': [], 'victory': 'none', 'locations': self.locations, 'triggers': self.triggers,
                    'info': {'mode': 'custom', 'description': self.about, 'author': 'Fog of War Labs', 'economy': False}, 'texts': self.texts,
                    'forces': [{'name': self.add_text('squad', 'Squad', '분대'), 'alliedVictory': True, 'sharedVision': True},
                               {'name': '@enemy', 'alliedVictory': True, 'sharedVision': True}],
                    'players': players, 'variables': self.variables, 'carried': self.carried, 'briefing': self.briefing}
        groundtiles.lay_tiles(map_file)
        with open(os.path.join(folder, file), 'w', encoding='utf-8', newline='\n') as output: output.write(json.dumps(map_file, indent=2, ensure_ascii=False) + '\n')
        print('%s: %d triggers, %d units' % (self.name, len(self.triggers), len(self.units)))


def find_distance(x, y, line):
    """The distance of a place to a line of points."""
    best = 1e9
    for (ax, ay), (bx, by) in zip(line, line[1:]):
        length = (bx - ax) ** 2 + (by - ay) ** 2; share = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / length))
        best = min(best, math.hypot(x - ax - share * (bx - ax), y - ay - share * (by - ay)))
    return best

def has_units(slot, comparison, amount, location=None):
    return {'type': 'unit-count', 'player': slot, **({'location': location} if location else {}), 'comparison': comparison, 'amount': amount}

def is_set(name, state='set'): return {'type': 'switch', 'variable': name, 'state': state}
def is_value(name, comparison, amount): return {'type': 'variable', 'variable': name, 'comparison': comparison, 'amount': amount}
def is_difficulty(comparison, level): return {'type': 'difficulty', 'comparison': comparison, 'level': level}
def is_later(ticks): return {'type': 'elapsed-ticks', 'comparison': 'at-least', 'amount': ticks}
def set_value(name, amount): return {'type': 'set-variable', 'variable': name, 'operation': 'set', 'amount': amount}
def make(slot, kind, location, amount): return {'type': 'create-units', 'player': slot, 'unitType': kind, 'location': location, 'amount': amount}
def tell(text): return {'type': 'transmission', 'portrait': PROCTOR, 'text': text, 'duration': 140, 'wait': False}
def play(sound): return {'type': 'play-sound', 'sound': sound}
def wait(ticks): return {'type': 'wait', 'amount': ticks}
def set_goal(text): return {'type': 'objectives', 'text': text}
def end(outcome): return {'type': outcome}


def add_loss(mission):
    """The mission is lost when no unit of the person is left."""
    lost = mission.add_text('lost', 'The squad is lost.', '분대를 잃었습니다.')
    mission.add_trigger([is_later(40), has_units(PERSON, 'at-most', 0), is_set('over', 'cleared')], [set_value('over', 1), set_goal(lost), wait(40), end('defeat')])


def make_first():
    mission = Mission('Test Mission 1', 'A test of the campaign. Bring the squad to the marked place.', '캠페인 시험용 임무입니다. 분대를 표시된 곳까지 데려가세요.')
    road = [(10, 52), (22, 46), (32, 34), (44, 28), (52, 14)]; branch = [(22, 46), (18, 34), (14, 24)]
    mission.lay_land(road, 7, '.r.h'); mission.lay_land(branch, 5, 'r.m'); mission.lay_road(road)
    mission.starts = [(10, 52), (44, 28)]
    mission.add_group([WARDEN] * 6 + [BULWARK] * 2, PERSON, 10, 51)
    mission.add_group([PROWLER] * 2, ENEMY, 32, 34); mission.add_group([PROWLER] * 2 + [HARPOONER], ENEMY, 44, 28); mission.add_group([PROWLER], ENEMY, 18, 34)
    for name, x, y, size in (('start', 10, 52, 6), ('middle', 44, 28, 6), ('goal', 52, 14, 7), ('depot-place', 14, 24, 6)): mission.add_location(name, x, y, size)
    mission.add_variable('over'); mission.add_variable('strength', True); mission.add_variable('depot', True)
    speaker = mission.add_text('speaker', 'Dispatcher', '지휘관'); other = mission.add_text('scout', 'Scout', '정찰병')
    goal = mission.add_text('goal-line', 'Bring the squad to the marked place.', '분대를 표시된 곳까지 데려가세요.'); extra = mission.add_text('extra-line', 'Optional: take the depot.', '선택: 보급소를 확보하세요.')
    mission.add_step(speaker, mission.add_text('step-1', 'This is a test mission. It shows how a briefing looks and how its text appears.', '이것은 시험용 임무입니다. 브리핑의 모습과 글이 나타나는 방식을 보여 줍니다.'), 'ui/portrait-seren', HORN)
    mission.add_step(speaker, mission.add_text('step-2', 'Follow the road to the north-east. Two enemy groups stand in the way.\nThe units that are left go on to the next mission.', '길을 따라 북동쪽으로 가세요. 적 두 무리가 길을 막고 있습니다.\n남은 유닛은 다음 임무로 이어집니다.'), 'ui/portrait-seren', None, [goal])
    mission.add_step(other, mission.add_text('step-3', 'There is a depot west of the road. It leads to another mission.', '길 서쪽에 보급소가 있습니다. 다른 임무로 이어집니다.'), 'ui/portrait-faber', GOOD, [extra])
    mission.add_trigger([], [set_goal(mission.add_text('goals', 'Bring the squad to the marked place.\nOptional: take the depot.', '분대를 표시된 곳까지 데려가세요.\n선택: 보급소를 확보하세요.')), {'type': 'minimap-ping', 'location': 'goal'}, tell(mission.add_text('intro', 'Follow the road to the marked place.', '길을 따라 표시된 곳으로 가세요.'))])
    mission.add_trigger([is_difficulty('exactly', 'hard')], [make(ENEMY, PROWLER, 'middle', 3)])
    mission.add_trigger([is_difficulty('exactly', 'easy')], [make(PERSON, WARDEN, 'start', 3)])
    mission.add_trigger([has_units(PERSON, 'at-least', 1, 'depot-place')], [set_value('depot', 1), {'type': 'set-next-mission', 'mission': 'test-3'}, play(GOOD), tell(mission.add_text('depot-taken', 'The depot is ours.', '보급소를 확보했습니다.'))])
    for least, most, strength in ((1, 3, 1), (4, 6, 2), (7, 99, 3)):
        mission.add_trigger([has_units(PERSON, 'at-least', 1, 'goal'), has_units(PERSON, 'at-least', least), has_units(PERSON, 'at-most', most), is_set('over', 'cleared')],
                            [set_value('strength', strength), set_value('over', 1), tell(mission.add_text('won', 'Well done. The way is open.', '잘했습니다. 길이 열렸습니다.')), wait(60), end('victory')])
    add_loss(mission); return mission


def make_second():
    mission = Mission('Test Mission 2', 'A test of the campaign. Hold the place until the time is up.', '캠페인 시험용 임무입니다. 시간이 다 될 때까지 버티세요.')
    mission.lay_land([(18, 34), (46, 30)], 11, '.r.h'); mission.lay_land([(46, 30), (56, 10)], 5, 'm.r'); mission.lay_land([(46, 30), (56, 54)], 5, 'r.m'); mission.lay_road([(16, 34), (46, 30)])
    mission.starts = [(26, 33), (56, 10)]
    mission.add_group([BULWARK, WARDEN, WARDEN], PERSON, 26, 33)
    for name, x, y, size in (('place', 26, 33, 8), ('north', 55, 11, 5), ('south', 55, 53, 5)): mission.add_location(name, x, y, size)
    mission.add_variable('over'); mission.add_variable('strength', True); mission.add_variable('depot', True)
    speaker = mission.add_text('speaker', 'Dispatcher', '지휘관'); goal = mission.add_text('goal-line', 'Hold the place for 90 seconds.', '90초 동안 버티세요.')
    mission.add_step(speaker, mission.add_text('step-1', 'This is the second test mission. Your squad is as strong as it came out of the first one.', '두 번째 시험용 임무입니다. 첫 임무에서 살아남은 만큼 분대가 강합니다.'), 'ui/portrait-seren', HORN)
    mission.add_step(speaker, mission.add_text('step-2', 'Enemies come from the east. Stand together and hold.', '적이 동쪽에서 옵니다. 함께 모여 버티세요.'), 'ui/portrait-seren', None, [goal])
    mission.add_trigger([], [{'type': 'set-timer', 'timer': 0, 'amount': HOLD_TICKS}, {'type': 'show-countdown', 'timer': 0, 'label': mission.add_text('left', 'Hold', '버티기')}, set_goal(goal),
                             tell(mission.add_text('intro', 'They come from the east. Hold the place.', '동쪽에서 옵니다. 이곳을 지키세요.')), play(HORN)])
    for strength in (1, 2, 3): mission.add_trigger([is_value('strength', 'at-least', strength)], [make(PERSON, WARDEN, 'place', 2)])
    mission.add_trigger([is_set('depot')], [make(PERSON, BULWARK, 'place', 1)])
    for index in range(4):
        side = 'north' if index % 2 == 0 else 'south'; later = is_later(200 + index * WAVE_TICKS)
        attack = {'type': 'order-units', 'player': ENEMY, 'location': side, 'order': 'smogfront:attack-move', 'destination': 'place'}
        for comparison, level, amount in (('exactly', 'easy', 1), ('exactly', 'normal', 2), ('exactly', 'hard', 4)):
            mission.add_trigger([later, is_difficulty(comparison, level)], [make(ENEMY, PROWLER, side, amount), wait(2), attack], (ENEMY,))
    mission.add_trigger([is_later(20), {'type': 'timer', 'timer': 0, 'comparison': 'at-most', 'amount': 0}, is_set('over', 'cleared')],
                        [set_value('over', 1), {'type': 'hide-countdown'}, tell(mission.add_text('won', 'You held. Well done.', '버텨냈습니다. 잘했습니다.')), wait(60), end('victory')])
    add_loss(mission); return mission


if __name__ == '__main__':
    target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps')
    make_first().write(target, 'test-mission-1.json'); make_second().write(target, 'test-mission-2.json')
