package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorView;
import org.fogofwarlabs.sc4j.smogfront.editor.item.DecalItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Places the chosen decal picture at its natural scale, centred at the pointer.
 */
public final class DecalTool extends PlacementTool {
    /**
     * Creates a {@link DecalTool} instance.
     *
     * @param session the session the tool works on
     */
    public DecalTool(@NotNull EditorSession session) {
        super(session);
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.DECALS;
    }


    /**
     * Creates what a click at the pointer places.
     *
     * @param at the pointer
     * @return the item, or {@code null} if nothing is chosen or the pointer lies outside the map
     */
    @Override
    protected @Nullable MapItem createItem(@NotNull MapPointer at) {
        ResourceKey picture = this.getSession().getOptions().getDecal();
        GridTopology grid = this.getSession().getMap().getTileGrid();

        if (picture == null || at.getWorldX() < 0 || at.getWorldY() < 0 || at.getWorldX() >= grid.getWorldWidth() ||
            at.getWorldY() >= grid.getWorldHeight()) {
            return null;
        }

        return new DecalItem(new MapDecal(picture, Math.round(at.getWorldX()), Math.round(at.getWorldY()), MapDecal.NATURAL_SCALE));
    }

    /**
     * Sets the tool's marks of the map view.
     *
     * @param marks the marks, cleared before
     */
    @Override
    public void mark(EditorView.@NotNull Marks marks) {
        for (MapItem ghost : this.createGhosts()) {
            if (ghost instanceof DecalItem decal) {
                marks.setDecal(decal.getDecal());
            }
        }
    }
}
