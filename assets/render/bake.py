# Bakes the models in assets/models into the sprite sheets of the pack:
# renders the frames with Blender (render_sprites.py), builds the sheets (assemble.py), draws the production icons (icons.py)
# and writes the pack index (pack_index.py).
# Usage: python assets/render/bake.py [--blender <executable>] [--workers 3] [--cache <dir>] [--resume] [asset ...]
# Without asset names every model and every part of a model (parts.py) is baked. The frames of a baked asset are rendered anew unless --resume is given;
# --resume keeps the frames in the cache that have the density of scale.py and renders the missing ones.
# --blender: the Blender 5.2 LTS executable; default the BLENDER environment variable, else "blender" on the path.
# --workers: Blender processes that share the GPU, 3 by default.
# --cache: where the rendered frames go; default .cache/bake/frames. Previews and portraits go to .cache/bake/previews and .cache/bake/portraits.
import sys, os, glob, json, shutil, subprocess

HERE = os.path.dirname(os.path.abspath(__file__)); ASSETS = os.path.dirname(HERE); ROOT = os.path.dirname(ASSETS)
MODELS = os.path.join(ASSETS, 'models'); SPRITES = os.path.join(ROOT, 'src', 'main', 'resources', 'smogfront', 'pack', 'sprites'); OUTPUT = os.path.join(ROOT, '.cache', 'bake')
PREVIEWS = os.path.join(OUTPUT, 'previews'); PORTRAITS = os.path.join(OUTPUT, 'portraits')
sys.path.insert(0, HERE)
from parts import PARTS
from scale import BASE_PPM, render_ppm
ENGINE = ['--engine', 'eevee', '--look', 'graphic', '--ppm', str(BASE_PPM)]  # the look and the density of every baked sheet (scale.py)
ASSEMBLERS = 10

args = sys.argv[1:]
def option(name, default):
    if name in args:
        at = args.index(name); value = args[at + 1]; del args[at:at + 2]; return value
    return default
BLENDER = option('--blender', os.environ.get('BLENDER', 'blender')); WORKERS = int(option('--workers', '3')); CACHE = os.path.abspath(option('--cache', os.path.join(OUTPUT, 'frames')))
RESUME = '--resume' in args
if RESUME: args.remove('--resume')

models = sorted(glob.glob(os.path.join(MODELS, '*', '*.blend')))
names = [os.path.splitext(os.path.basename(m))[0] for m in models]
# the parts of models (parts.py) come after every model, since a part reads the density its whole model was rendered at
paths = dict(zip(names, models))
models += [paths[part['model']] + '::' + name for name, part in PARTS.items()]; names += list(PARTS)
unknown = [a for a in args if a not in names]
if unknown: sys.exit('no model for: ' + ', '.join(unknown))
if args: models = [m for m, n in zip(models, names) if n in args]; names = [n for n in names if n in args]
logs = os.path.join(CACHE, 'logs'); os.makedirs(logs, exist_ok=True)
def stale(name):
    # frames at another density than scale.py gives are rendered anew, also with --resume
    meta = os.path.join(CACHE, name, 'meta.json')
    return os.path.exists(meta) and json.load(open(meta))['ppm'] != render_ppm(PARTS[name]['model'] if name in PARTS else name)
for name in names:
    if not RESUME or stale(name): shutil.rmtree(os.path.join(CACHE, name), ignore_errors=True)

def run(commands, label):
    running = [(subprocess.Popen(command, stdout=open(os.path.join(logs, '%s%d.log' % (label, k)), 'w'), stderr=subprocess.STDOUT), k) for k, command in enumerate(commands)]
    failed = [k for process, k in running if process.wait() != 0]
    for k in range(len(commands)):
        text = open(os.path.join(logs, '%s%d.log' % (label, k)), errors='replace').read()
        if 'RENDER FAILED' in text or 'Traceback' in text or 'CUT AT THE PICTURE EDGE' in text or k in failed: sys.exit('%s %d failed, see %s' % (label, k, os.path.join(logs, '%s%d.log' % (label, k))))

workers = min(WORKERS, len(models))
print('rendering %d models with %d Blender processes' % (len(models), workers), flush=True)
run([[BLENDER, '--background', '--factory-startup', '--disable-autoexec', '--python', os.path.join(HERE, 'render_sprites.py'), '--', '--out', CACHE,
      '--loops', os.path.join(MODELS, 'loops.json'), '--share', '%d/%d' % (k, workers)] + ENGINE + models for k in range(workers)], 'render')
missing = [n for n in names if not os.path.exists(os.path.join(CACHE, n, 'meta.json'))]
if missing: sys.exit('not rendered: ' + ', '.join(missing))

for name in names: shutil.rmtree(os.path.join(SPRITES, name), ignore_errors=True)
parts = [names[k::ASSEMBLERS] for k in range(min(ASSEMBLERS, len(names)))]
print('assembling the sheets', flush=True)
run([[sys.executable, os.path.join(HERE, 'assemble.py'), '--previews', PREVIEWS, '--portraits', PORTRAITS, CACHE, SPRITES] + part for part in parts], 'assemble')
missing = [n for n in names if not os.path.exists(os.path.join(SPRITES, n, n + '.json'))]
if missing: sys.exit('not assembled: ' + ', '.join(missing))
subprocess.check_call([sys.executable, os.path.join(HERE, 'icons.py')] + names)
subprocess.check_call([sys.executable, os.path.join(ASSETS, 'pack_index.py')])
print('baked %d assets' % len(names))
