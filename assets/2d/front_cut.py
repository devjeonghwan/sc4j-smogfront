# Cuts the front-end art of source/front into the pack's ui folder, in screen pixels with a "-2x" detail where the screen
# can show more than the base:
#   ui/title-sky, ui/title-far, ui/title-mid, ui/title-near   layers of the title backdrop, 2048x1152 (the far layer toned into the haze)
#   ui/panel                                                   nine-slice panel frame, its plate a little see-through
#   ui/button-normal, -hover, -pressed, -disabled              nine-slice wide buttons
#   ui/portrait-seren, -faber, -caligo                         faction portraits, 384x576
#   ui/person-<name>, ui/face-<name>                           the people of the campaign, 384x576, and their faces, 96x96
#   ui/network-link, ui/network-local                         pictures of the two networks, 768x512
# Usage: python assets/2d/front_cut.py, then python assets/pack_index.py
import os, json
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__)); SOURCE = os.path.join(HERE, 'source', 'front')
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'ui'))
HAZE = np.array([196.0, 164.0, 122.0])

def load(name): return np.asarray(Image.open(os.path.join(SOURCE, name + '.png')).convert('RGBA')).astype(np.float64)

def picture(array): return Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA')

def clean_alpha(a, floor=12.0, top=245.0):
    out = a.copy(); out[..., 3] = np.clip((a[..., 3] - floor) * 255.0 / (top - floor), 0, 255); return out

def save(image, name, definition=None):
    os.makedirs(os.path.dirname(os.path.join(OUT, name)), exist_ok=True)
    image.save(os.path.join(OUT, name + '.png'), optimize=True)
    path = os.path.join(OUT, name + '.json')
    if definition is not None:
        d = {'image': os.path.basename(name) + '.png'}; d.update(definition)
        json.dump(d, open(path, 'w', encoding='utf-8', newline='\n')); open(path, 'a', newline='\n').write('\n')
    elif os.path.exists(path): os.remove(path)

def save_pair(image, name, size, borders=None):
    for n, suffix in ((1, ''), (2, '-2x')):
        definition = None if borders is None else {'borders': {key: value * n for key, value in borders.items()}}
        save(image.resize((size[0] * n, size[1] * n), Image.LANCZOS), name + suffix, definition)

# the title backdrop: the sky as it is, the far layer pushed into the haze, the others with clean edges
save(picture(load('backdrop-sky')).convert('RGB').convert('RGBA'), 'title-sky')
far = clean_alpha(load('backdrop-far')); far[..., :3] = far[..., :3] * 0.62 + HAZE * 0.38 - 26; far[..., 3] *= 0.92
save(picture(far), 'title-far')
save(picture(clean_alpha(load('backdrop-mid'))), 'title-mid')
save(picture(clean_alpha(load('backdrop-near'))), 'title-near')

# the panel frame: the whole source, the plate inside the frame made a little see-through
frame = clean_alpha(load('panel-frame')); size = frame.shape[0]; inner = int(size * 0.075)
plate = frame[inner:size - inner, inner:size - inner]; plate[..., 3] = np.minimum(plate[..., 3], 232)
save_pair(picture(frame), 'panel', (160, 160), {'left': 24, 'top': 24, 'right': 24, 'bottom': 24})

# the four buttons, stacked in the source: each band of rows with pixels, cut to its pixels
buttons = clean_alpha(load('buttons-wide')); rows = buttons[..., 3].max(axis=1) > 40; bands = []; start = None
for y, on in enumerate(list(rows) + [False]):
    if on and start is None: start = y
    elif not on and start is not None:
        if y - start > 40: bands.append((start, y))
        start = None
if len(bands) != 4: raise SystemExit('expected 4 buttons, found %d' % len(bands))
for state, (top, bottom) in zip(('normal', 'hover', 'pressed', 'disabled'), bands):
    band = buttons[top:bottom]; columns = np.where(band[..., 3].max(axis=0) > 40)[0]
    save_pair(picture(band[:, columns[0]:columns[-1] + 1]), 'button-' + state, (232, 44), {'left': 26, 'top': 12, 'right': 26, 'bottom': 12})

for faction in ('seren', 'faber', 'caligo'):
    save_pair(picture(load('faction-' + faction)).convert('RGB').convert('RGBA'), 'portrait-' + faction, (384, 576))
for person, (left, top, side) in {'marr': (300, 380, 420), 'venn': (290, 470, 420), 'brack': (310, 420, 430), 'voice': (310, 620, 460)}.items():
    image = picture(load('person-' + person)).convert('RGB').convert('RGBA'); save_pair(image, 'person-' + person, (384, 576)); save_pair(image.crop((left, top, left + side, top + side)), 'face-' + person, (96, 96))
for network in ('link', 'local'):
    save_pair(picture(load('network-' + network)).convert('RGB').convert('RGBA'), 'network-' + network, (768, 512))
print('front art cut into', OUT)
