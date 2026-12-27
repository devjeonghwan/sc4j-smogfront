# Writes and reads the block sheets of the pack (.blocks): the textures of a sprite sheet, block-compressed, that the game uploads as they are.
# A .blocks file is the 4 bytes "SFBS", the header length as a 32 bit little-endian number and the header in UTF-8 JSON ({"width", "height":
# the texture size; "frameWidth", "frameHeight": the cell size; "frames": the frame count; "atlasColumns": cells per texture row, frame k in
# cell (k % atlasColumns, k // atlasColumns); "layers": [{"name", "format", "size", "file"}]}), then the bytes of each layer without a "file" in
# order, BC3 blocks row by row. "file" names the file beside it that holds the bytes of the layer and nothing else: <sheet>-team.blocks. Layer "colour" holds the picture in straight alpha; layer "team", absent without team colour, is white with the team colour mask in
# alpha, weighted by the picture's coverage. A sheet whose frames do not fit LIMIT pixels across in one row per facing has its frames
# wrapped into more rows of cells, in frame order. The colour of transparent pixels is filled from their neighbours before encoding, so the
# edge blocks spend no end point on black.
import os, sys, json, struct
import numpy as np
from quicktex import RawTexture
from quicktex.s3tc.bc3 import BC3Encoder, BC3Decoder, BC3Texture

LIMIT = 16384; BLOCK = 4; LEVEL = 10; BLEED_STEPS = 4  # LEVEL: the encoder level, within 0.1 dB of its best (18)
MAGIC = b'SFBS'

def bleed(rgba):
    # fills the colour of transparent pixels from their opaque neighbours, BLEED_STEPS pixels deep
    out = rgba.astype(np.float32); filled = rgba[..., 3] > 0
    for _ in range(BLEED_STEPS):
        total = np.zeros(out.shape[:2] + (3,), np.float32); count = np.zeros(out.shape[:2], np.float32)
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0), (1, 1), (-1, -1), (1, -1), (-1, 1)):
            near = np.roll(filled, (dy, dx), (0, 1)); total += np.roll(out[..., :3], (dy, dx), (0, 1)) * near[..., None]; count += near
        grow = ~filled & (count > 0); out[grow, :3] = total[grow] / count[grow, None]; filled = filled | grow
    out[..., 3] = rgba[..., 3]; return out.round().astype(np.uint8)

def encode(rgba):
    h, w = rgba.shape[:2]; return BC3Encoder(LEVEL).encode(RawTexture.frombytes(np.ascontiguousarray(rgba).tobytes(), w, h)).tobytes()

def wrap(count, columns, rows, fw, fh):
    # cells per texture row: the clip's frames, or fewer when a row of them is wider than LIMIT or the rows are taller
    if columns * fw <= LIMIT and rows * fh <= LIMIT: return columns
    across = max(1, LIMIT // fw)
    if -(-count // across) * fh > LIMIT: sys.exit('%dx%d frames of %dx%d do not fit a texture of %d' % (columns, rows, fw, fh, LIMIT))
    return across

def to_atlas(a, count, columns, fw, fh, across):
    # a sheet laid out one row per facing, moved into cells of across per row in frame order
    if across == columns: return a
    out = np.zeros((-(-count // across) * fh, across * fw) + a.shape[2:], a.dtype)
    for frame in range(count):
        row, column = divmod(frame, columns); y, x = divmod(frame, across)
        out[y * fh:(y + 1) * fh, x * fw:(x + 1) * fw] = a[row * fh:(row + 1) * fh, column * fw:(column + 1) * fw]
    return out

def write_layers(path, header, layers):
    # layers: (name, BC3 bytes); the first one follows the header, every other one has a file of its own
    listed = []; stem = path[:-len('.blocks')]
    for index, (name, data) in enumerate(layers):
        listed.append({'name': name, 'format': 'BC3', 'size': len(data)}); own = '%s-%s.blocks' % (stem, name)
        if index > 0:
            listed[-1]['file'] = os.path.basename(own)
            with open(own, 'wb') as file: file.write(data)
    text = json.dumps(dict(header, layers=listed)).encode('utf-8')
    with open(path, 'wb') as file: file.write(MAGIC + struct.pack('<I', len(text)) + text + layers[0][1])

def write_blocks(path, colour, team, count, fw, fh, across):
    # colour: RGBA in straight alpha; team: the team layer's alpha, all zero for none. Returns the texture size and the bytes of the layers.
    h, w = colour.shape[:2]; layers = [('colour', encode(bleed(colour)))]
    if team.max() > 0:
        white = np.full((h, w, 4), 255, np.uint8); white[..., 3] = team; layers.append(('team', encode(white)))
    write_layers(path, {'width': w, 'height': h, 'frameWidth': fw, 'frameHeight': fh, 'frames': count, 'atlasColumns': across}, layers)
    return w, h, sum(len(data) for _, data in layers)

def read_blocks(path):
    # the header and each layer decoded to RGBA (uint8, height x width x 4) by name
    data = open(path, 'rb').read()
    if data[:4] != MAGIC: sys.exit('%s: no block sheet' % path)
    length = struct.unpack('<I', data[4:8])[0]; header = json.loads(data[8:8 + length].decode('utf-8')); offset = 8 + length; layers = {}
    for layer in header['layers']:
        if 'file' in layer: stored = open(os.path.join(os.path.dirname(path), layer['file']), 'rb').read()
        else: stored = data[offset:offset + layer['size']]; offset += layer['size']
        texture = BC3Texture.from_bytes(stored, header['width'], header['height'])
        layers[layer['name']] = np.frombuffer(BC3Decoder().decode(texture).tobytes(), np.uint8).reshape(header['height'], header['width'], 4)
    return header, layers

def frame_of(header, layer, frame):
    # the cell of a frame in a decoded layer
    y, x = divmod(frame, header['atlasColumns']); fw, fh = header['frameWidth'], header['frameHeight']
    return layer[y * fh:(y + 1) * fh, x * fw:(x + 1) * fw]
