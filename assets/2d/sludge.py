# Draws the pictures of the surface effect of the sludge (client/SurfaceGlints; the sludge tiles are rendered by assets/terrain/build.py) into the pack:
#   tiles/sludge-glint.png    a soft streak of light that drifts over the surface, pale and warm, white enough for the game to tint
#   tiles/sludge-bubble.png   a ring of a bubble that swells and bursts, with a lit rim on its upper left
# Transparent pixels carry the colour of the picture, so that linear sampling shows no dark fringe.
# Usage: python assets/2d/sludge.py
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'tiles'))


def glint():
    width, height = 96, 32; yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)
    u = (xx + 0.5 - width / 2) / (width / 2); v = (yy + 0.5 - height / 2) / (height / 2)
    along = np.exp(-(u / 0.62) ** 4); across = np.exp(-(v / 0.5) ** 2)
    broken = 0.75 + 0.25 * np.cos(u * 7.0 + 0.6) * np.cos(u * 3.1)
    core = np.exp(-(u / 0.35) ** 2 - (v / 0.2) ** 2) * 0.3
    alpha = np.clip(along * across * broken * 0.6 + core, 0.0, 1.0)
    color = np.zeros((height, width, 4), np.float32); color[..., 0] = 236; color[..., 1] = 226; color[..., 2] = 196; color[..., 3] = alpha * 255
    return Image.fromarray(np.round(color).astype(np.uint8), 'RGBA')


def bubble():
    size = 32; yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    dx = xx + 0.5 - size / 2; dy = yy + 0.5 - size / 2; radius = np.sqrt(dx * dx + dy * dy)
    ring = np.exp(-((radius - 11.0) / 1.3) ** 2)
    lit = np.clip((-dx - dy) / (radius + 1e-6), 0.0, 1.0) * np.exp(-((radius - 10.0) / 1.0) ** 2)
    alpha = np.clip(ring * 0.55 + lit * 0.6, 0.0, 1.0)
    color = np.zeros((size, size, 4), np.float32); color[..., 0] = 214; color[..., 1] = 204; color[..., 2] = 168; color[..., 3] = alpha * 255
    return Image.fromarray(np.round(color).astype(np.uint8), 'RGBA')


os.makedirs(OUT, exist_ok=True)
for name, picture in (('sludge-glint', glint()), ('sludge-bubble', bubble())):
    path = os.path.join(OUT, name + '.png'); picture.save(path, optimize=True)
    print('tiles/%s: %dx%d %s' % (name, picture.width, picture.height, picture.mode))
