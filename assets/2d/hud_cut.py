# Cuts the HUD art of source/hud into the pack's interface/hud folder, in screen pixels at interface scale 1 with a "-2x"
# detail, each a nine-slice picture with its borders:
#   interface/hud/console                                   the console plate along the bottom of the game screen, its rim at the top
#   interface/hud/resources                                 the plate the resources stand on, hanging from the top edge
#   interface/hud/button-normal, -hover, -pressed, -disabled the square command buttons
#   interface/hud/glass                                     dark glass in a thin gold rim: the portrait of a single unit and the unit slots
#   interface/hud/well                                      a flat well: the minimap and the selection panel
#   interface/hud/frame                                     the frame of a box of any size: its corners keep their size, its edges and its
#                                                           background repeat (SliceFill.REPEAT), so they join without a seam
# Usage: python assets/2d/hud_cut.py, then python assets/pack_index.py
import os, json
import numpy as np
from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__)); SOURCE = os.path.join(HERE, 'source', 'hud')
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'smogfront', 'pack', 'interface', 'hud'))

def load(name):
    a = np.asarray(Image.open(os.path.join(SOURCE, name + '.png')).convert('RGBA')).astype(np.float64)
    a[..., 3] = np.clip((a[..., 3] - 12.0) * 255.0 / (245.0 - 12.0), 0, 255)
    return a

def crop(a, left=0, top=0, right=None, bottom=None):
    part = a[top:bottom, left:right]; alpha = part[..., 3] > 128
    rows = np.where(alpha.any(axis=1))[0]; columns = np.where(alpha.any(axis=0))[0]
    return part[rows[0]:rows[-1] + 1, columns[0]:columns[-1] + 1]

def save(array, name, height, borders):
    """Saves a cut piece at a base height (width by its aspect) and twice that, with borders given in source pixels."""
    os.makedirs(OUT, exist_ok=True)
    source = Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA'); factor = height / source.height
    width = max(1, round(source.width * factor)); base = {key: max(1, round(value * factor)) for key, value in borders.items()}
    for n, suffix in ((1, ''), (2, '-2x')):
        source.resize((width * n, height * n), Image.LANCZOS).save(os.path.join(OUT, name + suffix + '.png'), optimize=True)
        definition = {'image': name + suffix + '.png', 'borders': {key: value * n for key, value in base.items()}}
        with open(os.path.join(OUT, name + suffix + '.json'), 'w', encoding='utf-8', newline='\n') as file:
            file.write(json.dumps(definition) + '\n')
    return width, base

def save_glass(screen, name, height, border):
    """Saves the glass inside the gold rim of the deep well, without its metal frame, in a rim of one pixel per detail drawn anew so it stays
    sharp; the border keeps the rim and the dark edge inside it out of the stretched middle."""
    gold = (screen[..., 0] > 110) & (screen[..., 0] - screen[..., 2] > 50) & (screen[..., 1] > 50)
    rows, columns = screen.shape[0], screen.shape[1]
    lines = [index for index in range(columns) if gold[rows // 4:rows * 3 // 4, index].mean() > 0.9]
    levels = [index for index in range(rows) if gold[index, columns // 4:columns * 3 // 4].mean() > 0.9]
    rim = np.median(screen[gold], axis=0)
    inside = screen[levels[0] + 3:levels[-1] - 2, lines[0] + 3:lines[-1] - 2]
    source = Image.fromarray(np.clip(inside, 0, 255).astype(np.uint8), 'RGBA'); width = round(source.width * height / source.height)
    os.makedirs(OUT, exist_ok=True)
    for n, suffix in ((1, ''), (2, '-2x')):
        picture = np.asarray(source.resize((width * n, height * n), Image.LANCZOS)).astype(np.float64)
        picture[..., 3] = 255
        picture[:n, :] = rim; picture[-n:, :] = rim; picture[:, :n] = rim; picture[:, -n:] = rim
        Image.fromarray(np.clip(picture, 0, 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, name + suffix + '.png'), optimize=True)
        definition = {'image': name + suffix + '.png', 'borders': {key: border * n for key in ('left', 'top', 'right', 'bottom')}}
        with open(os.path.join(OUT, name + suffix + '.json'), 'w', encoding='utf-8', newline='\n') as file:
            file.write(json.dumps(definition) + '\n')
    return width, {key: border for key in ('left', 'top', 'right', 'bottom')}

def shrink(array, width, height):
    return np.asarray(Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA').resize((width, height), Image.LANCZOS)).astype(np.float64)

def repeatable(array, length, axis):
    """Cuts a strip of a length that joins its own start, by fading what follows it into its first part."""
    array = np.moveaxis(array, axis, 1); fade = array.shape[1] - length
    share = np.linspace(0, 1, fade)[None, :, None]
    strip = array[:, :length].copy()
    strip[:, :fade] = array[:, :fade] * share + array[:, length:length + fade] * (1 - share)
    return np.moveaxis(strip, 1, axis)

def lay(under, over):
    share = over[..., 3:] / 255
    return np.dstack((under[..., :3] * (1 - share) + over[..., :3] * share, np.maximum(under[..., 3:], over[..., 3:])))

def save_frame(plate, well, name, corner, tile):
    """Saves a frame put together from the parts of the resource plate, at the "-2x" size and at half of it: its corners, its steel rim and
    the lit line, on a background in the plate's colours with the surface of the well. The edges and the background repeat every tile."""
    source = 104 / 56; size = 2 * corner + tile; cut = round(corner * source); long = round(tile * source); rim = 10
    middle = plate.shape[1] // 2

    # the background: the surface of the well without its broad light and dark parts, around the mean colour of the plate
    room = tile * 5 // 4; side = well.shape[0] * 7 // 10; edge = (well.shape[0] - side) // 2
    surface = shrink(well[edge:edge + side, edge:edge + side], room, room)
    wrapped = np.tile(repeatable(repeatable(surface, tile, 0), tile, 1), (3, 3, 1))
    broad = np.asarray(Image.fromarray(np.clip(wrapped, 0, 255).astype(np.uint8), 'RGBA').filter(ImageFilter.GaussianBlur(tile / 8))).astype(np.float64)
    inside = plate[30:80, middle - 400:middle + 400, :3]
    detail = (wrapped - broad)[..., :3].mean(axis=2, keepdims=True); detail *= inside.mean(axis=2).std() * 0.7 / max(detail.std(), 0.01)
    ground = np.clip(inside.mean(axis=(0, 1)) + detail, 0, 255)[tile - corner:tile - corner + size, tile - corner:tile - corner + size]
    picture = np.dstack((ground, np.full((size, size), 255.0)))

    # the edges: the plate's rim along the top, its side rim with the wear of the top one along the sides, the lit line along the bottom
    def strip(top, bottom, depth):
        part = shrink(repeatable(plate[top:bottom, middle - long:middle + long // 4], long, 1), tile, depth)
        return np.concatenate((part[:, -corner:], part, part[:, :corner]), axis=1)

    fade = 8; upper = strip(0, rim + 16, round((rim + 16) / source)); lower = strip(80, 104, round(24 / source))
    upper[-fade:, :, 3] *= np.linspace(1, 0, fade)[:, None]; lower[:fade, :, 3] *= np.linspace(0, 1, fade)[:, None]
    wear = strip(0, rim, round(rim / source))[..., :3].mean(axis=(0, 2)); wear = np.clip(wear / wear.mean(), 0.8, 1.25)
    for view, side in ((picture, plate[:, :cut]), (picture[:, ::-1], plate[:, -cut:][:, ::-1])):
        profile = shrink(side[36:58], corner, 12).mean(axis=0); depth = round((rim + 2) / source)
        view[:, :depth] = np.dstack((profile[None, :depth, :3] * wear[:, None, None], np.broadcast_to(profile[:depth, 3], (size, depth))))
    picture[:upper.shape[0]] = lay(picture[:upper.shape[0]], upper); picture[-lower.shape[0]:] = lay(picture[-lower.shape[0]:], lower)

    # the corners: cut out of the plate, fading into the edges and the background next to them
    ramp = np.clip((corner - np.arange(corner)) / 10.0, 0, 1)
    for bottom in (False, True):
        for mirrored in (False, True):
            part = plate[-cut:] if bottom else plate[:cut]
            part = shrink(part[:, -cut:][:, ::-1] if mirrored else part[:, :cut], corner, corner)
            share = (ramp[:, None] if not bottom else ramp[::-1][:, None]) * ramp[None, :]
            rows = slice(size - corner, size) if bottom else slice(0, corner); columns = slice(0, corner)
            view = picture[:, ::-1] if mirrored else picture; below = view[rows, columns].copy()
            alpha = part[..., 3:] / 255; cover = share[..., None]
            color = below[..., :3] * (1 - cover * alpha) + part[..., :3] * cover * alpha
            view[rows, columns] = np.dstack((color, below[..., 3:] * (1 - cover) + part[..., 3:] * cover))

    full = Image.fromarray(np.clip(picture, 0, 255).astype(np.uint8), 'RGBA')
    for n, suffix in ((1, ''), (2, '-2x')):
        (full if n == 2 else full.resize((size // 2, size // 2), Image.BOX)).save(os.path.join(OUT, name + suffix + '.png'), optimize=True)
        definition = {'image': name + suffix + '.png', 'borders': {key: corner // 2 * n for key in ('left', 'top', 'right', 'bottom')}}
        with open(os.path.join(OUT, name + suffix + '.json'), 'w', encoding='utf-8', newline='\n') as file:
            file.write(json.dumps(definition) + '\n')
    return size // 2, {key: corner // 2 for key in ('left', 'top', 'right', 'bottom')}

report = []
plate = crop(load('console-plate'))
report.append(('console', save(plate, 'console', 72, {'left': 132, 'top': 66, 'right': 132, 'bottom': 16})))
strip = crop(load('resource-plate'))
report.append(('resources', save(strip, 'resources', 28, {'left': 64, 'top': 9, 'right': 64, 'bottom': 11})))
buttons = load('command-buttons'); half = buttons.shape[0] // 2
for state, (left, top) in zip(('normal', 'hover', 'pressed', 'disabled'), ((0, 0), (half, 0), (0, half), (half, half))):
    piece = crop(buttons, left, top, left + half, top + half)
    report.append(('button-' + state, save(piece, 'button-' + state, 48, {'left': 84, 'top': 84, 'right': 84, 'bottom': 84})))
wells = load('wells'); middle = wells.shape[1] // 2
report.append(('glass', save_glass(crop(wells, 0, 0, middle, None), 'glass', 96, 4)))
report.append(('well', save(crop(wells, middle, 0, None, None), 'well', 96, {'left': 48, 'top': 48, 'right': 48, 'bottom': 48})))
report.append(('frame', save_frame(strip, crop(wells, middle, 0, None, None), 'frame', 36, 128)))
for name, (width, borders) in report: print('interface/hud/%s: width %d, borders %s' % (name, width, borders))
