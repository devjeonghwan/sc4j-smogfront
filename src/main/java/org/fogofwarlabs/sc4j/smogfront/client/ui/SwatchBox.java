package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.ui.ComboBox;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Chooses one of a list of colours: a drop-down box whose entries show as patches of their colours in the menus' look ({@link ComboBoxSkin}).
 */
public final class SwatchBox extends ComboBox {
    private static final int NO_COLOR = 0;

    private @NotNull List<@NotNull Integer> colors;

    /**
     * Creates a {@link SwatchBox} instance without colours.
     */
    public SwatchBox() {
        this.colors = List.of();
    }

    /**
     * Returns the colour of an entry.
     *
     * @param index the index of the entry
     * @return the packed colour, or {@code 0} without the entry
     */
    public int getColor(int index) {
        return index >= 0 && index < this.colors.size() ? this.colors.get(index) : NO_COLOR;
    }

    /**
     * Sets the colours of the entries.
     *
     * @param names  the name of each entry
     * @param colors the packed colour of each entry
     */
    public void setColors(@NotNull List<@NotNull String> names, @NotNull List<@NotNull Integer> colors) {
        this.colors = List.copyOf(colors);

        this.setEntries(names);
    }
}
