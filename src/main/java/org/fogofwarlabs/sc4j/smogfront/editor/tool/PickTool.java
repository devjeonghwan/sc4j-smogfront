package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.MenuItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Picks a named thing on the map for a moment, such as a location for a trigger: the things that can be picked show framed, the one under the
 * pointer lighter, and a click on one hands its name on. Escape or a right click ends the pick without a name. The tool stands in for the
 * chosen tool until the pick ends.
 */
public final class PickTool extends MapTool {
    private static final int CHOICE_FILL = 0xE8A04040;
    private static final int FAINT_FILL = 0xE8A04018;
    private static final int CHOICE_FRAME = 0xE8A040A0;

    private final @NotNull Map<@NotNull String, @NotNull WorldArea> choices;
    private final @NotNull Consumer<@Nullable String> done;

    private @Nullable MapPointer pointer;
    private boolean ended;

    /**
     * Creates a {@link PickTool} instance.
     *
     * @param session the session the tool works on
     * @param choices the names that can be picked, each with its area on the map
     * @param done    takes the picked name, or {@code null} if the pick was cancelled; called once
     */
    public PickTool(@NotNull EditorSession session, @NotNull Map<@NotNull String, @NotNull WorldArea> choices,
                    @NotNull Consumer<@Nullable String> done) {
        super(session);

        this.choices = Map.copyOf(choices);
        this.done    = done;

        this.pointer = null;
        this.ended   = false;
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return this.getSession().getOptions().getTool();
    }

    /**
     * @return {@code true} until the pick ended, {@code false} otherwise
     */
    @Override
    public boolean isBusy() {
        return !this.ended;
    }


    private @Nullable String findChoice(@NotNull MapPointer at) {
        String found = null;
        float smallest = Float.MAX_VALUE;
        float reach = at.toWorld(PICK_REACH);

        for (Map.Entry<String, WorldArea> choice : this.choices.entrySet()) {
            WorldArea area = choice.getValue();
            float size = area.getWidth() * area.getHeight();
            boolean inside = at.getWorldX() >= area.getLeft() - reach && at.getWorldX() <= area.getRight() + reach &&
                             at.getWorldY() >= area.getTop() - reach && at.getWorldY() <= area.getBottom() + reach;

            if (inside && size < smallest) {
                found    = choice.getKey();
                smallest = size;
            }
        }

        return found;
    }

    /**
     * Takes a left press on the map: a press on a choice ends the pick with its name.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        String name = this.findChoice(pointer);

        if (name != null) {
            this.end(name);
        }
    }

    /**
     * Takes a move of the pointer over the map while no button is held, or its leaving of the map.
     *
     * @param pointer the pointer, or {@code null} once it left the map
     */
    @Override
    public void hover(@Nullable MapPointer pointer) {
        this.pointer = pointer;
    }

    /**
     * Stops the tool, such as when the tool changes or Escape is pressed: ends the pick without a name.
     */
    @Override
    public void cancel() {
        this.end(null);
    }

    /**
     * Gives the context menu of a right click on the map: none, and the pick ends without a name.
     *
     * @param pointer the pointer
     * @return an empty list
     */
    @Override
    public @NotNull List<@NotNull MenuItem> findContextMenu(@NotNull MapPointer pointer) {
        this.end(null);

        return List.of();
    }

    private void end(@Nullable String name) {
        if (!this.ended) {
            this.ended = true;
            this.done.accept(name);
        }
    }

    /**
     * Draws the tool's marks over the map that the view does not draw.
     *
     * @param overlay draws in world units
     */
    @Override
    public void draw(@NotNull MapOverlay overlay) {
        MapPointer current = this.pointer;
        String hovered = current != null ? this.findChoice(current) : null;

        for (Map.Entry<String, WorldArea> choice : this.choices.entrySet()) {
            boolean lit = choice.getKey().equals(hovered);

            overlay.fill(choice.getValue(), lit ? CHOICE_FILL : FAINT_FILL);
            overlay.drawFrame(choice.getValue(), lit ? EditorSkin.ACCENT : CHOICE_FRAME);
        }
    }
}
