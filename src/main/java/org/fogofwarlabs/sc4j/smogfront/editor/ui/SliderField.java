package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Shows a whole number between two limits as a track with a knob and the value's text. A press or a drag on the track sets the value, the
 * wheel steps it, and each change is reported.
 */
public final class SliderField extends EditorWidget {
    private static final float KNOB_WIDTH = 8;
    private static final float TRACK_HEIGHT = 4;
    private static final float KNOB_INSET = 3;
    private static final float VALUE_WIDTH = 44;
    private static final float HALF = 0.5f;

    private final int minimum;
    private final int maximum;
    private final @NotNull IntFunction<@NotNull String> format;
    private final @NotNull IntConsumer changed;

    private int value;

    /**
     * Creates a {@link SliderField} instance.
     *
     * @param skin    the skin
     * @param minimum the smallest value
     * @param maximum the largest value
     * @param value   the starting value
     * @param format  gives the text of a value
     * @param changed takes each new value
     */
    public SliderField(@NotNull EditorSkin skin, int minimum, int maximum, int value, @NotNull IntFunction<@NotNull String> format,
                       @NotNull IntConsumer changed) {
        super(skin);

        this.minimum = minimum;
        this.maximum = maximum;
        this.format  = format;
        this.changed = changed;

        this.value = Math.clamp(value, minimum, maximum);
    }


    /**
     * @return the value
     */
    public int getValue() {
        return this.value;
    }

    /**
     * Sets the value without reporting it.
     *
     * @param value the value, limited to the range
     */
    public void setValue(int value) {
        this.value = Math.clamp(value, this.minimum, this.maximum);
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    private float getTrackWidth() {
        return this.getWidth() - this.getSkin().of(VALUE_WIDTH);
    }

    private void setFromPointer(float x) {
        float knob = this.getSkin().of(KNOB_WIDTH);
        float share = Math.clamp((x - knob * HALF) / Math.max(1, this.getTrackWidth() - knob), 0, 1);

        this.change(this.minimum + Math.round(share * (this.maximum - this.minimum)));
    }

    private void change(int next) {
        int limited = Math.clamp(next, this.minimum, this.maximum);

        if (limited != this.value) {
            this.value = limited;
            this.changed.accept(limited);
        }
    }

    /**
     * Called when a left press goes to the widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        this.setFromPointer(x);

        return false;
    }

    /**
     * Called when the pointer moves while the widget holds the press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onDragged(float x, float y) {
        this.setFromPointer(x);
    }

    /**
     * Called when the press of the widget is released, on the widget or elsewhere. The widget no longer holds the press ({@link #isPressed}).
     *
     * @param x      the x relative to the widget
     * @param y      the y relative to the widget
     * @param inside {@code true} if the release lies on the widget (a press there would go to it), {@code false} if it lies elsewhere
     * @return {@code true} if a release on the widget activates it (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onReleased(float x, float y, boolean inside) {
        return false;
    }

    /**
     * Takes wheel steps while the widget is hovered or focused.
     *
     * @param steps the steps, positive toward the end
     * @return {@code true} if the widget used the steps, {@code false} otherwise
     */
    @Override
    public boolean handleWheel(int steps) {
        this.change(this.value - steps);

        return true;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float track = this.getTrackWidth();
        float knob = skin.of(KNOB_WIDTH);
        float trackHeight = skin.of(TRACK_HEIGHT);
        float middle = Math.round(y + this.getHeight() * HALF);
        float share = this.maximum > this.minimum ? (float) (this.value - this.minimum) / (this.maximum - this.minimum) : 0;
        float knobLeft = Math.round(x + share * (track - knob));

        canvas.fillRectangle(x, middle - trackHeight * HALF, track, trackHeight, EditorSkin.FIELD);
        canvas.fillRectangle(x, middle - trackHeight * HALF, knobLeft - x + knob * HALF, trackHeight, EditorSkin.ACCENT_FILL);
        skin.drawBox(canvas, knobLeft, y + skin.of(KNOB_INSET), knob, this.getHeight() - skin.of(2 * KNOB_INSET),
                     this.isPressed() ? EditorSkin.ACCENT : EditorSkin.PRESSED, EditorSkin.TEXT_SECONDARY);
        skin.drawRightText(canvas, this.format.apply(this.value), x + track, y, skin.of(VALUE_WIDTH), this.getHeight(), EditorSkin.TEXT);
    }
}
