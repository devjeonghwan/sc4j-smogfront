# Draws the pictures of the fall of a building (client/DeathBursts) into the pack's effects folder:
# - debris-metal.png, debris-panel.png, debris-timber.png: one row of square frames each, grey pieces that the game tints, lit from the top
#   left: bent plates and bolts (metal), thin flat panels with a bright edge (panel), splinters and ragged hide (timber);
# - scorch.png: a dark mottled blotch with a ragged rim, grey, that the game tints and lays flat on the ground.
# Transparent pixels carry the mean grey of their picture, so that linear sampling shows no dark fringe. The same seed writes the same bytes.
# Usage: python assets/2d/blast.py [<pack effects folder>]
import os
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'effects'))

PIECE = 32         # pixels of one debris frame
PIECES = 16        # frames per debris sheet
GROUND = 256       # pixels of the scorch
SUPER = 4          # supersampling of the drawing
SEED = 9187


def finish(grey, alpha):
    # packs a grey picture with straight alpha, transparent pixels at the picture's mean grey
    covered = alpha > 1e-3
    mean = float((grey * alpha).sum() / max(alpha.sum(), 1e-6))
    grey = np.where(covered, grey, mean)
    picture = np.zeros(grey.shape + (4,), np.uint8)
    picture[..., 0] = picture[..., 1] = picture[..., 2] = np.round(np.clip(grey, 0, 1) * 255).astype(np.uint8)
    picture[..., 3] = np.round(np.clip(alpha, 0, 1) * 255).astype(np.uint8)
    return picture


def shrink(layer, size):
    return np.asarray(Image.fromarray(layer.astype(np.float32), 'F').resize((size, size), Image.BOX), dtype=np.float32)


def outline(random, corners, reach, stretch):
    # a ragged outline about the middle of a frame, in supersampled pixels
    size = PIECE * SUPER; middle = size / 2
    angles = np.sort(random.random(corners) * 2 * np.pi)
    turn = random.random() * 2 * np.pi
    points = []
    for angle in angles:
        radius = reach * size * random.uniform(0.55, 1.0)
        x = np.cos(angle) * radius * stretch; y = np.sin(angle) * radius / stretch
        points.append((middle + x * np.cos(turn) - y * np.sin(turn), middle + x * np.sin(turn) + y * np.cos(turn)))
    return points


def shade(mask, random, base, grain):
    # lights a mask from the top left: a bright rim on the lit side, a dark one on the other, and a grain
    size = mask.shape[0]
    blurred = np.asarray(Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(size / 40)), np.float32) / 255
    gradient_y, gradient_x = np.gradient(blurred)
    light = np.clip(-(gradient_x + gradient_y) * size / 6, -1, 1)
    noise = random.random((size // 8, size // 8)).astype(np.float32)
    noise = np.asarray(Image.fromarray(noise, 'F').resize((size, size), Image.BICUBIC), np.float32)
    return np.clip(base + 0.35 * light + grain * (noise - 0.5), 0, 1)


def metal(random):
    size = PIECE * SUPER
    picture = Image.new('L', (size, size)); draw = ImageDraw.Draw(picture)
    kind = random.integers(3)
    if kind == 0:
        draw.polygon(outline(random, random.integers(4, 7), 0.42, random.uniform(1.0, 1.6)), fill=255)
    elif kind == 1:
        draw.polygon(outline(random, 4, 0.45, random.uniform(1.8, 2.6)), fill=255)
    else:
        draw.line([(size * 0.18, size * 0.7), (size * 0.5, size * 0.42), (size * 0.84, size * 0.36)], fill=255, width=int(size * 0.16))
        draw.ellipse([size * 0.12, size * 0.6, size * 0.3, size * 0.78], fill=255)
    mask = np.asarray(picture, np.float32) / 255
    grey = shade(mask, random, random.uniform(0.45, 0.6), 0.25)
    for _ in range(random.integers(0, 3)):
        x, y = random.uniform(0.3, 0.7) * size, random.uniform(0.3, 0.7) * size
        hole = Image.new('L', (size, size))
        ImageDraw.Draw(hole).ellipse([x - size * 0.04, y - size * 0.04, x + size * 0.04, y + size * 0.04], fill=255)
        grey = np.where(np.asarray(hole) > 0, grey * 0.5, grey)
    return grey, mask


def panel(random):
    size = PIECE * SUPER
    picture = Image.new('L', (size, size)); draw = ImageDraw.Draw(picture)
    draw.polygon(outline(random, random.integers(3, 6), 0.46, random.uniform(1.2, 2.2)), fill=255)
    mask = np.asarray(picture, np.float32) / 255
    grey = shade(mask, random, random.uniform(0.72, 0.85), 0.12)
    inner = np.asarray(Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(9)), np.float32) / 255
    return np.where((mask > 0) & (inner == 0), 1.0, grey), mask


def timber(random):
    size = PIECE * SUPER
    picture = Image.new('L', (size, size)); draw = ImageDraw.Draw(picture)
    if random.random() < 0.6:
        length = random.uniform(0.6, 0.9) * size; width = random.uniform(0.08, 0.16) * size; angle = random.random() * np.pi
        middle = size / 2; dx = np.cos(angle) * length / 2; dy = np.sin(angle) * length / 2
        draw.line([(middle - dx, middle - dy), (middle + dx, middle + dy)], fill=255, width=int(width))
        draw.polygon([(middle + dx, middle + dy), (middle + dx * 1.15 + dy * 0.1, middle + dy * 1.15 - dx * 0.1), (middle + dx * 0.9, middle + dy * 0.9)],
                     fill=255)
    else:
        draw.polygon(outline(random, random.integers(6, 10), 0.4, random.uniform(1.0, 1.5)), fill=255)
    mask = np.asarray(picture, np.float32) / 255
    grey = shade(mask, random, random.uniform(0.5, 0.65), 0.35)
    return grey, mask


def sheet(random, draw_piece, name, out):
    atlas = np.zeros((PIECE, PIECE * PIECES, 4), np.uint8)
    for index in range(PIECES):
        grey, mask = draw_piece(random)
        covered = shrink(mask, PIECE)
        cell = finish(shrink(grey * mask, PIECE) / np.maximum(covered, 1e-6), covered)
        cell[[0, -1], :, 3] = 0; cell[:, [0, -1], 3] = 0
        atlas[:, index * PIECE:(index + 1) * PIECE] = cell
    Image.fromarray(atlas, 'RGBA').save(os.path.join(out, name), optimize=True)


def scorch(random, out):
    size = GROUND * SUPER
    axis = (np.arange(size, dtype=np.float32) + 0.5) / size * 2 - 1
    x, y = np.meshgrid(axis, axis); distance = np.sqrt(x * x + y * y); angle = np.arctan2(y, x)

    def noise(cells):
        grid = random.random((cells, cells)).astype(np.float32)
        return np.asarray(Image.fromarray(grid, 'F').resize((size, size), Image.BICUBIC), np.float32)

    rim = 0.8 + 0.035 * np.sin(angle * 5 + random.random() * 6) + 0.025 * np.sin(angle * 11 + random.random() * 6) + 0.12 * (noise(9) - 0.5)
    body = np.clip((rim - distance) / 0.35, 0, 1) ** 0.8
    mottle = 0.6 * noise(14) + 0.4 * noise(40)
    alpha = np.clip(body * (0.55 + 0.6 * mottle), 0, 1)
    grey = np.clip(0.25 + 0.5 * distance * (mottle - 0.3), 0, 1)
    Image.fromarray(finish(shrink(grey, GROUND), shrink(alpha, GROUND)), 'RGBA').save(os.path.join(out, 'scorch.png'), optimize=True)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else OUT
    random = np.random.default_rng(SEED)
    sheet(random, metal, 'debris-metal.png', out)
    sheet(random, panel, 'debris-panel.png', out)
    sheet(random, timber, 'debris-timber.png', out)
    scorch(random, out)
    print('%s: three debris sheets of %d frames of %d pixels and the scorch of %d pixels' % (out, PIECES, PIECE, GROUND))


if __name__ == '__main__':
    main()
