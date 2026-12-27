# The assets that are a part of a model: a hull without its turret, and the turret alone, which the game draws over the hull in a heading of
# its own. Read by bake.py (the model a part comes from), render_sprites.py (what a part shows) and assemble.py (anchor and shadow of a part).
#
# Each entry: 'model' the model the part comes from; 'roots' the objects whose subtrees the part shows, or 'hide' the objects whose subtrees it
# hides; 'holdout' objects that hide what lies behind them without showing or casting a shadow; 'facings' the facing count; 'clips' the clips it
# renders; 'poses' clips of one frame, each a pose of another clip at a point of its time (0 its start, 1 its end); 'pivot' the object whose place
# on the ground is the middle of a turret, which the turret turns about and which is the origin of its pictures.
# A part is rendered at the pixel density of its whole model, and anchored at the same height above its ground point as the whole model's sheets,
# so a hull matches the sheets of the whole model and a turret drawn at its pivot matches the hull.
# A turret's clip sheets have no shadow; its shadow is a sheet of its own (<asset>-shadow, one frame per facing from its first clip), which the
# game draws under the hull.

PARTS = {
    'seren-zenith-hull': {'model': 'seren-zenith', 'hide': ['Elevation Cradle'], 'facings': 16, 'poses': {'Idle': ('DeployIn', 1.0)}},
    'seren-zenith-turret': {'model': 'seren-zenith', 'roots': ['Elevation Cradle'], 'holdout': ['Intact Turret Ring'], 'facings': 16,
                            'clips': ['Fire'], 'pivot': 'Turret Ring'},
    'seren-redoubt-hull': {'model': 'seren-redoubt', 'hide': ['Turret Ring', 'Air intake 0'], 'facings': 1, 'clips': ['Idle']},
    'seren-redoubt-turret': {'model': 'seren-redoubt', 'roots': ['Turret Ring', 'Air intake 0'], 'facings': 16, 'clips': ['Fire'],
                             'pivot': 'Turret Ring'},
    'faber-picket-deployed-hull': {'model': 'faber-picket-deployed', 'hide': ['Turret'], 'facings': 1, 'clips': ['Idle']},
    'faber-picket-deployed-turret': {'model': 'faber-picket-deployed', 'roots': ['Turret'], 'holdout': ['Turret Lift'], 'facings': 16,
                                     'clips': ['Fire'], 'pivot': 'Turret'},
}


def is_turret(name):
    return 'pivot' in PARTS.get(name, {})
