package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * Holds the choices of the person in the map editor that outlast a map: the tool and what it paints or places, the brush, the symmetry, the
 * player, the parts the view shows and the docks of the workspace. Each change but that of the width of a dock is reported to the session.
 */
public final class EditorOptions {
    /**
     * The smallest brush, in cells along each side.
     */
    public static final int MINIMUM_BRUSH = 1;
    /**
     * The largest brush, in cells along each side.
     */
    public static final int MAXIMUM_BRUSH = 16;

    /**
     * The default width of a dock at the interface scale 1.
     */
    public static final float DOCK_WIDTH = 250;
    /**
     * The smallest width of a dock at the interface scale 1.
     */
    public static final float MINIMUM_DOCK_WIDTH = 190;
    /**
     * The largest width of a dock at the interface scale 1.
     */
    public static final float MAXIMUM_DOCK_WIDTH = 460;

    private static final int DEFAULT_BRUSH = 2;

    private final @NotNull Runnable changed;

    private @NotNull EditorTool tool;

    private char ground;
    private int smogLevel;
    private int brushSize;
    private @NotNull BrushShape brushShape;
    private @NotNull PaintMode paintMode;
    private @NotNull Symmetry symmetry;

    private @Nullable UnitType unitType;
    private @Nullable UnitType objectType;
    private @Nullable ResourceKey decal;
    private int player;

    private final @NotNull Set<@NotNull ViewLayer> shownLayers;

    private boolean leftDockShown;
    private boolean rightDockShown;
    private boolean minimapShown;
    private float leftDockWidth;
    private float rightDockWidth;

    /**
     * Creates an {@link EditorOptions} instance with the default choices.
     *
     * @param changed called after each change
     */
    public EditorOptions(@NotNull Runnable changed) {
        this.changed = changed;

        this.tool = EditorTool.SELECT;

        this.ground     = EditorTexts.GROUND_ORDER.charAt(1);
        this.smogLevel  = EditorMapCodec.SMOG_LEVELS;
        this.brushSize  = DEFAULT_BRUSH;
        this.brushShape = BrushShape.SQUARE;
        this.paintMode  = PaintMode.BRUSH;
        this.symmetry   = Symmetry.OFF;

        this.unitType   = null;
        this.objectType = null;
        this.decal      = null;
        this.player     = 0;

        this.shownLayers = EnumSet.complementOf(EnumSet.of(ViewLayer.WALKABLE));

        this.leftDockShown  = true;
        this.rightDockShown = true;
        this.minimapShown   = true;
        this.leftDockWidth  = DOCK_WIDTH;
        this.rightDockWidth = DOCK_WIDTH;
    }


    /**
     * @return the chosen tool
     */
    public @NotNull EditorTool getTool() {
        return this.tool;
    }

    /**
     * Sets the chosen tool.
     *
     * @param tool the tool
     */
    public void setTool(@NotNull EditorTool tool) {
        this.tool = tool;

        this.changed.run();
    }

    /**
     * @return the code of the ground the ground tool paints
     */
    public char getGround() {
        return this.ground;
    }

    /**
     * Sets the ground the ground tool paints.
     *
     * @param ground the code of the ground
     */
    public void setGround(char ground) {
        this.ground = ground;

        this.changed.run();
    }

    /**
     * @return the cells along each side of the brush
     */
    public int getBrushSize() {
        return this.brushSize;
    }

    /**
     * Sets the size of the brush, kept between {@value #MINIMUM_BRUSH} and {@value #MAXIMUM_BRUSH}.
     *
     * @param brushSize the cells along each side
     */
    public void setBrushSize(int brushSize) {
        this.brushSize = Math.clamp(brushSize, MINIMUM_BRUSH, MAXIMUM_BRUSH);

        this.changed.run();
    }

    /**
     * @return the level of smog the smog tool paints
     */
    public int getSmogLevel() {
        return this.smogLevel;
    }

    /**
     * Sets the level of smog the smog tool paints.
     *
     * @param smogLevel the level, {@code 0} for none
     */
    public void setSmogLevel(int smogLevel) {
        this.smogLevel = Math.clamp(smogLevel, 0, EditorMapCodec.SMOG_LEVELS);

        this.changed.run();
    }

    /**
     * @return the type the units tool places, or {@code null} before one is chosen
     */
    public @Nullable UnitType getUnitType() {
        return this.unitType;
    }

    /**
     * Sets the type the units tool places.
     *
     * @param unitType the type
     */
    public void setUnitType(@Nullable UnitType unitType) {
        this.unitType = unitType;

        this.changed.run();
    }

    /**
     * @return the type the objects tool places, or {@code null} before one is chosen
     */
    public @Nullable UnitType getObjectType() {
        return this.objectType;
    }

    /**
     * Sets the type the objects tool places.
     *
     * @param objectType the type
     */
    public void setObjectType(@Nullable UnitType objectType) {
        this.objectType = objectType;

        this.changed.run();
    }

    /**
     * @return the picture the decals tool places, or {@code null} before one is chosen
     */
    public @Nullable ResourceKey getDecal() {
        return this.decal;
    }

    /**
     * Sets the picture the decals tool places.
     *
     * @param decal the key of the picture
     */
    public void setDecal(@Nullable ResourceKey decal) {
        this.decal = decal;

        this.changed.run();
    }

    /**
     * @return the slot of the player the units and starts tools place for
     */
    public int getPlayer() {
        return this.player;
    }

    /**
     * Sets the player the units and starts tools place for.
     *
     * @param player the slot of the player
     */
    public void setPlayer(int player) {
        this.player = Math.max(0, player);

        this.changed.run();
    }

    /**
     * @return {@code true} if the map shows the lines between its cells, {@code false} otherwise
     */
    public boolean isGrid() {
        return this.isShown(ViewLayer.GRID);
    }

    /**
     * Sets whether the map shows the lines between its cells.
     *
     * @param grid {@code true} to show them
     */
    public void setGrid(boolean grid) {
        this.setShown(ViewLayer.GRID, grid);
    }

    /**
     * @param layer the part of the map
     * @return {@code true} if the view shows the part, {@code false} otherwise
     */
    public boolean isShown(@NotNull ViewLayer layer) {
        return this.shownLayers.contains(layer);
    }

    /**
     * Sets whether the view shows a part of the map.
     *
     * @param layer the part
     * @param shown {@code true} to show it
     */
    public void setShown(@NotNull ViewLayer layer, boolean shown) {
        if (shown) {
            this.shownLayers.add(layer);
        } else {
            this.shownLayers.remove(layer);
        }

        this.changed.run();
    }

    /**
     * @return the shape of the brush
     */
    public @NotNull BrushShape getBrushShape() {
        return this.brushShape;
    }

    /**
     * Sets the shape of the brush.
     *
     * @param brushShape the shape
     */
    public void setBrushShape(@NotNull BrushShape brushShape) {
        this.brushShape = brushShape;

        this.changed.run();
    }

    /**
     * @return how the ground and smog tools paint
     */
    public @NotNull PaintMode getPaintMode() {
        return this.paintMode;
    }

    /**
     * Sets how the ground and smog tools paint.
     *
     * @param paintMode the way
     */
    public void setPaintMode(@NotNull PaintMode paintMode) {
        this.paintMode = paintMode;

        this.changed.run();
    }

    /**
     * @return how changes repeat on the other parts of the map
     */
    public @NotNull Symmetry getSymmetry() {
        return this.symmetry;
    }

    /**
     * Sets how changes repeat on the other parts of the map.
     *
     * @param symmetry the symmetry
     */
    public void setSymmetry(@NotNull Symmetry symmetry) {
        this.symmetry = symmetry;

        this.changed.run();
    }

    /**
     * @return {@code true} if the left dock shows, {@code false} otherwise
     */
    public boolean isLeftDockShown() {
        return this.leftDockShown;
    }

    /**
     * Sets whether the left dock shows.
     *
     * @param leftDockShown {@code true} to show it
     */
    public void setLeftDockShown(boolean leftDockShown) {
        this.leftDockShown = leftDockShown;

        this.changed.run();
    }

    /**
     * @return {@code true} if the dock of the properties shows, {@code false} otherwise
     */
    public boolean isRightDockShown() {
        return this.rightDockShown;
    }

    /**
     * Sets whether the dock of the properties shows.
     *
     * @param rightDockShown {@code true} to show it
     */
    public void setRightDockShown(boolean rightDockShown) {
        this.rightDockShown = rightDockShown;

        this.changed.run();
    }

    /**
     * @return {@code true} if the minimap shows above the properties, {@code false} otherwise
     */
    public boolean isMinimapShown() {
        return this.minimapShown;
    }

    /**
     * Sets whether the minimap shows above the properties.
     *
     * @param minimapShown {@code true} to show it
     */
    public void setMinimapShown(boolean minimapShown) {
        this.minimapShown = minimapShown;

        this.changed.run();
    }

    /**
     * @return the width of the left dock at the interface scale 1
     */
    public float getLeftDockWidth() {
        return this.leftDockWidth;
    }

    /**
     * Sets the width of the left dock, kept between the smallest and the largest width.
     *
     * @param leftDockWidth the width at the interface scale 1
     */
    public void setLeftDockWidth(float leftDockWidth) {
        this.leftDockWidth = Math.clamp(leftDockWidth, MINIMUM_DOCK_WIDTH, MAXIMUM_DOCK_WIDTH);
    }

    /**
     * @return the width of the right dock at the interface scale 1
     */
    public float getRightDockWidth() {
        return this.rightDockWidth;
    }

    /**
     * Sets the width of the right dock, kept between the smallest and the largest width.
     *
     * @param rightDockWidth the width at the interface scale 1
     */
    public void setRightDockWidth(float rightDockWidth) {
        this.rightDockWidth = Math.clamp(rightDockWidth, MINIMUM_DOCK_WIDTH, MAXIMUM_DOCK_WIDTH);
    }
}
