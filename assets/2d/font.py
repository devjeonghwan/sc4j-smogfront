# Draws the interface fonts of the pack, glyph sheets of equal cells with their definitions, each with a "-2x" detail:
# fonts/body (the texts), fonts/heading (titles, tabs and buttons of the menus) and fonts/display (large banners and titles).
# Latin: Aileron Regular (CC0, https://dotcolon.net/fonts/aileron) as Pillow ships it; the heading and display faces are drawn with a stroke
# of the glyph colour. Hangul: Pretendard (SIL OFL 1.1, assets/fonts), Medium for body and display, Bold for heading.
# Hangul sets: body has all 11172 syllables and the compatibility jamo, for typed names and chat; heading has the 2350 syllables of
# KS X 1001 and every syllable of the Korean texts; display has the syllables of the Korean texts only. The Korean texts are every *_ko.properties
# file of the text folder and the campaign files. Run again after the Korean texts change.
# White, the alpha channel is the coverage. The sheets are about square, the characters in definition order.
# Usage: python assets/2d/font.py
import os, json, math, re
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.normpath(os.path.join(HERE, '..', '..'))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'pack', 'fonts')
HANGUL_FONTS = os.path.join(ROOT, 'assets', 'fonts')
TEXTS = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'text')
CAMPAIGNS = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'campaigns')

LATIN = ''.join(chr(code) for code in range(32, 127)); MINIMUM_COLUMNS = 16
JAMO = ''.join(chr(code) for code in range(0x3131, 0x3164))
ALL_SYLLABLES = ''.join(chr(code) for code in range(0xAC00, 0xD7A4))
COMMON_SYLLABLES = ''.join(bytes((lead, trail)).decode('euc_kr') for lead in range(0xB0, 0xC9) for trail in range(0xA1, 0xFF))

def read_used_syllables():
    text = ''.join(open(os.path.join(TEXTS, name), encoding='utf-8').read() for name in sorted(os.listdir(TEXTS)) if name.endswith('_ko.properties'))
    text += ''.join(open(os.path.join(CAMPAIGNS, name), encoding='utf-8').read() for name in sorted(os.listdir(CAMPAIGNS)))
    return ''.join(sorted(set(re.findall('[\uac00-\ud7a3]', text))))

USED_SYLLABLES = read_used_syllables()
HANGUL_SETS = {'all': JAMO + ALL_SYLLABLES, 'common': ''.join(sorted(set(COMMON_SYLLABLES + USED_SYLLABLES))), 'used': USED_SYLLABLES}
# name: font size, cell, row of the baseline in a cell, stroke, space between glyphs and advance of a space, all at the base size;
# then the Hangul face, its stroke and its set
FONTS = {'body': (15, (18, 22), 17, 0, 1, 4, 'Pretendard-Medium.otf', 0, 'all'),
         'heading': (20, (26, 28), 21, 1, 2, 6, 'Pretendard-Bold.otf', 0, 'common'),
         'display': (40, (52, 54), 41, 1, 3, 11, 'Pretendard-Medium.otf', 1, 'used')}

assert len(COMMON_SYLLABLES) == 2350 and len(ALL_SYLLABLES) == 11172
os.makedirs(OUT, exist_ok=True)
for name, (size, cell, baseline, stroke, spacing, space, hangul_file, hangul_stroke, hangul_set) in FONTS.items():
    characters = LATIN + HANGUL_SETS[hangul_set]
    for scale, suffix in ((1, ''), (2, '-2x')):
        latin = ImageFont.load_default(size=size * scale); hangul = ImageFont.truetype(os.path.join(HANGUL_FONTS, hangul_file), size * scale)
        cw, ch = cell[0] * scale, cell[1] * scale
        columns = max(MINIMUM_COLUMNS, math.ceil(math.sqrt(len(characters) * ch / cw))); rows = -(-len(characters) // columns)
        coverage = Image.new('L', (cw * columns, ch * rows), 0); draw = ImageDraw.Draw(coverage)
        for index, character in enumerate(characters):
            font, width = (latin, stroke * scale) if character in LATIN else (hangul, hangul_stroke * scale)
            left, top, right, bottom = font.getbbox(character, anchor='ls', stroke_width=width)
            if right - left > cw - 2 or -top > baseline * scale or bottom > ch - baseline * scale: raise SystemExit('glyph %r of %s does not fit its cell' % (character, name))
            draw.text(((index % columns) * cw + 1 - left, (index // columns) * ch + baseline * scale), character, font=font, fill=255, anchor='ls',
                      stroke_width=width, stroke_fill=255)
        sheet = Image.new('RGBA', coverage.size, (255, 255, 255, 0)); sheet.putalpha(coverage); sheet.save(os.path.join(OUT, '%s%s.png' % (name, suffix)), optimize=True)
        definition = {'image': '%s%s.png' % (name, suffix), 'cellWidth': cw, 'cellHeight': ch, 'characters': characters, 'lineHeight': ch, 'spacing': spacing * scale,
                      'spaceAdvance': space * scale}
        path = os.path.join(OUT, '%s%s.json' % (name, suffix))
        json.dump(definition, open(path, 'w', encoding='utf-8', newline='\n'), ensure_ascii=False); open(path, 'a', newline='\n').write('\n')
        print('fonts/%s%s: %d characters (%d Hangul) in cells of %dx%d, sheet %dx%d' % (name, suffix, len(characters), len(characters) - len(LATIN), cw, ch,
                                                                                 coverage.width, coverage.height))
