# The scale of the baked sprite sheets. Read by bake.py, render_sprites.py and assemble.py.
# The sheets hold BASE_PPM pixels per metre, twice the 16 the game draws at zoom 1, so they stay sharp up to zoom 2.
# People are drawn at four thirds of true scale so they read next to vehicles and buildings: they are rendered at twice BASE_PPM and their
# sheets are two thirds of the rendered frames. Every other asset is rendered at BASE_PPM.

BASE_PPM = 32
WORLD_PPM = 16  # pixels per metre of the game's world at zoom 1
PEOPLE = ('seren-tender', 'seren-warden', 'seren-proctor', 'caligo-drover', 'caligo-prowler', 'caligo-harpooner', 'caligo-pallbearer', 'caligo-vesper')


def render_ppm(model):
    # the pixels per metre a model is rendered at; a part of a model (parts.py) is rendered at its model's
    return BASE_PPM * 2 if model in PEOPLE else BASE_PPM
