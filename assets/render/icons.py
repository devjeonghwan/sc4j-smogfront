# Draws the production icons of the pack, icons/production/<asset>, from the portraits a bake writes (the first idle frame at the rendered size):
# cut to the content, on 48x48 pixels with details of two, three and four times that size, each with its team mask beside it.
# Usage: python assets/render/icons.py [asset ...], then python assets/pack_index.py; bake.py runs it for the assets it bakes.
import os, sys, json
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.normpath(os.path.join(HERE, '..', '..')); OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'pack')
SPRITES = os.path.join(OUT, 'sprites'); PORTRAITS = os.path.join(ROOT, '.cache', 'bake', 'portraits')

def draw(names):
    """Draws the icons of the assets that have a portrait, of every asset without names."""
    os.makedirs(os.path.join(OUT, 'icons', 'production'), exist_ok=True); count = 0
    for asset in names or sorted(os.listdir(SPRITES)):
        index_path = os.path.join(SPRITES, asset, asset + '.json')
        if not os.path.isfile(index_path) or asset.startswith('map-'): continue
        if not os.path.isfile(os.path.join(PORTRAITS, asset + '.png')): continue
        colour = Image.open(os.path.join(PORTRAITS, asset + '.png')).convert('RGBA'); team = Image.open(os.path.join(PORTRAITS, asset + '_team.png')).convert('RGBA')
        bounds = colour.getbbox()
        if bounds is None: continue
        colour = colour.crop(bounds); team = team.crop(bounds)
        for n, suffix in ((48, ''), (96, '-2x'), (144, '-3x'), (192, '-4x')):
            k = min(n * 0.92 / colour.width, n * 0.92 / colour.height); size = (max(1, round(colour.width * k)), max(1, round(colour.height * k)))
            for picture, tail in ((colour, ''), (team, '_team')):
                canvas = Image.new('RGBA', (n, n), (0, 0, 0, 0)); canvas.alpha_composite(picture.resize(size, Image.LANCZOS), ((n - size[0]) // 2, (n - size[1]) // 2))
                canvas.save(os.path.join(OUT, 'icons', 'production', asset + suffix + tail + '.png'), optimize=True)
            json.dump({'image': asset + suffix + '.png', 'teamMask': asset + suffix + '_team.png'}, open(os.path.join(OUT, 'icons', 'production', asset + suffix + '.json'), 'w', newline='\n'), indent=1)
        count += 1
    print('production icons: %d assets' % count)

draw(sys.argv[1:])
