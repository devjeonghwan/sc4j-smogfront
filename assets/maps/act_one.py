# Makes the maps of the first act of the campaign, "Breaking the Seal", played as Seren: python assets/maps/act_one.py [folder]
# Default folder: src/main/resources/smogfront/maps. The files are made from here only, so a change made to them by hand is lost.
#
# First Air: the first post outside the city; train, build, find a lost patrol and break a scrap camp. Carries on whether the patrol was found (patrol).
# The Grey Road: a column goes through smog banks to a vent and closes it. Carries on how many Scrubbers came back (scrubbers).
# Lockdown: a siege that has to be held until the siege guns are ready, then broken. Carries on whether the Foundry stood (foundry).
# Quiet Machine: a base against a clan that has tapped a Stack; bring Venn to the Stack, stop it and keep it silent.
#
# scenario/MissionScenarios plays the missions at every difficulty.
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mission_kit import *

ENEMY = 1; RAIDERS = 2; LOST = 3; LURKERS = 2; RAIDS = 3


def make_first_air():
    m = Mission('first-air.json', 'First Air', 80, 11, 'The first mission of the campaign.', '캠페인의 첫 임무입니다.')
    home = (18.5, 20.5); road = [(18, 24), (30, 27), (40, 31), (50, 40), (58, 48), (63, 58)]; south = [(40, 31), (35, 44), (25, 55), (20, 63)]; ridge = [(40, 31), (53, 23), (66, 27), (68, 44), (64, 58)]
    m.lay_place(*home, 14, '.rp.'); m.lay_land(road, 6.5, '.r.h'); m.lay_land(south, 5, 'r.m'); m.lay_land(ridge, 5.5, 'rh.m'); m.lay_place(20, 63, 8, 'm.r'); m.lay_place(64, 59, 11, 'r.hr'); m.lay_place(66, 27, 8, 'r.')
    for line, broken in ((road, 0.1), (south, 0.45), (ridge, 0.6)): m.lay_road(line, broken)
    m.lay_smog(28, 47, 10, 9, 8); m.lay_smog(47, 18, 12, 10, 8); m.lay_smog(64, 36, 9, 9, 9)
    m.force('Hollow Dome', '할로 돔'); m.force('Brack clan', '브랙 씨족')
    m.player(PERSON, SEREN, 1, 'human', None, 150, home); m.player(ENEMY, FABER, 2, 'computer', m.text('clan', 'Brack clan', '브랙 씨족'), 0, (64, 60)); m.player(RAIDERS, FABER, 2, 'computer', '@clan', 0, (70, 66))
    m.player(LOST, SEREN, 1, 'computer', m.text('patrol-name', 'Lost patrol', '잃어버린 정찰대'), 0, (20, 63))

    m.build('dome', PERSON, 16, 18, 'dome'); m.husks(*home); m.group(['tender'] * 4, PERSON, 18.5, 25, 4); m.group(['warden'] * 3, PERSON, 24, 25)
    m.build('yard', ENEMY, 61, 56); m.build('caravan', ENEMY, 68, 61); m.build('picket', ENEMY, 58, 52); m.build('picket', ENEMY, 70, 53)
    m.group(['runt'] * 4, ENEMY, 60, 50); m.group(['jack'] * 2, ENEMY, 66, 53, 2); m.husks(66, 27, ((0, -4), (4, -2), (4, 2)))
    m.group(['warden'] * 2 + ['bulwark'], LOST, 19, 64); m.group(['runt'] * 3, ENEMY, 25, 57)
    for left, top in ((29, 22), (28, 31), (31, 22)): m.build('redoubt-locked', NEUTRAL, left, top)

    m.place('home', *home, 30); m.place('gate', 30, 27, 6); m.place('dome-spot', 22, 25, 4); m.place('patrol-place', 20, 63, 13); m.place('patrol-spot', 20, 60, 3); m.place('camp', 64, 58, 24)
    m.place('camp-edge', 58, 48, 4); m.place('ridge-edge', 66, 40, 4); m.place('all', 40, 40, 80)
    for name in ('habitat', 'garrison'): m.count(name + 's', 'constructions', name)
    m.number('patrol', 0, True); m.switch('raiding')

    m.brief('marr', 'Hollow Dome has been sealed for thirty-one years. Nobody younger than that has ever breathed air that did not come through a filter.\n\nThe filters are failing.', '할로 돔은 서른한 해 동안 닫혀 있었다. 그보다 어린 사람은 필터를 거치지 않은 공기를 마셔 본 적이 없다.\n\n그 필터가 망가지고 있다.', sound=HORN)
    m.brief('venn', 'I can patch them for a season, not longer. We need alloy from the old wrecks out there. And one day somebody has to shut down the machines that foul the air.', '제가 손보면 한 철은 버팁니다. 그 이상은 안 됩니다. 바깥 잔해에서 합금을 캐 와야 합니다. 그리고 언젠가는 공기를 더럽히는 기계를 누군가 꺼야 합니다.')
    m.brief('marr', 'So today we open the outer lock. A small Dome stands beyond it. Turn it into a post that can feed and defend itself.\n\nOne patrol went out before you. It has not reported since yesterday.', '그래서 오늘 바깥 기밀문을 연다. 그 너머에 작은 돔이 하나 서 있다. 스스로 먹고 스스로 지키는 초소로 만들어라.\n\n먼저 나간 정찰대가 하나 있다. 어제부터 소식이 없다.',
            [('Build a post around the Dome.', '돔 둘레에 초소를 세운다.'), ('Optional: find the lost patrol.', '선택: 잃어버린 정찰대를 찾는다.')])

    raid = lambda *groups: groups
    m.steps([(('Train Tenders until you have 7.', '텐더를 7기까지 훈련하세요.'), [has(PERSON, 'tender', 7)], [m.talk('marr', 'Good. More hands, more room. Have a Tender build a Habitat.', '좋다. 사람이 늘면 자리도 늘려야지. 텐더로 해비태트를 지어라.')]),
             (('Build a Habitat.', '해비태트를 지으세요.'), [is_least('habitats', 1)], [m.talk('marr', 'Now a Garrison. We are not alone out here.', '이제 개리슨이다. 바깥에는 우리만 있는 게 아니다.')]),
             (('Build a Garrison.', '개리슨을 지으세요.'), [is_least('garrisons', 1)], [m.talk('marr', 'Train Wardens. Six rifles at the gate, no fewer.', '워든을 훈련해라. 문 앞에 적어도 소총 여섯 자루는 있어야 한다.')]),
             (('Train Wardens until you have 6.', '워든을 6명까지 훈련하세요.'), [has(PERSON, 'warden', 6)],
              [m.talk('brack', 'Look at that. The egg cracked open by itself. I am Tolla Brack, and everything lying around here is mine. You too, if you lie still.', '이것 봐라. 알이 저절로 깨졌네. 난 톨라 브랙. 여기 널린 건 다 내 거야. 가만히 누워 있으면 너희도.'), set_value('raiding')]),
             (('Drive off the raiders.', '약탈대를 물리치세요.'), [is_clear('raiding'), has_no(RAIDERS)],
              [m.talk('marr', 'They came from the south-east. Follow their tracks and take their camp apart.', '놈들은 남동쪽에서 왔다. 바퀴 자국을 따라가서 야영지를 부숴라.'), ping('camp'), mark('camp-edge', 'warning')]),
             (('Destroy the scrap camp in the south-east.', '남동쪽의 고철 야영지를 파괴하세요.'), [has_no(ENEMY, tag='base')], []), (('The camp is gone.', '야영지가 사라졌습니다.'), None, [])],
            ('patrol', (('Optional: find the lost patrol in the south.', '선택: 남쪽에서 잃어버린 정찰대를 찾으세요.'), ('The patrol is safe.', '정찰대를 구했습니다.'), ('The patrol is lost.', '정찰대를 잃었습니다.'))))
    m.when([], [look('dome-spot'), wait(30), m.talk('marr', 'The lock is open. First air in thirty-one years, Commander.', '기밀문이 열렸다. 서른한 해 만의 첫 숨이다, 지휘관.', HORN),
                m.talk('marr', 'Put the Tenders on the Husks and train more of them.', '텐더들을 허스크에 붙이고 더 훈련해라.')])
    m.send([is_least('step', 2), is_least('habitats', 1), is_later(110 * SECOND)], RAIDERS, raid(('camp-edge', 'runt', (2, 3, 4))), 'dome-spot')
    m.send([is_set('raiding')], RAIDERS, raid(('camp-edge', 'runt', (3, 5, 7)), ('camp-edge', 'jack', (0, 0, 1))), 'dome-spot')
    m.when([is_set('raiding'), has(RAIDERS)], [play(ALERT), ping('gate'), say(m.new_text('Raiders at the gate.', '성문 앞에 약탈대가 있습니다.')), wait(40), set_value('raiding', 0)])
    for level, (first, gap) in enumerate(((2400, 2400), (1800, 1800), (1300, 1300))):
        m.when([is_least('step', 5), is_level(LEVELS[level]), is_clear('over'), has(ENEMY, 'yard')], [wait(first if level == 0 else gap)] + [make(RAIDERS, 'runt', 'camp-edge', 2 + level), make(RAIDERS, 'jack', 'camp-edge', 1), wait(2), attack(RAIDERS, 'dome-spot', 'camp-edge')], True)
    m.when([has(RAIDERS, location='home')], [attack(RAIDERS, 'dome-spot', 'home'), wait(200)], True)
    m.when([is_value('patrol', 0), has(PERSON, location='patrol-place'), has(LOST)], [set_value('patrol', 1), give(LOST, PERSON), play(GOOD), ping('patrol-spot'),
           m.talk('marr', 'You found them. Bring them home, they have earned a clean bed.', '찾았군. 데려와라. 깨끗한 침대에서 잘 자격이 있다.')])
    m.when([is_value('patrol', 0), has_no(LOST)], [set_value('patrol', 2)])
    m.when([is_value('step', 6), is_clear('over')], m.win([m.talk('brack', 'My good Yard! Fine. Keep your puddle of air. I have cousins, egg. Lots of cousins.', '내 멀쩡한 야드를! 그래, 그 공기 한 모금 가져라. 나한텐 사촌이 많아, 알껍데기. 아주 많아.'),
           m.talk('venn', 'Captain, the intake is clogging again. There is a Vent on the Grey Road, and it is breathing straight into us.', '대장님, 흡기구가 또 막힙니다. 잿빛 길에 벤트가 하나 있는데, 숨을 우리 쪽으로 곧장 내뿜고 있습니다.')]))
    m.lose([is_dead('dome')], 'The Dome is lost.', '돔을 잃었습니다.', 'marr', ('The Dome is down. Close the lock. Close it!', '돔이 무너졌다. 문을 닫아라. 닫아!'))
    m.scatter([road, south, ridge], 9); return m


def make_grey_road():
    m = Mission('grey-road.json', 'The Grey Road', 96, 23, 'The second mission of the campaign.', '캠페인의 두 번째 임무입니다.')
    home = (14.5, 80.5); road = [(16, 78), (30, 74), (35, 62), (24, 49), (28, 36), (45, 30), (56, 42), (71, 45), (82, 33), (80, 20)]
    m.lay_place(*home, 10, '.rp.'); m.lay_land(road, 6.5, 'r.hm.'); m.lay_place(23, 47, 8.5, 'p.r'); m.lay_place(57, 41, 8, 'rh.'); m.lay_place(80, 19, 11, '.mr'); m.lay_land([(80, 19), (91, 12)], 4.5, 'm.'); m.lay_land([(80, 19), (64, 14)], 5, 'mr')
    m.lay_road(road, 0.2)
    m.force('Column', '호송대'); m.force('Smog people', '스모그 사람들')
    m.player(PERSON, SEREN, 1, 'human', None, 75, home); m.player(ENEMY, CALIGO, 2, 'computer', m.text('unknown', 'Unknown', '정체불명'), 0, (6, 6))
    m.build('dome', PERSON, 12, 78, 'dome'); m.group(['scrubber'] * 2, PERSON, 22, 76, 2); m.group(['tender'] * 2, PERSON, 20, 79, 2); m.group(['warden'] * 6, PERSON, 26, 73); m.group(['bulwark'] * 2, PERSON, 29, 72, 2)
    m.device('vent', 79, 15); m.build('purifier-locked', NEUTRAL, 17, 43); m.build('habitat-locked', NEUTRAL, 27, 47); m.build('garrison-locked', NEUTRAL, 57, 34)

    m.place('dome-spot', 20, 79, 5); m.place('column', 24, 74.5, 4); m.place('vent-place', 80, 19, 18); m.place('vent-spot', 80, 20, 5); m.place('extractor', 80, 16, 2); m.place('pump', 23, 47, 11); m.place('pump-spot', 23, 46, 3); m.place('hold-north', 28, 38, 3); m.place('wreck', 57, 41, 9); m.place('wreck-spot', 57, 39, 3)
    m.place('east', 90, 12, 3); m.place('west', 65, 14, 3); m.place('south', 82, 34, 4); m.place('all', 48, 48, 96)
    m.count('extractors', 'constructions', 'extractor'); m.number('scrubbers', 0, True); m.number('patrol', 0, True); m.number('holding'); m.switch('met')

    m.brief('venn', 'This is the Vent. It has been pouring smog onto our intake since before I was born. An Extractor on top closes it, and gives us condensate for the works.', '이 벤트입니다. 제가 태어나기 전부터 우리 흡기구에 스모그를 쏟아붓고 있습니다. 그 위에 익스트랙터를 얹으면 막힙니다. 공장에 쓸 응축액도 얻습니다.', sound=HORN)
    m.brief('marr', 'The Grey Road leads there. Three smog banks lie across it, and nobody who went in has come back to tell us why.', '잿빛 길이 거기까지 이어진다. 길 위에 스모그 둑이 세 개 있다. 들어간 사람 가운데 돌아와서 이유를 말해 준 사람은 없다.')
    m.brief('venn', 'Take the Scrubbers. Deploy one at the edge of a bank and it eats the smog around it. Whatever hides in there will have to stand in the open.', '스크러버를 데려가십시오. 둑 가장자리에서 전개하면 둘레의 스모그를 걷어 냅니다. 안에 무엇이 숨었든 맨땅에 서게 됩니다.',
            [('Lead the column to the Vent.', '호송대를 벤트까지 데려간다.'), ('Close the Vent with an Extractor.', '익스트랙터로 벤트를 막는다.'), ('Optional: bring both Scrubbers back.', '선택: 스크러버 두 대를 모두 살린다.')])

    # the banks: whoever walks in is met by a pack, whoever clears the edge finds weak and scattered enemies
    banks = (('one', (27, 56, 14, 12), (36, 69, 3), (32, 58), (('prowler', (31, 58.5), (3, 5, 6)),), (2, 3, 4)),
             ('two', (31, 24, 14, 15), (29, 38, 3), (43, 30), (('prowler', (39.5, 31), (3, 4, 5)), ('harpooner', (40, 27.5), (1, 2, 2))), (2, 3, 4)),
             ('three', (64, 37, 13, 15), (62, 43, 3), (75, 42), (('prowler', (73, 45), (3, 5, 5)), ('harpooner', (74.5, 42), (1, 2, 3)), ('ashhorn', (74, 48), (0, 1, 1))), (3, 4, 5)))
    for name, (left, top, width, height), (edge_x, edge_y, size), far, hidden, pack in banks:
        m.lay_smog(left, top, width, height); state = m.number('bank-' + name); region = m.place('bank-' + name, left + width / 2, top + height / 2, width + 3, height + 3); inner = m.place('inside-' + name, left + width / 2, top + height / 2, width - 6, height - 6)
        edge = m.place('edge-' + name, edge_x, edge_y, 5); check = m.place('check-' + name, edge_x + (left + width / 2 - edge_x) * 0.4, edge_y + (top + height / 2 - edge_y) * 0.4, 1); behind = m.place('far-' + name, *far, 3)
        for index, (kind, (x, y), amounts) in enumerate(hidden): spot = m.place('hide-%s-%d' % (name, index), x, y, 5); m.when_level([], lambda level, kind=kind, spot=spot, amounts=amounts: [make(ENEMY, kind, spot, amounts[level])] if amounts[level] else None)
        near = m.place('near-' + name, edge_x, edge_y, 9)
        m.when([has(PERSON, location=near), is_value(state, 0)], [ping(edge), mark(edge, 'safe', 260), say(m.new_text('A smog bank ahead. Deploy a Scrubber on the marked ground.', '앞에 스모그 둑이 있습니다. 표시된 곳에 스크러버를 전개하세요.'))])
        m.when([is_value(state, 0), is_later(360), is_smog(check, 110)], [set_value(state, 2), heal(ENEMY, region, 60), set_smog(region, 50), play('mechanisms/scrubber-on'), say(m.new_text('The smog lifts. They have nowhere to hide.', '스모그가 걷힙니다. 적이 숨을 곳이 없습니다.')), wait(40), attack(ENEMY, edge, region)])
        m.when([is_value(state, 0), has(PERSON, location=inner)], [set_value(state, 1), play(ALERT), ping(region), say(m.new_text('Ambush in the smog!', '스모그 속 매복입니다!')), attack(ENEMY, inner, region)])
        m.when_level([is_value(state, 1)], lambda level, pack=pack, behind=behind, inner=inner: [make(ENEMY, 'prowler', behind, pack[level]), wait(2), attack(ENEMY, inner, behind)])
        m.when([is_least(state, 1), is_clear('met')], [set_value('met'), wait(60), m.talk('venn', 'Those are people, Commander. People who live in there. How can they breathe?', '저건 사람입니다, 지휘관. 저 안에 사는 사람들이에요. 어떻게 숨을 쉬는 거죠?')])

    m.steps([(('Lead the column to the old pump house.', '호송대를 옛 펌프장까지 이끄세요.'), [has(PERSON, location='pump')],
              [set_timer(0, 1200), show_timer(0, m.text('refill', 'Scrubber tanks', '스크러버 탱크')), make(PERSON, 'warden', 'pump-spot', 3), ping('pump-spot'),
               m.talk('marr', 'The old pump house. Some of our people held out here. They join you.', '옛 펌프장이다. 우리 사람 몇이 여기서 버티고 있었군. 너와 함께 간다.'),
               m.talk('venn', 'The pumps still turn. Give me a minute to flush the Scrubbers, and keep those things off us.', '펌프가 아직 돕니다. 스크러버를 씻어 낼 일 분만 주십시오. 저것들이 다가오지 못하게 막아 주십시오.')]),
             (('Hold the pump house while the Scrubbers are flushed.', '스크러버를 씻는 동안 펌프장을 지키세요.'), [is_timer(0)], [hide_timer(), m.talk('venn', 'Clean. We can go on.', '깨끗합니다. 이제 갈 수 있습니다.')]),
             (('Lead the column along the Grey Road to the Vent.', '잿빛 길을 따라 벤트까지 호송대를 이끄세요.'), [has(PERSON, location='vent-place')], [m.talk('venn', 'There it is. Have a Tender build an Extractor right on top.', '저기 있습니다. 텐더로 바로 위에 익스트랙터를 지으십시오.'), ping('vent-spot')]),
             (('Build an Extractor on the Vent with a Tender.', '텐더로 벤트 위에 익스트랙터를 지으세요.'), [is_least('extractors', 1)], [set_timer(0, 1800), show_timer(0, m.text('settle', 'The Vent closes', '벤트 폐쇄')),
              m.talk('venn', 'It is on. The pressure needs a minute and a half to settle. Do not let anyone touch it.', '얹었습니다. 압력이 가라앉는 데 일 분 반이 걸립니다. 아무도 손대지 못하게 하십시오.'), m.talk('voice', 'You carry a small sky with you, and you burn ours to feed it.', '너희는 작은 하늘을 지고 다니며 우리의 하늘을 태워 먹이는구나.', ALERT)]),
             (('Protect the Extractor.', '익스트랙터를 지키세요.'), [is_later(400), is_timer(0), is_least('holding', 1)], []), (('The Vent is closed.', '벤트가 막혔습니다.'), None, [])],
            ('scrubbers', (('No Scrubber is left.', '남은 스크러버가 없습니다.'), ('One Scrubber is left.', '스크러버가 한 대 남았습니다.'), ('Optional: keep both Scrubbers.', '선택: 스크러버 두 대를 모두 지키세요.'))))
    for amount in (0, 1, 2):
        for stowed in range(amount + 1):
            m.when([is_clear('over'), has(PERSON, 'scrubber', stowed, comparison='exactly'), has(PERSON, 'scrubber-deployed', amount - stowed, comparison='exactly'), {'type': 'variable', 'variable': 'scrubbers', 'comparison': 'at-most', 'amount': amount - 1}], [set_value('scrubbers', amount), set_value('shown', -1)], True)
            m.when([is_clear('over'), has(PERSON, 'scrubber', stowed, comparison='exactly'), has(PERSON, 'scrubber-deployed', amount - stowed, comparison='exactly'), is_least('scrubbers', amount + 1)], [set_value('scrubbers', amount), set_value('shown', -1)], True)
    m.when([], [look('column'), wait(30), m.talk('marr', 'Keep the Wardens in front and the Tenders behind. Go slowly.', '워든을 앞에, 텐더를 뒤에 둬라. 천천히 가라.', HORN)])
    m.when([is_value('patrol', 1)], [make(PERSON, 'warden', 'dome-spot', 2), make(PERSON, 'bulwark', 'dome-spot', 1), wait(200), m.talk('marr', 'The patrol you found asked to go with you.', '네가 찾은 정찰대가 함께 가겠다고 한다.')])
    m.when_level([], lambda level: [make(PERSON, 'warden', 'dome-spot', 3)] if level == 0 else None)
    for delay, groups in ((200, (('hold-north', 'prowler', (2, 3, 5)),)), (520, (('far-one', 'prowler', (2, 4, 5)),)), (860, (('hold-north', 'prowler', (2, 3, 5)), ('hold-north', 'harpooner', (0, 1, 2))))):
        m.send([is_value('step', 1), {'type': 'timer', 'timer': 0, 'comparison': 'at-most', 'amount': 1200 - delay}], ENEMY, groups, 'pump-spot')
    m.when([has(PERSON, location='wreck')], [play(GOOD), ping('wreck-spot'), make(PERSON, 'bulwark', 'wreck-spot', 1), make(PERSON, 'warden', 'wreck-spot', 2), m.talk('marr', 'That is the crew of the last column. Two years out here. Give them water, then rifles.', '지난 호송대의 대원들이다. 이 년을 여기서 버텼어. 물을 먼저 주고, 그다음에 소총을 줘라.')])
    # no way into a dead end: a new Tender and the alloy for the Extractor whenever they are missing
    m.when([is_clear('over'), has_no(PERSON, 'tender'), is_value('extractors', 0)], [wait(200), make(PERSON, 'tender', 'dome-spot', 1), say(m.new_text('The Dome sends another Tender.', '돔에서 텐더를 한 명 더 보냅니다.')), wait(40)], True)
    m.when([is_clear('over'), is_least('step', 3), {'type': 'resource-amount', 'player': PERSON, 'resourceKind': 'smogfront:alloy', 'comparison': 'at-most', 'amount': 74}, has_no(PERSON, 'extractor'), has_no(PERSON, 'extractor-locked')], [wait(60), add_alloy(75, 'set')], True)
    m.when([is_least('extractors', 1), has(PERSON, 'extractor')], [set_value('holding', 1)], True); m.when([is_least('extractors', 1), has(PERSON, 'extractor-locked')], [set_value('holding', 1)], True)
    m.when([is_value('step', 4), is_clear('over'), has_no(PERSON, 'extractor'), has_no(PERSON, 'extractor-locked')], [set_value('holding', 0), set_value('extractors', 0), hide_timer(), set_value('step', 3), set_value('shown', -1), play(ALERT), m.talk('venn', 'The Extractor is gone! Build it again.', '익스트랙터가 부서졌습니다! 다시 지으십시오.')], True)
    m.send([is_least('step', 3), is_later(100)], ENEMY, (('west', 'prowler', (1, 2, 2)),), 'vent-spot')
    waves = ((60, (('west', 'prowler', (2, 4, 5)),)), (520, (('east', 'prowler', (2, 3, 4)), ('east', 'harpooner', (0, 1, 1)))), (980, (('west', 'prowler', (2, 4, 4)), ('south', 'prowler', (1, 2, 2)))), (1380, (('east', 'harpooner', (1, 2, 2)), ('west', 'ashhorn', (0, 1, 1)))))
    for number, (delay, groups) in enumerate(waves): m.send([is_value('step', 4), is_least('holding', 1), {'type': 'timer', 'timer': 0, 'comparison': 'at-most', 'amount': 1800 - delay}], ENEMY, groups, 'vent-spot')
    m.when([is_least('step', 3), has(ENEMY, location='vent-place')], [attack(ENEMY, 'vent-spot', 'vent-place'), wait(160)], True)
    m.when([is_value('step', 5), is_clear('over')], m.win([order(ENEMY, 'move', 'west'), set_smog('all', 0), m.talk('venn', 'Listen. The Vent stopped. I had forgotten that it made a sound.', '들어 보십시오. 벤트가 멈췄습니다. 소리가 난다는 것도 잊고 살았네요.', SILENCE),
           m.talk('voice', 'You closed a mouth. There are a thousand more, and they all speak to us.', '입 하나를 막았구나. 아직 천 개가 더 있고, 모두 우리에게 말을 건넨다.'), m.talk('marr', 'Come home, Commander. Something is driving toward the gate, and it is a lot of wheels.', '돌아와라, 지휘관. 성문 쪽으로 무언가 몰려오고 있다. 바퀴 소리가 아주 많아.')]))
    m.lose([has_no(PERSON, kind) for kind in ('warden', 'bulwark', 'bulwark-braced')], 'The column is lost.', '호송대를 잃었습니다.', 'marr', ('Column, answer me. Anyone.', '호송대, 응답해라. 누구든.'))
    m.lose([is_dead('dome')], 'The Dome is lost.', '돔을 잃었습니다.', 'marr', ('The Dome is down. Close the lock. Close it!', '돔이 무너졌다. 문을 닫아라. 닫아!'))
    m.scatter([road], 10); return m


def make_lockdown():
    m = Mission('lockdown.json', 'Lockdown', 96, 37, 'The third mission of the campaign.', '캠페인의 세 번째 임무입니다.')
    home = (24.5, 48.5); north = [(30, 44), (43, 38), (56, 34), (68, 27), (79, 22)]; south = [(30, 53), (42, 60), (54, 68), (66, 73), (78, 75)]; back = [(79, 22), (85, 36), (84, 52), (80, 64), (78, 75)]
    m.lay_place(*home, 18, '.rp.'); m.lay_land(north, 6.5, 'r.h.'); m.lay_land(south, 6.5, '.rm.'); m.lay_land(back, 5, 'mh.'); m.lay_place(80, 22, 10, 'r.h'); m.lay_place(78, 75, 10, 'r.h')
    for line, broken in ((north, 0.15), (south, 0.15), (back, 0.6)): m.lay_road(line, broken)
    m.lay_smog(80, 40, 10, 16, 9)
    m.force('Hollow Dome', '할로 돔'); m.force('Brack clan', '브랙 씨족')
    m.player(PERSON, SEREN, 1, 'human', None, 250, home); m.player(ENEMY, FABER, 2, 'computer', m.text('clan', 'Brack clan', '브랙 씨족'), 0, (80, 22)); m.player(RAIDERS, FABER, 2, 'computer', '@clan', 0, (78, 75))
    m.build('dome', PERSON, 22, 46, 'dome'); m.husks(*home); m.device('vent', 21, 58); m.build('extractor', PERSON, 21, 58)
    for left, top in ((29, 37), (33, 36), (15, 56), (22, 33)): m.build('habitat', PERSON, left, top)
    m.build('garrison', PERSON, 32, 45); m.build('foundry', PERSON, 28, 55, 'foundry')
    for left, top in ((40, 35), (42, 42), (40, 56), (37, 62)): m.build('redoubt', PERSON, left, top)
    m.group(['tender'] * 8, PERSON, 24.5, 53, 4); m.group(['warden'] * 5, PERSON, 39, 40); m.group(['warden'] * 5, PERSON, 37, 58); m.group(['bulwark'] * 2, PERSON, 38, 48, 2)
    m.build('yard', ENEMY, 77, 17); m.build('caravan', ENEMY, 84, 20); m.build('picket', ENEMY, 73, 23); m.build('picket', ENEMY, 77, 27); m.build('picket', ENEMY, 82, 27); m.group(['jack'] * 3, ENEMY, 75, 21)
    m.build('yard', ENEMY, 75, 75); m.build('workshop', ENEMY, 81, 70); m.build('picket', ENEMY, 71, 71); m.build('picket', ENEMY, 73, 80); m.build('picket', ENEMY, 79, 80); m.group(['runt'] * 5, ENEMY, 71, 75)

    m.place('home', *home, 40); m.place('dome-spot', 27, 50, 4); m.place('north', 69, 27, 5); m.place('south', 67, 73, 5); m.place('works', 34, 52, 5); m.place('camp-north', 80, 22, 20); m.place('camp-south', 78, 75, 20); m.place('camp-north-spot', 77, 23.5, 4); m.place('camp-south-spot', 74, 72, 4); m.place('north-gate', 43, 38, 7); m.place('south-gate', 42, 60, 7)
    m.switch('foundry', True); m.switch('guns'); m.number('patrol', 0, True); m.number('scrubbers', 0, True); m.count('downed', 'kills')

    m.brief('marr', 'Two camps went up overnight, one at each end of the road. Brack brought her cousins.\n\nThey will come for the Dome from both sides.', '밤사이 야영지가 두 개 생겼다. 길 양 끝에 하나씩이다. 브랙이 사촌들을 데려왔어.\n\n양쪽에서 돔을 노릴 거다.', sound=ALERT)
    m.brief('venn', 'The works under the Dome can cast siege guns now, thanks to your condensate. We call them Zeniths. The first three need eight minutes.', '보내 주신 응축액 덕분에 돔 아래 공장에서 공성포를 만들 수 있게 됐습니다. 제니스라고 부릅니다. 첫 세 문에 팔 분이 걸립니다.')
    m.brief('marr', 'A building that takes fire can be locked down. It stops working, but it takes far less damage. Tenders patch it up afterwards.\n\nHold for eight minutes. Then we hit back.', '공격받는 건물은 봉쇄할 수 있다. 일은 멈추지만 피해가 훨씬 줄어든다. 나중에 텐더로 고치면 된다.\n\n팔 분을 버텨라. 그다음은 우리 차례다.',
            [('Hold until the Zeniths are ready.', '제니스가 완성될 때까지 버틴다.'), ('Destroy both siege camps.', '공성 야영지 두 곳을 파괴한다.'), ('Optional: keep the Foundry standing.', '선택: 파운드리를 지킨다.')])

    m.steps([(('Hold until the Zeniths are ready.', '제니스가 완성될 때까지 버티세요.'), [is_later(40), is_timer(0)], [hide_timer(), set_value('guns'), m.talk('venn', 'Three Zeniths, still warm. Set them up out of reach and let them speak.', '제니스 세 문, 아직 따끈합니다. 닿지 않을 거리에 설치하고 한마디 하게 해 주십시오.', LOCK), m.talk('marr', 'Now break their camps. Both of them.', '이제 놈들의 야영지를 부숴라. 두 곳 다.'), ping('camp-north'), ping('camp-south')]),
             (('Destroy both siege camps.', '공성 야영지 두 곳을 파괴하세요.'), [has_no(ENEMY, tag='base')], []), (('The siege is broken.', '포위가 풀렸습니다.'), None, [])],
            ('foundry', (('The Foundry is lost.', '파운드리를 잃었습니다.'), ('Optional: keep the Foundry standing.', '선택: 파운드리를 지키세요.'))))
    m.when([], [set_value('foundry', 1), set_timer(0, 9600), show_timer(0, m.text('guns-ready', 'Zeniths ready', '제니스 완성')), look('dome-spot'), wait(30), m.talk('brack', 'Knock knock, egg. I brought the family.', '똑똑, 알껍데기. 식구들 데려왔어.', ALERT), m.talk('marr', 'Rifles to both gates. Tenders, keep digging until I say stop.', '양쪽 문에 소총을 배치해라. 텐더는 내가 멈추라고 할 때까지 계속 캔다.')])
    m.when([is_set('foundry'), is_dead('foundry')], [set_value('foundry', 0), set_value('shown', -1), m.talk('venn', 'The Foundry! The casts below are safe, but we will miss it.', '파운드리가! 아래 주형은 무사하지만, 아쉬워질 겁니다.')])
    m.when([is_value('patrol', 1)], [make(PERSON, 'warden', 'works', 2)]); m.when([is_least('scrubbers', 1)], [make(PERSON, 'scrubber', 'works', 1)])
    m.when_level([], lambda level: [make(PERSON, 'warden', 'north-gate', 3 - level), make(PERSON, 'bulwark', 'south-gate', 1), add_alloy(200 - 100 * level)] if level < 2 else None)
    waves = ((45, (('north', 'runt', (3, 5, 6)),)), (100, (('south', 'runt', (3, 5, 7)),)), (155, (('north', 'runt', (2, 4, 5)), ('north', 'jack', (1, 2, 3)))), (205, (('south', 'ram', (0, 1, 1)), ('south', 'runt', (3, 4, 6)))),
             (255, (('north', 'jack', (1, 2, 3)), ('north', 'hauler', (1, 1, 2)))), (300, (('south', 'ram', (1, 2, 2)), ('south', 'runt', (2, 4, 6)))), (345, (('north', 'jack', (2, 3, 4)), ('north', 'hauler', (0, 1, 2)), ('south', 'runt', (2, 4, 6)))),
             (385, (('south', 'ram', (1, 1, 2)), ('south', 'jack', (1, 2, 4)), ('south', 'hauler', (0, 1, 1)))), (425, (('north', 'ram', (1, 2, 3)), ('north', 'runt', (2, 4, 6)))), (460, (('north', 'hauler', (1, 1, 2)), ('south', 'jack', (1, 3, 4)))))
    for seconds, groups in waves:
        sides = {place for place, _, _ in groups}; english, korean = ('They come from both sides.', '양쪽에서 몰려옵니다.') if len(sides) == 2 else ('They come from the north.', '북쪽에서 옵니다.') if 'north' in sides else ('They come from the south.', '남쪽에서 옵니다.')
        standing = lambda side: has(ENEMY, location='camp-' + side, tag='base')
        for side in sorted(sides): m.send([is_later(seconds * SECOND), standing(side)], RAIDERS, [group for group in groups if group[0] == side], 'dome-spot')
        m.when([is_later(seconds * SECOND)] + [standing(side) for side in sorted(sides)], [play(ALERT), say(m.new_text(english, korean))] + [ping(side + '-gate') for side in sorted(sides)])
    # the garrisons of the camps, and a player who breaks both before the guns are ready
    for side, x in (('north', 'camp-north-spot'), ('south', 'camp-south-spot')):
        for kind, amounts in (('ram', (0, 2, 3)), ('hauler', (1, 3, 4)), ('jack', (1, 4, 5))): m.when_level([], lambda level, x=x, kind=kind, amounts=amounts: [make(ENEMY, kind, x, amounts[level])] if amounts[level] else None)
    m.when([is_value('step', 0), is_later(60), has_no(ENEMY, tag='base')], [m.talk('marr', 'Both camps, and the guns are not even cold yet. Venn, you can take your time.', '두 곳 다 부쉈군. 포는 아직 식지도 않았는데. 벤, 천천히 해도 된다.'), set_timer(0, 0)])
    m.when([is_later(212 * SECOND)], [m.talk('marr', 'Rams. They go for the walls. Lock the building down and shoot the Ram while it chews.', '램이다. 벽을 노린다. 건물을 봉쇄하고, 물어뜯는 동안 램을 쏴라.')])
    m.when([is_later(330 * SECOND)], [m.talk('venn', 'More than half done. The casts are cooling.', '절반을 넘겼습니다. 주형이 식고 있습니다.')])
    m.when_level([is_set('guns')], lambda level: [make(PERSON, 'zenith', 'works', 3), make(PERSON, 'bulwark', 'works', (3, 2, 1)[level]), make(PERSON, 'warden', 'works', (4, 3, 2)[level])])
    for level, gap in enumerate((1900, 1500, 1100)):
        for side in ('north', 'south'):
            m.when([is_set('guns'), is_clear('over'), is_level(LEVELS[level]), has(ENEMY, 'yard', location='camp-' + side)], [wait(gap + (gap // 2 if side == 'south' else 0)), make(RAIDERS, 'runt', side, 3 + level), make(RAIDERS, 'jack', side, 1 + level), wait(2), attack(RAIDERS, 'dome-spot', side)], True)
    m.when([has(RAIDERS, location='home')], [attack(RAIDERS, 'dome-spot', 'home'), wait(240)], True)
    m.when([is_set('guns'), has_no(ENEMY, location='camp-north', tag='base'), has(ENEMY, tag='base')], [m.talk('brack', 'Cousin Odd! That was his good crane!', '오드 사촌! 저거 아끼던 크레인인데!')]); m.when([is_set('guns'), has_no(ENEMY, location='camp-south', tag='base'), has(ENEMY, tag='base')], [m.talk('brack', 'You broke cousin Mags. I liked cousin Mags.', '맥스 사촌을 부쉈어. 좋아하던 사촌인데.')])
    m.when([is_value('step', 2), is_clear('over')], m.win([m.talk('brack', 'Keep your gate. I found something better. A whole Stack, still running, and nobody home.', '그 문은 너희 해. 난 더 좋은 걸 찾았어. 아직 돌아가는 스택 하나가 통째로 비어 있더라고.'),
           m.talk('venn', 'A tapped Stack burns twice as hot. If she keeps it running, the smog will reach the city within a month.', '탭을 꽂은 스택은 두 배로 타오릅니다. 계속 돌리면 한 달 안에 스모그가 도시에 닿습니다.'), m.talk('marr', 'Then we go and turn it off.', '그럼 가서 꺼야지.')]))
    m.lose([is_dead('dome')], 'The Dome is lost.', '돔을 잃었습니다.', 'marr', ('The Dome is down. Close the lock. Close it!', '돔이 무너졌다. 문을 닫아라. 닫아!'))
    m.scatter([north, south, back], 8); return m


def make_quiet_machine():
    m = Mission('quiet-machine.json', 'Quiet Machine', 112, 41, 'The fourth mission of the campaign.', '캠페인의 네 번째 임무입니다.')
    home = (20.5, 89.5); foe = (91.5, 22.5); west = [(22, 84), (20, 66), (28, 50), (42, 46), (55, 54)]; east = [(28, 90), (46, 92), (62, 84), (66, 70), (58, 60)]; foe_west = [(86, 24), (66, 20), (54, 30), (52, 44), (56, 54)]; foe_east = [(92, 28), (94, 46), (84, 62), (70, 62), (60, 58)]
    m.lay_place(*home, 16, '.rp.'); m.lay_place(89, 23, 18.5, 'r.h.')
    for line, reach in ((west, 7.5), (east, 7.5), (foe_west, 9.5), (foe_east, 9)): m.lay_land(line, reach, 'r.hm.')
    m.lay_place(56.5, 56.5, 13, 'mh.r'); m.lay_place(20, 60, 9, '.r'); m.lay_place(48, 94, 9, '.r'); m.lay_place(65, 20, 12.5, 'r.'); m.lay_place(94, 50, 12, 'r.')
    for line, broken in ((west, 0.2), (east, 0.2), (foe_west, 0.3), (foe_east, 0.3)): m.lay_road(line, broken)
    m.lay_smog(24, 44, 12, 9, 9); m.lay_smog(60, 74, 11, 11, 9); m.lay_smog(48, 30, 9, 9, 9); m.lay_smog(78, 56, 11, 9, 9)
    m.force('Hollow Dome', '할로 돔'); m.force('Brack clan', '브랙 씨족'); m.force('Smog people', '스모그 사람들')
    m.player(PERSON, SEREN, 1, 'human', None, 300, home); m.player(ENEMY, FABER, 2, 'computer', m.text('clan', 'Brack clan', '브랙 씨족'), 250, foe); m.player(LURKERS, CALIGO, 3, 'computer', m.text('smog-name', 'Smog people', '스모그 사람들'), 0, (108, 108)); m.player(RAIDS, FABER, 2, 'computer', '@clan', 0, (3, 3))
    m.build('dome', PERSON, 18, 87, 'dome'); m.husks(*home); m.device('vent', 17, 99); m.build('extractor', PERSON, 17, 99); m.build('habitat', PERSON, 27, 81); m.build('habitat', PERSON, 27, 97); m.build('habitat', PERSON, 31, 97); m.build('habitat', PERSON, 22, 101); m.build('garrison', PERSON, 27, 86); m.build('foundry', PERSON, 9, 94)
    m.build('redoubt', PERSON, 36, 86); m.build('redoubt', PERSON, 23, 73); m.group(['tender'] * 8, PERSON, 20.5, 94, 4); m.group(['warden'] * 5, PERSON, 33, 86); m.group(['bulwark'] * 2, PERSON, 33, 91, 2); m.unit('proctor', PERSON, 13, 91, 'venn')
    m.build('crawler', ENEMY, 89, 20); m.husks(*foe, ((0, -8), (4, -8), (8, -6), (8, -2), (8, 2))); m.device('vent', 92, 32); m.build('yard', ENEMY, 78, 34); m.build('caravan', ENEMY, 98, 28); m.group(['gleaner'] * 8, ENEMY, 95, 18, 4); m.group(['runt'] * 3, ENEMY, 84, 30)
    m.device('stack', 55, 55); m.build('tap', ENEMY, 59, 55); m.build('picket', ENEMY, 62, 52); m.build('picket', ENEMY, 60, 60); m.group(['jack'] * 2, ENEMY, 63, 57, 1); m.group(['runt'] * 3, ENEMY, 58, 62)
    for x, y in ((20, 60), (48, 94), (66, 18), (94, 50)): m.husks(x, y, ((-4, -3), (0, -4), (4, -3)) if y < 60 else ((-4, 3), (0, 4), (4, 3)))

    m.place('home', *home, 34); m.place('dome-spot', 26, 92, 4); m.place('stack-place', 56.5, 56.5, 22); m.place('stack-spot', 56, 61, 5); m.place('stack-near', 56.5, 56.5, 10); m.place('east', 90, 60, 4); m.place('north', 54, 32, 4); m.place('west', 39, 46, 4); m.place('foe', *foe, 34); m.place('foe-gate', 84, 42, 4); m.place('raid-spot', 71, 63, 4); m.place('all', 56, 56, 112)
    m.switch('silent'); m.number('scrubbers', 0, True); m.number('patrol', 0, True); m.switch('foundry', True); m.number('stops')

    m.brief('venn', 'There it is, the Stack that feeds the smog over our city. The people who built it are gone, and nobody ever told it to stop.', '저것이 우리 도시 위에 스모그를 대는 스택입니다. 만든 사람들은 사라졌고, 아무도 저 기계에게 멈추라고 말하지 않았습니다.', sound=HORN)
    m.brief('marr', 'Brack has a Tap on it and a base in the north-east. She will not hand it over, and the smog people do not want us near it either.', '브랙이 스택에 탭을 꽂고 북동쪽에 기지를 차렸다. 순순히 내줄 리 없지. 스모그 사람들도 우리가 다가가는 걸 바라지 않는다.')
    m.brief('venn', 'I am coming along. My pulse can stop the machine from a distance, and a Tender can shut it down by hand. While a Tap sits on it, it starts again, so the Tap has to go.\n\nOnce it is silent, hold it for ninety seconds. Then it will never start again.', '저도 갑니다. 제 파동으로 멀리서 기계를 멈출 수 있고, 텐더가 손으로 끌 수도 있습니다. 탭이 붙어 있으면 다시 켜지니 탭부터 없애야 합니다.\n\n멈춘 뒤 구십 초를 지키면 다시는 켜지지 않습니다.',
            [('Bring Proctor Venn to the Stack.', '프록터 벤을 스택까지 데려간다.'), ('Stop the Stack and keep it silent.', '스택을 멈추고 조용히 지킨다.'), ('Venn must live.', '벤이 살아야 한다.')])

    stopped = has(NEUTRAL, 'stack-stopped', 1, 'stack-place')
    m.steps([(('Build up your base and bring Proctor Venn to the Stack.\nVenn must live.', '기지를 키우고 프록터 벤을 스택까지 데려가세요.\n벤이 살아야 합니다.'), [is_at('venn', 'stack-place')], [m.talk('venn', 'I can feel it in my teeth. Clear the Tap away, then stop the machine.', '이까지 울리는군요. 탭을 치우고 기계를 멈추십시오.')]),
             (('Destroy the Tap and stop the Stack.\nVenn or a Tender can stop it.\nVenn must live.', '탭을 부수고 스택을 멈추세요.\n벤이나 텐더가 멈출 수 있습니다.\n벤이 살아야 합니다.'), [stopped, has_no(ENEMY, 'tap', 'stack-place')], [set_value('silent'), set_value('stops', 1, 'add'), set_timer(0, 1800), show_timer(0, m.text('silence', 'Silence', '침묵'))]),
             (('Keep the Stack silent.\nVenn must live.', '스택을 조용히 지키세요.\n벤이 살아야 합니다.'), [is_set('silent'), is_timer(0), stopped], []), (('The Stack is silent.', '스택이 멈췄습니다.'), None, [])])
    m.when([is_value('step', 2), is_clear('over'), has(NEUTRAL, 'stack', 1, 'stack-place')], [set_value('silent', 0), hide_timer(), set_value('step', 1), set_value('shown', -1), play(HORN), ping('stack-spot'), m.talk('venn', 'It is running again! Find the Tap.', '다시 돌아갑니다! 탭을 찾으십시오.')], True)
    m.when_level([], lambda level: [wait((2400, 200, 1)[level]), turn_computer(ENEMY, 'on')])
    m.when([], [look('dome-spot'), wait(30), m.talk('marr', 'Build first, march later. She knows we are here.', '먼저 키우고, 그다음에 진군한다. 저쪽도 우리가 온 걸 안다.', HORN)])
    m.when([is_value('patrol', 1)], [make(PERSON, 'warden', 'dome-spot', 3)]); m.when([is_set('foundry')], [make(PERSON, 'zenith', 'dome-spot', 1)])
    for amount in (1, 2): m.when([is_value('scrubbers', amount)], [make(PERSON, 'scrubber', 'dome-spot', amount)])
    m.when_level([], lambda level: [make(PERSON, 'bulwark', 'dome-spot', 3), make(PERSON, 'warden', 'dome-spot', 5), add_alloy(300)] if level == 0 else None)
    for name, amounts in (('west', (2, 3, 4)), ('north', (2, 3, 4)), ('east', (2, 3, 4))): m.when_level([], lambda level, name=name, amounts=amounts: [make(LURKERS, 'prowler', name, amounts[level]), make(LURKERS, 'harpooner', name, 1)])
    m.when([is_least('step', 1)], [wait(500), m.talk('voice', 'We were born under this breath. If you stop it, where will our children hide?', '우리는 이 숨결 아래에서 태어났다. 너희가 멈추면 우리 아이들은 어디에 숨겠느냐?', ALERT)])
    held = lambda ticks: [is_value('step', 2), {'type': 'timer', 'timer': 0, 'comparison': 'at-most', 'amount': 1800 - ticks}]
    m.when([is_least('stops', 1)], [play(SILENCE), m.talk('brack', 'Who turned off my money? Everybody in! Get that Stack back!', '누가 내 돈줄을 껐어? 전부 들어가! 스택 되찾아!')])
    for delay, player, groups in ((100, LURKERS, (('west', 'prowler', (2, 4, 5)),)), (450, RAIDS, (('foe-gate', 'runt', (3, 5, 8)), ('foe-gate', 'jack', (1, 2, 3)))), (850, LURKERS, (('north', 'prowler', (2, 3, 5)), ('east', 'ashhorn', (0, 1, 2)))), (1050, RAIDS, (('foe-gate', 'ram', (1, 1, 2)), ('foe-gate', 'jack', (1, 2, 3))))): m.send(held(delay), player, groups, 'stack-spot')
    # raids on the base until Venn is on the way, whatever the computer of the clan does
    for level, (first, gap) in enumerate(((360, 240), (260, 180), (250, 190))):
        for number in range(12):
            m.when([is_level(LEVELS[level]), is_value('step', 0), is_clear('over'), is_later((first + number * gap) * SECOND), has(ENEMY, tag='base')],
                   [make(RAIDS, 'runt', 'raid-spot', 2 + level + number // 2), make(RAIDS, 'jack', 'raid-spot', max(1, level) + number // 3)] + ([make(RAIDS, 'ram', 'raid-spot', number // 3)] if number > 2 else []) + [wait(2), attack(RAIDS, 'dome-spot', 'raid-spot'), say(m.new_text('Raiders are coming.', '약탈대가 옵니다.'))])
    m.when([has(RAIDS, location='home')], [attack(RAIDS, 'dome-spot', 'home'), wait(240)], True); m.when([is_value('step', 2), has(RAIDS, location='stack-place')], [attack(RAIDS, 'stack-spot', 'stack-place'), wait(160)], True)
    m.when([is_value('step', 2), has(LURKERS, location='stack-place')], [attack(LURKERS, 'stack-spot', 'stack-place'), wait(160)], True)
    m.when([is_value('step', 3), is_clear('over')], m.win([turn_computer(ENEMY, 'off'), set_smog('all', 0), look('stack-spot'), play(SILENCE), m.talk('venn', 'Do you hear that? No. Neither do I. For the first time in four hundred years.', '들리십니까? 아니지요. 저도 안 들립니다. 사백 년 만에 처음으로.'),
           m.talk('marr', 'Look up, Commander. That is what they called blue.', '위를 봐라, 지휘관. 저게 예전 사람들이 파랗다고 하던 색이다.'), m.talk('brack', 'Enjoy it, egg. What stops can be started. I am good with old machines.', '실컷 봐 둬, 알껍데기. 멈춘 건 다시 켤 수 있어. 내가 낡은 기계는 좀 만지거든.')]))
    m.lose([is_dead('venn')], 'Proctor Venn is dead.', '프록터 벤이 죽었습니다.', 'marr', ('Venn is down. Nobody else can read that machine. Fall back.', '벤이 쓰러졌다. 저 기계를 읽을 사람이 더는 없다. 후퇴해라.'))
    m.lose([is_dead('dome')], 'The Dome is lost.', '돔을 잃었습니다.', 'marr', ('The Dome is down. Close the lock. Close it!', '돔이 무너졌다. 문을 닫아라. 닫아!'))
    m.scatter([west, east, foe_west, foe_east], 9, 6, clear=((*foe, 20), (66, 20, 14), (94, 50, 14))); return m


MISSIONS = (make_first_air, make_grey_road, make_lockdown, make_quiet_machine)

if __name__ == '__main__':
    target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(groundtiles.RESOURCES, 'maps')
    for make_mission in MISSIONS: make_mission().write(target)
