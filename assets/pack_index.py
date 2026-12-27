# Writes the sprite sheet, block sheet, tileset, font, picture and sound sections and the music entries of the pack index (pack.json) from the files in the pack. Other sections are kept.
# Also writes the visual sections of the content file (content.json): one visual and one animation set per name that a unit type ("visual",
# "module") or a motion profile ("visual") gives, and the animation kinds their sheets add to the engine's. A set shows the sheet of its name, or the sheets
# its entry lists by hand ("spriteSheets"), the sheet of its name first. The rest of the file is written by hand and kept; the file is written back with one
# entry per line.
# Sprite sheets: every sheet JSON under sprites/ (id = file name; <asset>.json, the clip list, is not a sheet) and effects/.
# Block sheets ("textureSheets"): the sprite sheets whose JSON names a .blocks file ("blocks", made by assets/render/assemble.py), which the game reads itself; the
# engine reads their animations from the same JSON.
# Tilesets: tiles/<name>.json with a tile size; one with a surface effect ("surface", made by assets/terrain/build.py) is also listed as a raw file under its name, which the game reads the effect from. Fonts: fonts/<name>.json with a cell size. Pictures: every other JSON with an "image", and every PNG no JSON names; id = path without extension.
# A "-2x" file is listed under its own id, which is how the engine finds the detail of <id>.
# Sounds: every WAV under sounds/; id = path under sounds/ without extension, such as weapons/warden-rifle-1.
# Music: every OGG under music/, in the raw file section ("files"); id = path without extension, such as music/field-1. The section's other entries are kept.
# Usage: python assets/pack_index.py
import os, json, glob

HERE = os.path.dirname(os.path.abspath(__file__)); PACK = os.path.normpath(os.path.join(HERE, '..', 'src', 'main', 'resources', 'smogfront', 'pack'))

def relative(path): return os.path.relpath(path, PACK).replace(os.sep, '/')

sheets = {}; blocks = {}; tilesets = {}; surfaces = {}; fonts = {}; pictures = {}; named = set(); programs = {}
for path in sorted(glob.glob(os.path.join(PACK, '**', '*.json'), recursive=True)):
    name = relative(path); stem = name[:-5]
    if name in ('pack.json', 'content.json'): continue
    data = json.load(open(path, encoding='utf-8')); folder = os.path.dirname(path)
    if not isinstance(data, dict) or not data.keys() & {'image', 'layers', 'blocks'}: continue  # a clip list or another file of the game's own
    images = [data[key] for key in ('image', 'teamMask') if key in data] + [layer['image'] for layer in data.get('layers', [])]
    named.update(relative(os.path.join(folder, image)) for image in images)
    if 'frameWidth' in data:
        key = os.path.basename(stem) if name.startswith(('sprites/', 'effects/')) else stem; sheets[key] = name; programs[key] = (data['rows'], list(data.get('animations', {})))
        if 'blocks' in data: blocks[key] = name
    elif 'tileWidth' in data:
        tilesets[os.path.basename(stem)] = name
        if 'surface' in data: surfaces[os.path.basename(stem)] = name
    elif 'cellWidth' in data: fonts[os.path.basename(stem)] = name
    else: pictures[stem] = name
for path in sorted(glob.glob(os.path.join(PACK, '**', '*.png'), recursive=True)):
    name = relative(path)
    if name not in named: pictures[name[:-4]] = name

for section in (sheets, tilesets, fonts, pictures):
    for key in section:
        if key.endswith('-2x') and key[:-3] not in section: raise SystemExit('detail without its base: ' + key)
target = os.path.join(PACK, 'pack.json')
index = json.load(open(target, encoding='utf-8')) if os.path.exists(target) else {'format': 1, 'namespace': 'smogfront'}
index['spriteSheets'] = sheets; index['textureSheets'] = blocks; index['tilesets'] = tilesets; index['pictures'] = pictures
if fonts: index['fonts'] = fonts
sounds = {relative(path)[len('sounds/'):-4]: relative(path) for path in sorted(glob.glob(os.path.join(PACK, 'sounds', '**', '*.wav'), recursive=True))}
index.pop('sounds', None)
if sounds: index['sounds'] = sounds
music = {relative(path)[:-4]: relative(path) for path in sorted(glob.glob(os.path.join(PACK, 'music', '*.ogg')))}
files = {key: value for key, value in index.pop('files', {}).items() if not key.startswith('music/') and key not in tilesets} | surfaces | music
if files: index['files'] = files

ENGINE_KINDS = ('idle', 'walk', 'attack', 'construct', 'death'); GENERATED = ('animationKinds', 'animationSets', 'visuals')

def entry(value): return json.dumps(value, ensure_ascii=False)

def write_content(path, content):
    lines = []
    for key, value in content.items():
        if isinstance(value, dict): body = '{\n' + ',\n'.join('    %s: %s' % (entry(k), entry(v)) for k, v in value.items()) + '\n  }'
        elif isinstance(value, list) and len(entry(value)) > 120: body = '[\n' + ',\n'.join('    ' + entry(v) for v in value) + '\n  ]'
        else: body = entry(value)
        lines.append('  %s: %s' % (entry(key), body))
    open(path, 'w', encoding='utf-8', newline='\n').write('{\n' + ',\n'.join(lines) + '\n}\n')

content_path = os.path.join(PACK, 'content.json')
if os.path.exists(content_path):
    content = json.load(open(content_path, encoding='utf-8')); wanted = []
    for holder in list(content.get('units', {}).values()) + list(content.get('motionProfiles', {}).values()):
        wanted += ([holder['visual']] if 'visual' in holder else []) + ([holder['module']] if 'module' in holder else [])
    wanted = list(dict.fromkeys(wanted)); listed = content.get('animationSets', {}); shown = {name: listed.get(name, {}).get('spriteSheets', [name]) for name in wanted}
    missing = [sheet for name in wanted for sheet in {name, *shown[name]} if sheet not in programs]
    if missing: raise SystemExit('content.json names no sprite sheet: ' + ', '.join(missing))
    kinds = sorted({kind for name in wanted for sheet in shown[name] for kind in programs[sheet][1]} - set(ENGINE_KINDS))
    generated = {'animationKinds': kinds, 'animationSets': {name: {'spriteSheets': shown[name]} if shown[name] != [name] else {} for name in wanted},
                 'visuals': {name: ({'facings': programs[name][0]} if programs[name][0] > 1 else {}) | {'animationSet': name} for name in wanted}}
    if not kinds: del generated['animationKinds']
    rest = {key: value for key, value in content.items() if key not in GENERATED and key != 'format'}
    write_content(content_path, {'format': content.get('format', 1)} | generated | rest)
    index['content'] = 'content.json'
    print('content.json: %d visuals, %d own animation kinds' % (len(wanted), len(kinds)))
json.dump(index, open(target, 'w', encoding='utf-8', newline='\n'), indent=2); open(target, 'a', encoding='utf-8', newline='\n').write('\n')
print('pack.json: %d sprite sheets (%d of blocks), %d tilesets, %d fonts, %d pictures, %d sounds, %d music tracks' % (len(sheets), len(blocks), len(tilesets), len(fonts), len(pictures), len(sounds), len(music)))
