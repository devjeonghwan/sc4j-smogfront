package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.client.hud.HudIcons;
import org.fogofwarlabs.sc4j.engine.client.hud.HudStyles;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Icon;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.production.Transformation;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.SetupScene;
import org.fogofwarlabs.sc4j.smogfront.editor.item.ItemSizes;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Lists what the editor places and draws their pictures, for the palettes and the properties: the unit types of the playable factions with the
 * forms they take by a transformation after them, the map objects, and the decal pictures. A unit shows as its HUD icon in a player's colour,
 * else as its sprite; an object as its sprite; a decal as its picture.
 */
public final class ItemCatalog {
    private static final @NotNull List<@NotNull String> OBJECT_NAMES = List.of("husk", "vent", "stack");
    private static final @NotNull String DECAL_FOLDER = "decals/";

    private static final float PICTURE_MARGIN = 1.25f;
    private static final float UNIT_EXTENT = 48;
    private static final int RGB_SHIFT = 8;
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;

    /**
     * Collects the forms of the unit types: the types that a type listed before them in the content turns into by a transformation.
     */
    private static @NotNull Set<@NotNull UnitType> collectForms(@NotNull SmogfrontClient shared) {
        List<UnitType> types = shared.getContent().getUnitTypes();
        Set<UnitType> forms = new HashSet<>();

        for (int index = 0; index < types.size(); index++) {
            List<Transformation> transformations = shared.getContent().findValue(types.get(index), UnitProperties.TRANSFORMATIONS);

            for (Transformation transformation : transformations != null ? transformations : List.<Transformation>of()) {
                if (types.indexOf(transformation.getTarget()) > index) {
                    forms.add(transformation.getTarget());
                }
            }
        }

        return forms;
    }

    private final @NotNull SmogfrontClient shared;
    private final @NotNull EditorSkin skin;
    private final @NotNull EditorSession session;
    private final @NotNull Supplier<@Nullable EditorView> view;

    private final @NotNull Set<@NotNull UnitType> forms;

    /**
     * Creates an {@link ItemCatalog} instance.
     *
     * @param shared  the shared services of the game's scenes
     * @param skin    the skin
     * @param session the session
     * @param view    gives the view of the map, which draws sprites
     */
    public ItemCatalog(@NotNull SmogfrontClient shared, @NotNull EditorSkin skin, @NotNull EditorSession session,
                       @NotNull Supplier<@Nullable EditorView> view) {
        this.shared  = shared;
        this.skin    = skin;
        this.session = session;
        this.view    = view;

        this.forms = collectForms(shared);
    }


    /**
     * Lists the unit types of the playable factions, faction by faction: first the types a unit is made as, then its forms.
     *
     * @return the unit types
     */
    public @NotNull List<@NotNull UnitType> listUnitTypes() {
        List<UnitType> types = new ArrayList<>();

        for (Faction faction : this.shared.getGames().getPlayableFactions()) {
            for (boolean form : new boolean[]{false, true}) {
                for (UnitType type : this.shared.getContent().getUnitTypes()) {
                    if (this.shared.getContent().findValue(type, UnitProperties.FACTION) == faction && this.forms.contains(type) == form) {
                        types.add(type);
                    }
                }
            }
        }

        return types;
    }

    /**
     * @return the unit types of the map objects
     */
    public @NotNull List<@NotNull UnitType> listObjectTypes() {
        List<UnitType> types = new ArrayList<>();

        for (String name : OBJECT_NAMES) {
            for (UnitType type : this.shared.getContent().getUnitTypes()) {
                if (type.getId().getName().equals(name)) {
                    types.add(type);
                }
            }
        }

        return types;
    }

    /**
     * @return the keys of the decal pictures
     */
    public @NotNull List<@NotNull ResourceKey> listDecals() {
        List<ResourceKey> keys = new ArrayList<>();

        for (ResourceKey key : this.shared.getContent().getPack().getKeys(ResourceTypes.PICTURE)) {
            if (key.getName().startsWith(DECAL_FOLDER)) {
                keys.add(key);
            }
        }

        return keys;
    }

    /**
     * Finds a unit type by its id as text.
     *
     * @param id the id
     * @return the unit type, or {@code null} if none has the id
     */
    public @Nullable UnitType findType(@NotNull String id) {
        for (UnitType type : this.shared.getContent().getUnitTypes()) {
            if (type.getId().toString().equals(id)) {
                return type;
            }
        }

        return null;
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type is a form another type takes by a transformation, {@code false} otherwise
     */
    public boolean isForm(@NotNull UnitType type) {
        return this.forms.contains(type);
    }

    /**
     * @param type the unit type
     * @return the name of the unit type in the player's language
     */
    public @NotNull String getName(@NotNull UnitType type) {
        return this.shared.getTexts().getName(type);
    }

    /**
     * @param type the unit type
     * @return the name of the type's faction, or an empty text for a type of no faction
     */
    public @NotNull String getFactionName(@NotNull UnitType type) {
        Faction faction = this.shared.getContent().findValue(type, UnitProperties.FACTION);

        return faction != null ? this.shared.getTexts().getName(faction) : "";
    }


    /**
     * Draws a unit's picture in a square: its HUD icon in a player's colour, else its sprite.
     *
     * @param canvas the canvas
     * @param type   the unit type
     * @param slot   the slot whose colour the picture takes
     * @param x      the left edge
     * @param y      the top edge
     * @param size   the side of the square
     */
    public void drawUnit(@NotNull Canvas canvas, @NotNull UnitType type, int slot, float x, float y, float size) {
        Faction faction = this.shared.getContent().findValue(type, UnitProperties.FACTION);
        Icon icon = faction != null
                    ? this.shared.getSkin().getHudThemes(this.skin.getScale()).findTheme(faction).get(HudStyles.ICONS).find(HudIcons.UNIT, type)
                    : null;

        if (icon != null) {
            icon.draw(canvas, x, y, size, size, SetupScene.getColor(slot) >>> RGB_SHIFT, PictureRenderer.OPAQUE_WHITE);
        } else {
            this.drawSprite(canvas, type, slot, x, y, size);
        }
    }

    /**
     * Draws a unit's sprite in a square, scaled so that the unit fills it.
     *
     * @param canvas the canvas
     * @param type   the unit type
     * @param slot   the slot whose colour the sprite takes
     * @param x      the left edge
     * @param y      the top edge
     * @param size   the side of the square
     */
    public void drawSprite(@NotNull Canvas canvas, @NotNull UnitType type, int slot, float x, float y, float size) {
        EditorView shown = this.view.get();
        ItemSizes sizes = this.session.getSizes();
        int cell = this.session.getMap().getTileGrid().getCellWidth();
        float extent = sizes.findFootprint(type) != null ? sizes.getHalfWidth(type, cell) * 2 * PICTURE_MARGIN : UNIT_EXTENT;

        if (shown == null || !shown.drawUnitPicture(canvas, type, extent, SetupScene.getColor(slot), x, y, size)) {
            this.skin.drawCenteredText(canvas, this.getName(type).substring(0, 1), x, y, size, size, EditorSkin.TEXT_MUTED);
        }
    }

    /**
     * Draws a decal's picture fitted into a square.
     *
     * @param canvas the canvas
     * @param key    the key of the picture
     * @param x      the left edge
     * @param y      the top edge
     * @param size   the side of the square
     */
    public void drawDecal(@NotNull Canvas canvas, @NotNull ResourceKey key, float x, float y, float size) {
        this.skin.drawPicture(canvas, key, x, y, size, size, OPAQUE_WHITE);
    }
}
