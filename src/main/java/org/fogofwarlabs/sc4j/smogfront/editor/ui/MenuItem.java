package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * Holds one entry of a menu: a command with its text and optional icon, whether it can run and, for a switch, whether it is on; or a
 * separator line between groups of entries.
 */
public final class MenuItem {
    private static final @NotNull BooleanSupplier ALWAYS = () -> true;

    /**
     * Creates a {@link MenuItem} instance of a command that can always run.
     *
     * @param text   the text
     * @param action the command
     * @return the created {@link MenuItem} instance
     */
    public static @NotNull MenuItem of(@NotNull String text, @NotNull Runnable action) {
        return new MenuItem(text, null, action, ALWAYS, null, false);
    }

    /**
     * Creates a {@link MenuItem} instance of a command with an icon that runs when a condition holds.
     *
     * @param text    the text
     * @param icon    the name of the icon, or {@code null} for none
     * @param action  the command
     * @param enabled whether the command can run
     * @return the created {@link MenuItem} instance
     */
    public static @NotNull MenuItem of(@NotNull String text, @Nullable String icon, @NotNull Runnable action, @NotNull BooleanSupplier enabled) {
        return new MenuItem(text, icon, action, enabled, null, false);
    }

    /**
     * Creates a {@link MenuItem} instance of a switch, a command that shows a check mark while it is on.
     *
     * @param text    the text
     * @param checked whether the switch is on
     * @param action  the command that turns it over
     * @return the created {@link MenuItem} instance
     */
    public static @NotNull MenuItem ofSwitch(@NotNull String text, @NotNull BooleanSupplier checked, @NotNull Runnable action) {
        return new MenuItem(text, null, action, ALWAYS, checked, false);
    }

    /**
     * Creates a {@link MenuItem} instance of a separator line.
     *
     * @return the created {@link MenuItem} instance
     */
    public static @NotNull MenuItem separator() {
        return new MenuItem("", null, () -> {
        }, () -> false, null, true);
    }


    private final @NotNull String text;
    private final @Nullable String icon;
    private final @NotNull Runnable action;
    private final @NotNull BooleanSupplier enabled;
    private final @Nullable BooleanSupplier checked;
    private final boolean separator;

    private MenuItem(@NotNull String text, @Nullable String icon, @NotNull Runnable action, @NotNull BooleanSupplier enabled,
                     @Nullable BooleanSupplier checked, boolean separator) {
        this.text      = text;
        this.icon      = icon;
        this.action    = action;
        this.enabled   = enabled;
        this.checked   = checked;
        this.separator = separator;
    }


    /**
     * @return the text
     */
    public @NotNull String getText() {
        return this.text;
    }

    /**
     * @return the name of the icon, or {@code null} for none
     */
    public @Nullable String getIcon() {
        return this.icon;
    }

    /**
     * @return {@code true} if the command can run, {@code false} otherwise
     */
    public boolean isEnabled() {
        return !this.separator && this.enabled.getAsBoolean();
    }

    /**
     * @return {@code true} if the entry is a switch, {@code false} otherwise
     */
    public boolean isSwitch() {
        return this.checked != null;
    }

    /**
     * @return {@code true} if the entry is a switch that is on, {@code false} otherwise
     */
    public boolean isChecked() {
        BooleanSupplier current = this.checked;

        return current != null && current.getAsBoolean();
    }

    /**
     * @return {@code true} if the entry is a separator line, {@code false} otherwise
     */
    public boolean isSeparator() {
        return this.separator;
    }


    /**
     * Runs the command if it can run.
     */
    public void run() {
        if (this.isEnabled()) {
            this.action.run();
        }
    }
}
