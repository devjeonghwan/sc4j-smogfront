package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Shows named values in two columns, the names at the left and the fields that edit them in place at the right: text and number fields that
 * commit on Enter or when left, choices, check boxes, colour swatches and values that only show. Headings split the rows into groups. Rows
 * higher than the list scroll with the wheel; a row shows only while it is whole in view.
 */
public final class PropertyList extends Container {
    private static final int TEXT_LENGTH = 60;
    private static final int NUMBER_LENGTH = 9;
    private static final float LABEL_SHARE = 0.4f;
    private static final float MAXIMUM_LABEL_WIDTH = 130;
    private static final int WHEEL_ROWS = 3;

    private static final class Row {
        private final @NotNull String label;
        private final @Nullable Widget field;
        private final @NotNull String value;
        private final boolean heading;
        private final float height;

        private float top;

        private Row(@NotNull String label, @Nullable Widget field, @NotNull String value, boolean heading, float height) {
            this.label   = label;
            this.field   = field;
            this.value   = value;
            this.heading = heading;
            this.height  = height;

            this.top = 0;
        }
    }


    private final @NotNull EditorSkin skin;
    private final @NotNull List<@NotNull Row> rows;
    private final @NotNull VerticalScroll scroll;

    /**
     * Creates an empty {@link PropertyList} instance.
     *
     * @param skin the skin
     */
    public PropertyList(@NotNull EditorSkin skin) {
        this.skin   = skin;
        this.rows   = new ArrayList<>();
        this.scroll = new VerticalScroll();
    }


    /**
     * @return the height the rows need
     */
    public float getPreferredHeight() {
        float height = 0;

        for (Row row : this.rows) {
            height += row.height + this.skin.getGap();
        }

        return height;
    }


    /**
     * Removes every row.
     */
    public void clear() {
        this.rows.clear();
        this.removeAll();
    }

    /**
     * Adds a heading of a group of rows.
     *
     * @param text the heading
     */
    public void addHeading(@NotNull String text) {
        this.addRow(new Row(text, null, "", true, this.skin.getRowHeight() + this.skin.getGap()));
    }

    /**
     * Adds a value that only shows.
     *
     * @param label the name
     * @param value the value
     */
    public void addValue(@NotNull String label, @NotNull String value) {
        this.addRow(new Row(label, null, value, false, this.skin.getRowHeight()));
    }

    /**
     * Adds a text field.
     *
     * @param label     the name
     * @param value     the text
     * @param committed takes the text when it is committed
     * @return the field
     */
    public @NotNull EditorTextField addText(@NotNull String label, @NotNull String value, @NotNull Consumer<@NotNull String> committed) {
        EditorTextField field = new EditorTextField(this.skin, TEXT_LENGTH);

        field.setText(value);
        field.setOnCommitted(committed);
        this.addRow(new Row(label, field, "", false, this.skin.getRowHeight()));

        return field;
    }

    /**
     * Adds a field of a whole number. A committed text that is no number is put back, and a number outside the limits is held to them.
     *
     * @param label     the name
     * @param value     the number
     * @param minimum   the smallest number
     * @param maximum   the largest number
     * @param committed takes the committed number
     * @return the field
     */
    public @NotNull EditorTextField addNumber(@NotNull String label, int value, int minimum, int maximum, @NotNull IntConsumer committed) {
        EditorTextField field = new EditorTextField(this.skin, NUMBER_LENGTH);

        field.setText(Integer.toString(value));
        field.setOnCommitted(text -> {
            int number;

            try {
                number = Integer.parseInt(text.strip());
            } catch (NumberFormatException exception) {
                field.setText(Integer.toString(value));

                return;
            }

            if (number < minimum || number > maximum) {
                field.setText(Integer.toString(Math.clamp(number, minimum, maximum)));
                number = Math.clamp(number, minimum, maximum);
            }

            committed.accept(number);
        });
        this.addRow(new Row(label, field, "", false, this.skin.getRowHeight()));

        return field;
    }

    /**
     * Adds a field of a whole number that may stand for several values: without a value the field is empty and shows a placeholder, such as
     * for the values of several items that differ. A committed empty text changes nothing; a text that is no number is put back, and a number
     * outside the limits is held to them.
     *
     * @param label       the name
     * @param value       the number, or {@code null} for differing values
     * @param minimum     the smallest number
     * @param maximum     the largest number
     * @param placeholder the text shown while the field holds no number
     * @param committed   takes the committed number
     * @return the field
     */
    public @NotNull EditorTextField addNumber(@NotNull String label, @Nullable Integer value, int minimum, int maximum, @NotNull String placeholder,
                                              @NotNull IntConsumer committed) {
        EditorTextField field = new EditorTextField(this.skin, NUMBER_LENGTH);
        String shown = value != null ? Integer.toString(value) : "";

        field.setText(shown);
        field.setHint(placeholder);
        field.setOnCommitted(text -> {
            if (text.isBlank()) {
                field.setText(shown);

                return;
            }

            try {
                int number = Math.clamp(Integer.parseInt(text.strip()), minimum, maximum);

                field.setText(Integer.toString(number));
                committed.accept(number);
            } catch (NumberFormatException exception) {
                field.setText(shown);
            }
        });
        this.addRow(new Row(label, field, "", false, this.skin.getRowHeight()));

        return field;
    }

    /**
     * Adds a choice of options.
     *
     * @param label     the name
     * @param options   the texts of the options
     * @param selection the index of the chosen option, or {@code -1} for none
     * @param chosen    takes the index the person chooses
     * @return the field
     */
    public @NotNull ChoiceField addChoice(@NotNull String label, @NotNull List<@NotNull String> options, int selection, @NotNull IntConsumer chosen) {
        ChoiceField field = new ChoiceField(this.skin, options, selection, chosen);

        this.addRow(new Row(label, field, "", false, this.skin.getRowHeight()));

        return field;
    }

    /**
     * Adds a check box.
     *
     * @param label   the name
     * @param text    the text beside the box, empty for none
     * @param checked whether the box is checked
     * @param changed takes the new state
     * @return the field
     */
    public @NotNull CheckField addCheck(@NotNull String label, @NotNull String text, boolean checked, @NotNull Consumer<@NotNull Boolean> changed) {
        CheckField field = new CheckField(this.skin, text, checked, changed);

        this.addRow(new Row(label, field, "", false, this.skin.getRowHeight()));

        return field;
    }

    /**
     * Adds a widget of its own as the field of a row, such as a {@link SwatchRow} or a {@link SliderField}.
     *
     * @param <T>    the type of the widget
     * @param label  the name, empty for a field across the whole row
     * @param field  the widget
     * @param height the height of the row
     * @return the widget
     */
    public <T extends Widget> @NotNull T addField(@NotNull String label, @NotNull T field, float height) {
        this.addRow(new Row(label, field, "", false, height));

        return field;
    }

    private void addRow(@NotNull Row row) {
        this.rows.add(row);

        if (row.field != null) {
            this.add(row.field);
        }

        this.placeRows();
    }

    private float getLabelWidth() {
        return Math.min(this.skin.of(MAXIMUM_LABEL_WIDTH), Math.round(this.getWidth() * LABEL_SHARE));
    }

    /**
     * Called after the bounds changed: lays out the rows.
     */
    @Override
    protected void onBoundsChanged() {
        this.placeRows();
    }

    private void placeRows() {
        this.scroll.setSizes(this.getPreferredHeight() - this.skin.getGap(), this.getHeight());

        float labelWidth = this.getLabelWidth();
        float width = this.getContentWidth();
        float top = -this.scroll.getOffset();

        for (Row row : this.rows) {
            Widget field = row.field;

            row.top = top;

            if (field != null) {
                float left = row.label.isEmpty() ? 0 : labelWidth;

                field.setBounds(left, top, width - left, row.height);
                field.setVisible(this.isInView(row));
            }

            top += row.height + this.skin.getGap();
        }
    }

    private float getContentWidth() {
        return this.getWidth() - (this.scroll.isNeeded() ? this.skin.getScrollBar() : 0);
    }

    private boolean isInView(@NotNull Row row) {
        return row.top >= -1 && row.top + row.height <= this.getHeight() + 1;
    }

    /**
     * Takes wheel steps while the widget is hovered or focused.
     *
     * @param steps the steps, positive toward the end
     * @return {@code true} if the widget used the steps, {@code false} otherwise
     */
    @Override
    public boolean handleWheel(int steps) {
        if (!this.scroll.isNeeded()) {
            return false;
        }

        this.scroll.scrollBy(steps * WHEEL_ROWS * this.skin.getRowHeight());
        this.placeRows();

        return true;
    }

    /**
     * Draws the widget itself, without its children: the headings, names and values of the rows in view and the scroll bar.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin current = this.skin;
        float labelWidth = this.getLabelWidth();
        float rowHeight = current.getRowHeight();
        float width = this.getContentWidth();

        for (Row row : this.rows) {
            float top = y + row.top;

            if (!this.isInView(row)) {
                continue;
            }

            if (row.heading) {
                current.drawText(canvas, row.label, x, top, width, rowHeight, EditorSkin.TEXT);
                current.drawLineAcross(canvas, x, top + rowHeight, width);

                continue;
            }

            if (!row.label.isEmpty()) {
                current.drawText(canvas, row.label, x, top, labelWidth - current.getGap(), rowHeight, EditorSkin.TEXT_SECONDARY);
            }

            if (row.field == null) {
                current.drawText(canvas, row.value, x + labelWidth + current.getPadding(), top, width - labelWidth - current.getPadding(),
                                 rowHeight, EditorSkin.TEXT);
            }
        }

        this.scroll.draw(canvas, current, x + this.getWidth(), y);
    }
}
