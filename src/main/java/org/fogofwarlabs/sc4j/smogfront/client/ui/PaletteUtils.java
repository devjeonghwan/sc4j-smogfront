package org.fogofwarlabs.sc4j.smogfront.client.ui;


/**
 * Holds the colours of the game's interface outside the game, packed {@code 0xRRGGBBAA}, and mixes them.
 */
public final class PaletteUtils {
    /**
     * The near-black ink behind panels and fields.
     */
    public static final int INK = 0x0E0C0AFF;
    /**
     * The fill of a field.
     */
    public static final int FIELD = 0x15120FE6;
    /**
     * The fill of a hovered or open field.
     */
    public static final int FIELD_HOVER = 0x211C17F0;
    /**
     * The fill of a band behind a heading or a row.
     */
    public static final int BAND = 0x2A231CD0;
    /**
     * The edge of a field and the rule between parts of a panel.
     */
    public static final int EDGE = 0x5A4A36FF;
    /**
     * The light edge of a raised part.
     */
    public static final int EDGE_LIGHT = 0x8A7458FF;
    /**
     * The haze of the smog: the colour of the veils and the drifting smog.
     */
    public static final int SMOG = 0xC8A878FF;
    /**
     * The dark haze at the foot of the screen.
     */
    public static final int SMOG_DARK = 0x3A2C1EFF;
    /**
     * The accent: selections, focus, glows and the lights of buttons.
     */
    public static final int AMBER = 0xE8A040FF;
    /**
     * The bright accent: hovered texts and the core of glows.
     */
    public static final int AMBER_BRIGHT = 0xFFD08AFF;
    /**
     * The dark accent: the fill of a selection.
     */
    public static final int AMBER_DARK = 0x6A4418FF;
    /**
     * The colour of texts.
     */
    public static final int TEXT = 0xE8DFCCFF;
    /**
     * The colour of secondary texts: captions, details and headers of tables.
     */
    public static final int TEXT_SECONDARY = 0xA89C88FF;
    /**
     * The colour of texts that cannot be used.
     */
    public static final int TEXT_MUTED = 0x6E655AFF;
    /**
     * The colour of warnings and losses.
     */
    public static final int DANGER = 0xD8553FFF;
    /**
     * The colour of good news and readiness.
     */
    public static final int GOOD = 0x8CC86AFF;
    /**
     * The accent of the Seren.
     */
    public static final int SEREN = 0x4FC8B8FF;
    /**
     * The accent of the Faber.
     */
    public static final int FABER = 0xE07A2EFF;
    /**
     * The accent of the Caligo.
     */
    public static final int CALIGO = 0x9A86B8FF;

    private static final int CHANNEL_MASK = 0xFF;
    private static final int ALPHA_MASK = 0xFFFFFF00;
    private static final float CHANNEL_MAXIMUM = 255;

    /**
     * Returns the alpha of a colour.
     *
     * @param color the packed colour
     * @return the alpha, {@code 0} (clear) to {@code 1} (opaque)
     */
    public static float getAlpha(int color) {
        return (color & CHANNEL_MASK) / CHANNEL_MAXIMUM;
    }

    /**
     * Returns a colour with another alpha.
     *
     * @param color the packed colour
     * @param alpha the alpha, {@code 0} (clear) to {@code 1} (opaque), clamped
     * @return the packed colour with the alpha
     */
    public static int withAlpha(int color, float alpha) {
        int value = Math.round(Math.max(0, Math.min(1, alpha)) * CHANNEL_MAXIMUM);

        return color & ALPHA_MASK | value;
    }

    /**
     * Returns a colour with its alpha multiplied.
     *
     * @param color  the packed colour
     * @param factor the factor, {@code 0} to {@code 1}, clamped
     * @return the packed colour with the multiplied alpha
     */
    public static int fade(int color, float factor) {
        return withAlpha(color, getAlpha(color) * factor);
    }

    /**
     * Mixes two colours channel by channel, alpha included.
     *
     * @param from  the packed colour at {@code 0}
     * @param to    the packed colour at {@code 1}
     * @param share the share of {@code to}, {@code 0} to {@code 1}, clamped
     * @return the packed mixed colour
     */
    public static int mix(int from, int to, float share) {
        float clamped = Math.max(0, Math.min(1, share));
        int mixed = 0;

        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
            int fromChannel = from >>> shift & CHANNEL_MASK;
            int toChannel = to >>> shift & CHANNEL_MASK;

            mixed |= Math.round(fromChannel + (toChannel - fromChannel) * clamped) << shift;
        }

        return mixed;
    }

    private PaletteUtils() {
    }
}
