package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds what one row of a {@link ListView} shows: a text, an optional detail at the right, an optional icon, the colour of the text, whether
 * the row is dimmed, such as a trigger that is off, an optional tooltip, and whether the row is a heading of the rows under it, which cannot be
 * chosen.
 */
public final class ListEntry {
    /**
     * Creates a {@link ListEntry} instance of a heading of the rows under it, which cannot be chosen.
     *
     * @param text the text
     * @return the created {@link ListEntry} instance
     */
    public static @NotNull ListEntry heading(@NotNull String text) {
        return heading(text, "");
    }

    /**
     * Creates a {@link ListEntry} instance of a heading of the rows under it with a detail at the right, such as their count; it cannot be chosen.
     *
     * @param text   the text
     * @param detail the detail, empty for none
     * @return the created {@link ListEntry} instance
     */
    public static @NotNull ListEntry heading(@NotNull String text, @NotNull String detail) {
        return new ListEntry(text, detail, null, EditorSkin.TEXT_SECONDARY, false, null, true);
    }

    /**
     * Creates a {@link ListEntry} instance of a plain row with a text only.
     *
     * @param text the text
     * @return the created {@link ListEntry} instance
     */
    public static @NotNull ListEntry of(@NotNull String text) {
        return new ListEntry(text, "", null, EditorSkin.TEXT, false);
    }

    /**
     * Creates a {@link ListEntry} instance of a row with a text and a detail at the right.
     *
     * @param text   the text
     * @param detail the detail
     * @return the created {@link ListEntry} instance
     */
    public static @NotNull ListEntry of(@NotNull String text, @NotNull String detail) {
        return new ListEntry(text, detail, null, EditorSkin.TEXT, false);
    }


    private final @NotNull String text;
    private final @NotNull String detail;
    private final @Nullable String icon;
    private final int color;
    private final boolean dimmed;
    private final @Nullable String tooltip;
    private final boolean heading;

    /**
     * Creates a {@link ListEntry} instance.
     *
     * @param text   the text
     * @param detail the detail at the right, empty for none
     * @param icon   the name of the icon, or {@code null} for none
     * @param color  the packed colour of the text
     * @param dimmed {@code true} to show the row dimmed
     */
    public ListEntry(@NotNull String text, @NotNull String detail, @Nullable String icon, int color, boolean dimmed) {
        this(text, detail, icon, color, dimmed, null, false);
    }

    private ListEntry(@NotNull String text, @NotNull String detail, @Nullable String icon, int color, boolean dimmed, @Nullable String tooltip,
                      boolean heading) {
        this.text    = text;
        this.detail  = detail;
        this.icon    = icon;
        this.color   = color;
        this.dimmed  = dimmed;
        this.tooltip = tooltip;
        this.heading = heading;
    }


    /**
     * @return the tooltip, or {@code null} for none
     */
    public @Nullable String getTooltip() {
        return this.tooltip;
    }

    /**
     * @return {@code true} if the row is a heading, which cannot be chosen, {@code false} otherwise
     */
    public boolean isHeading() {
        return this.heading;
    }

    /**
     * @return the text
     */
    public @NotNull String getText() {
        return this.text;
    }

    /**
     * @return the detail at the right, empty for none
     */
    public @NotNull String getDetail() {
        return this.detail;
    }

    /**
     * @return the name of the icon, or {@code null} for none
     */
    public @Nullable String getIcon() {
        return this.icon;
    }

    /**
     * @return the packed colour of the text
     */
    public int getColor() {
        return this.color;
    }

    /**
     * @return {@code true} if the row shows dimmed, {@code false} otherwise
     */
    public boolean isDimmed() {
        return this.dimmed;
    }


    /**
     * Creates a {@link ListEntry} instance equal to this row with a tooltip, such as the whole text of a row whose text is a short title.
     *
     * @param tooltip the tooltip, or {@code null} for none
     * @return the created {@link ListEntry} instance
     */
    public @NotNull ListEntry withTooltip(@Nullable String tooltip) {
        return new ListEntry(this.text, this.detail, this.icon, this.color, this.dimmed, tooltip, this.heading);
    }
}
