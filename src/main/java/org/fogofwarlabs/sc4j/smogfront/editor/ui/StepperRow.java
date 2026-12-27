package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.jetbrains.annotations.NotNull;

/**
 * Lays out a number field between a button that steps the number down and one that steps it up, so that a number can change with the mouse
 * alone. The buttons are squares as high as the row.
 */
public final class StepperRow extends Container {
    private static final float GAP_SHARE = 1 / 6f;

    private final @NotNull EditorTextField field;
    private final @NotNull EditorButton less;
    private final @NotNull EditorButton more;

    /**
     * Creates a {@link StepperRow} instance.
     *
     * @param skin  the skin
     * @param field the number field
     * @param down  steps the number down
     * @param up    steps the number up
     */
    public StepperRow(@NotNull EditorSkin skin, @NotNull EditorTextField field, @NotNull Runnable down, @NotNull Runnable up) {
        this.field = field;
        this.less  = new EditorButton(skin, "-", down);
        this.more  = new EditorButton(skin, "+", up);

        this.add(this.less);
        this.add(field);
        this.add(this.more);
    }


    /**
     * Called after the bounds changed: lays out the field between its buttons.
     */
    @Override
    protected void onBoundsChanged() {
        float size = Math.round(this.getHeight());
        float gap = Math.round(size * GAP_SHARE);

        this.less.setBounds(0, 0, size, size);
        this.field.setBounds(size + gap, 0, Math.round(this.getWidth()) - 2 * (size + gap), size);
        this.more.setBounds(Math.round(this.getWidth()) - size, 0, size, size);
    }
}
