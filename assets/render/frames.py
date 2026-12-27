# Reads one layer of one frame from a render cache, from a picture per facing or from grid pictures that hold several facings each.
import os
import numpy as np
from PIL import Image

Image.MAX_IMAGE_PIXELS = None
_parts = {}

def _shadow(a):
    # a picture of the lit ground (sRGB) -> black with the shadow's opacity as alpha; the brightest ground of the picture counts as unshadowed
    v = a[..., :3].mean(axis=2) / 255.0; linear = np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4)
    lit = np.percentile(linear, 99.5)
    out = np.zeros_like(a); out[..., 3] = np.clip(1.0 - linear / max(lit, 1e-6), 0.0, 1.0) * 255.0
    return out

def _open(path, meta, name):
    a = np.array(Image.open(path).convert('RGBA')).astype(np.float32)
    return _shadow(a) if name == 's' and meta.get('shadowLayer') == 'light' else a

def _part(meta, row):
    # file part number and the cell inside that part for a facing
    grid = meta['grid']; i, j = row % grid['columns'], row // grid['columns']; pc, pr = grid['partColumns'], grid['partRows']
    across = -(-grid['columns'] // pc)
    return (j // pr) * across + i // pc, i % pc, j % pr

def has(folder, meta, column, row):
    if meta.get('grid'): return all(os.path.exists(os.path.join(folder, 'g%03d_k%02d_%s.png' % (column, _part(meta, row)[0], k))) for k in 'cms')
    return all(os.path.exists(os.path.join(folder, 'f%03d_r%02d_%s.png' % (column, row, k))) for k in 'cms')

def layer(folder, meta, column, row, name):
    if not meta.get('grid'): return _open(os.path.join(folder, 'f%03d_r%02d_%s.png' % (column, row, name)), meta, name)
    part, i, j = _part(meta, row); key = (folder, column, part)
    if _parts.get(name, (None, None))[0] != key: _parts[name] = (key, _open(os.path.join(folder, 'g%03d_k%02d_%s.png' % (column, part, name)), meta, name))
    w, h = meta['width'], meta['height']
    return _parts[name][1][j * h:(j + 1) * h, i * w:(i + 1) * w].copy()
