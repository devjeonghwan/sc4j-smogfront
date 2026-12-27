# Draws the soft cloud puffs of the client's particle system (client/particle) into one atlas: effects/smoke-puffs.png in the pack.
# Each row is one puff variant, each column the same puff turned by a share of a full turn (column / COLUMNS), so that a particle turns by
# choosing its column; the canvas draws no turned textures. A puff is a cluster of soft lobes mottled by noise: bright lobe centres, darker
# creases between the lobes, a ragged soft rim, grey so that the game tints it. Transparent pixels carry the puff's mean grey, so that linear
# sampling shows no dark fringe. The same seed writes the same bytes.
# Usage: python assets/2d/puffs.py
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'effects', 'smoke-puffs.png'))

CELL = 96          # pixels of one puff in the atlas
COLUMNS = 32       # turn steps per variant
VARIANTS = 6       # rows
SUPER = 3          # supersampling of the drawing
SEED = 7341

def noise(random, size, cells):
    grid = random.random((cells, cells)).astype(np.float32)
    tiled = np.tile(grid, (3, 3))
    picture = Image.fromarray(tiled).resize((size * 3, size * 3), Image.BICUBIC)
    return np.asarray(picture, dtype=np.float32)[size:size * 2, size:size * 2]

def fbm(random, size, octaves):
    total = np.zeros((size, size), np.float32); weight = 0.0
    for index, cells in enumerate(octaves):
        amount = 0.55 ** index; total += noise(random, size, cells) * amount; weight += amount
    return total / weight

def puff(random, size):
    axis = (np.arange(size, dtype=np.float32) + 0.5) / size - 0.5
    x, y = np.meshgrid(axis, axis)
    lobes = random.integers(6, 10)
    union = np.ones((size, size), np.float32); peak = np.zeros((size, size), np.float32)
    for index in range(lobes):
        angle = random.random() * 2 * np.pi; reach = 0.22 * np.sqrt(random.random()) if index else 0.0
        centre_x = np.cos(angle) * reach; centre_y = np.sin(angle) * reach
        radius = random.uniform(0.12, 0.19) if index else random.uniform(0.2, 0.23)
        bump = np.exp(-((x - centre_x) ** 2 + (y - centre_y) ** 2) / (radius * radius) * 1.6)
        union *= 1 - 0.85 * bump; peak = np.maximum(peak, bump)
    density = 1 - union
    ragged = fbm(random, size, (4, 7, 13, 25))
    fine = fbm(random, size, (8, 16, 32))
    density = density * (0.55 + 0.8 * ragged) * (0.85 + 0.3 * fine)
    rim = np.clip((0.49 - np.sqrt(x ** 2 + y ** 2)) / 0.14, 0, 1) ** 1.5
    alpha = np.clip((density - 0.08) / 0.85, 0, 1) ** 1.25 * rim
    light = 0.5 + 0.42 * peak ** 0.8 + 0.3 * (fine - 0.5) + 0.16 * (ragged - 0.5)
    return np.clip(light, 0, 1), np.clip(alpha, 0, 1)

def turn(light, alpha, degrees):
    pictures = []
    for layer in (light * alpha, alpha):
        picture = Image.fromarray(layer.astype(np.float32), 'F').rotate(degrees, Image.BICUBIC)
        pictures.append(np.asarray(picture.resize((CELL, CELL), Image.BOX), dtype=np.float32))
    premultiplied, covered = pictures
    covered = np.clip(covered, 0, 1)
    grey = np.divide(premultiplied, covered, out=np.zeros_like(covered), where=covered > 1e-3)
    return np.clip(grey, 0, 1), covered

def main():
    random = np.random.default_rng(SEED)
    atlas = np.zeros((CELL * VARIANTS, CELL * COLUMNS, 4), np.uint8)
    for variant in range(VARIANTS):
        light, alpha = puff(random, CELL * SUPER)
        for column in range(COLUMNS):
            grey, covered = turn(light, alpha, 360.0 * column / COLUMNS)
            mean = float((grey * covered).sum() / max(covered.sum(), 1e-6))
            grey = np.where(covered > 1e-3, grey, mean)
            cell = atlas[variant * CELL:(variant + 1) * CELL, column * CELL:(column + 1) * CELL]
            cell[..., 0] = cell[..., 1] = cell[..., 2] = np.round(grey * 255).astype(np.uint8)
            cell[..., 3] = np.round(covered * 255).astype(np.uint8)
            cell[[0, -1], :, 3] = 0; cell[:, [0, -1], 3] = 0
    Image.fromarray(atlas, 'RGBA').save(OUT, optimize=True)
    print('%s: %d variants of %d turns, %dx%d pixels each' % (OUT, VARIANTS, COLUMNS, CELL, CELL))

if __name__ == '__main__':
    main()
