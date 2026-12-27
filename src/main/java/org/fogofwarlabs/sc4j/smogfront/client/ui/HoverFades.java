package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Eases the highlight of widgets in and out: each widget asked for has a fade from {@code 0} (off) to {@code 1} (on) that moves towards its
 * target at a fixed rate over the client time. The menus set the time once per update; the skins read the fades while they draw.
 */
public final class HoverFades {
    /**
     * The milliseconds a fade takes from off to on.
     */
    public static final float RISE_TIME = 90;
    /**
     * The milliseconds a fade takes from on to off.
     */
    public static final float FALL_TIME = 260;

    private static final long NEVER = Long.MIN_VALUE;

    /**
     * The fade of one widget.
     */
    private static final class Fade {
        private float value;
        private long time;

        private Fade(long time) {
            this.value = 0;
            this.time  = time;
        }
    }


    private final @NotNull Map<@NotNull Widget, @NotNull Fade> fades;

    private long time;

    /**
     * Creates a {@link HoverFades} instance without fades at the time {@code 0}.
     */
    public HoverFades() {
        this.fades = new WeakHashMap<>();

        this.time = NEVER;
    }

    /**
     * @return the client time in milliseconds
     */
    public long getTime() {
        return this.time == NEVER ? 0 : this.time;
    }

    /**
     * Sets the client time.
     *
     * @param time the client time in milliseconds
     */
    public void setTime(long time) {
        this.time = time;
    }


    /**
     * Moves the fade of a widget towards its target by the time passed since it was last asked for and returns it.
     *
     * @param widget the widget
     * @param on     whether the highlight is on
     * @return the fade, {@code 0} to {@code 1}
     */
    public float getFade(@NotNull Widget widget, boolean on) {
        long now = this.getTime();
        Fade fade = this.fades.computeIfAbsent(widget, key -> new Fade(now));
        float elapsed = Math.max(0, now - fade.time);

        fade.value = on ? Math.min(1, fade.value + elapsed / RISE_TIME) : Math.max(0, fade.value - elapsed / FALL_TIME);
        fade.time  = now;

        return fade.value;
    }
}
