package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows short facts in a bar at the bottom of a window, in fields split by thin lines. Each field asks for its text when it is drawn; fields of
 * a fixed width stand at the left in their order, and the one stretched field takes the rest of the bar.
 */
public final class StatusBar extends EditorWidget {
    private static final float DIVIDER_INSET = 4;

    private static final class Field {
        private final @NotNull Supplier<@NotNull String> text;
        private final float width;
        private final boolean stretched;

        private Field(@NotNull Supplier<@NotNull String> text, float width, boolean stretched) {
            this.text      = text;
            this.width     = width;
            this.stretched = stretched;
        }
    }


    private final @NotNull List<@NotNull Field> fields;

    /**
     * Creates an empty {@link StatusBar} instance.
     *
     * @param skin the skin
     */
    public StatusBar(@NotNull EditorSkin skin) {
        super(skin);

        this.fields = new ArrayList<>();
    }


    /**
     * Adds a field of a fixed width.
     *
     * @param text  gives the text
     * @param width the width at the interface scale 1
     */
    public void addField(@NotNull Supplier<@NotNull String> text, float width) {
        this.fields.add(new Field(text, width, false));
    }

    /**
     * Adds the field that takes the rest of the bar.
     *
     * @param text gives the text
     */
    public void addStretchedField(@NotNull Supplier<@NotNull String> text) {
        this.fields.add(new Field(text, 0, true));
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
        float height = this.getHeight();
        float padding = skin.getPadding();
        float fixed = 0;

        for (Field field : this.fields) {
            fixed += field.stretched ? 0 : skin.of(field.width);
        }

        float left = x;

        canvas.fillRectangle(x, y, this.getWidth(), height, EditorSkin.BAR);
        skin.drawLineAcross(canvas, x, y, this.getWidth());

        for (Field field : this.fields) {
            float width = field.stretched ? Math.max(0, this.getWidth() - fixed) : skin.of(field.width);
            int color = field.stretched ? EditorSkin.TEXT : EditorSkin.TEXT_SECONDARY;

            skin.drawText(canvas, field.text.get(), left + padding, y, width - 2 * padding, height, color);
            left += width;

            if (!field.stretched) {
                skin.drawLineDown(canvas, left - skin.getLine(), y + skin.of(DIVIDER_INSET), height - skin.of(2 * DIVIDER_INSET));
            }
        }
    }
}
