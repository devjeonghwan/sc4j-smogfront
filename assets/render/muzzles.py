# The muzzles of the assets that shoot: the parts of a model a shot leaves from. Read by render_sprites.py, which follows them through every frame
# of the asset, and by assemble.py, which writes their place and direction in every frame to the JSON of the sheets.
#
# Each entry: 'aim' the clip and the frame of it the ends of the barrels are found in, one in which every barrel points ahead; 'barrels' one entry
# per muzzle, in the order they fire, the first one with the shot:
#   'part' the object of the model, or a list of objects that count as one; 'fires' the frame of the attack clip the muzzle fires in;
#   the frames before the first one that fires raise the weapon; 'returns' True for an asset that plays them after the shot to be ready again;
#   'middle' True for a part that is thrown or strikes: the middle of the part instead of its front end.
# A part of a model (parts.py) has an entry of its own under its name.

MUZZLES = {
    'seren-warden': {'aim': ('Attack', 7), 'barrels': [{'part': 'Heavy Rifle', 'fires': 3}]},
    'seren-bulwark': {'aim': ('Attack', 7), 'barrels': [{'part': 'Barrel Recoil', 'fires': 0}]},
    'seren-zenith-turret': {'aim': ('Fire', 7), 'barrels': [{'part': 'Intact Muzzle Assembly', 'fires': 0}]},
    'seren-redoubt-turret': {'aim': ('Fire', 0), 'barrels': [{'part': 'Barrel Right', 'fires': 0}, {'part': 'Barrel Left', 'fires': 3}]},
    'seren-swift': {'aim': ('Attack', 0), 'barrels': [{'part': 'Intact Nose Barrel -1', 'fires': 0}, {'part': 'Intact Nose Barrel 1', 'fires': 4}]},
    'seren-aerostat': {'aim': ('Attack', 0), 'barrels': [{'part': 'Intact Ventral Cannon -1', 'fires': 0}, {'part': 'Intact Ventral Cannon 1', 'fires': 4}]},
    'faber-runt': {'aim': ('Attack', 0), 'barrels': [{'part': 'Intact Machine Gun', 'fires': 0}]},
    'faber-jack-autocannon': {'aim': ('Fire', 0), 'barrels': [{'part': 'Twin Barrel -1', 'fires': 0}, {'part': 'Twin Barrel 1', 'fires': 3}]},
    'faber-hauler-rockets': {'aim': ('Fire', 0), 'barrels': [{'part': 'Tilting Launcher', 'fires': 0}]},
    'faber-hauler-flak': {'aim': ('Fire', 0), 'barrels': [{'part': 'Flak Barrel 1', 'fires': 0}, {'part': 'Flak Barrel 2', 'fires': 1},
                                                          {'part': 'Flak Barrel 3', 'fires': 3}, {'part': 'Flak Barrel 4', 'fires': 4}]},
    'faber-picket-deployed-turret': {'aim': ('Fire', 0), 'barrels': [{'part': 'Cannon Barrel', 'fires': 0}]},
    'faber-gyro': {'aim': ('Attack', 0), 'barrels': [{'part': 'Intact Machine Gun', 'fires': 0}]},
    'caligo-prowler': {'aim': ('Attack', 7), 'barrels': [{'part': 'Hand Cannon', 'fires': 3}]},
    'caligo-harpooner': {'aim': ('Attack', 4), 'returns': True, 'barrels': [{'part': 'Harpoon', 'fires': 4, 'middle': True}]},
    'caligo-pallbearer': {'aim': ('Cast', 4), 'returns': True, 'barrels': [{'part': 'Jar 1', 'fires': 4, 'middle': True}]},
    'caligo-vesper': {'aim': ('Cast', 4), 'returns': True, 'barrels': [{'part': 'Censer', 'fires': 4, 'middle': True}]},
    'caligo-moth': {'aim': ('Attack', 0), 'barrels': [{'part': ['Talon.L Surface', 'Talon.R Surface'], 'fires': 0, 'middle': True}]},
    'caligo-nightjar': {'aim': ('Attack', 0), 'barrels': [{'part': ['Talon.L Surface', 'Talon.R Surface'], 'fires': 0, 'middle': True}]},
}
