package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

/**
 * Shows the fields of trigger types that hold a time in seconds while map files keep them in game ticks, {@value #TICKS_PER_SECOND} to a
 * second. A time shows with one decimal, or with two when it is no whole tenth of a second, so that every tick count shows exactly and
 * comes back unchanged when the shown text is applied again.
 */
public final class TriggerDurationUtils {
    /**
     * The game ticks in one second.
     */
    public static final int TICKS_PER_SECOND = 20;

    private static final @NotNull Set<@NotNull String> FIELDS = Set.of("elapsed-ticks/amount", "timer/amount", "countdown/amount",
                                                                       "set-timer/amount", "wait/amount", "transmission/duration",
                                                                       "mark-ground/duration");
    private static final char KEY_SEPARATOR = '/';
    private static final int SHOWN_DECIMALS = 1;

    /**
     * Tells whether a field of a trigger type holds a time.
     *
     * @param type  the name of the type, such as {@code wait}
     * @param field the name of the field, such as {@code amount}
     * @return {@code true} if the field holds game ticks shown as seconds, {@code false} otherwise
     */
    public static boolean isDuration(@NotNull String type, @NotNull String field) {
        return FIELDS.contains(type + KEY_SEPARATOR + field);
    }

    /**
     * Returns a number of game ticks as seconds: one decimal, or two for a time that is no whole tenth of a second.
     *
     * @param ticks the game ticks
     * @return the seconds, such as {@code 2.5}
     */
    public static @NotNull String format(long ticks) {
        BigDecimal seconds = BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(TICKS_PER_SECOND));

        return seconds.scale() <= SHOWN_DECIMALS ? seconds.setScale(SHOWN_DECIMALS, RoundingMode.UNNECESSARY).toPlainString()
                                                 : seconds.toPlainString();
    }

    /**
     * Reads seconds as game ticks.
     *
     * @param text the seconds, such as {@code 2.5}
     * @return the game ticks, or {@code null} if the text is no number or no whole number of ticks
     */
    public static @Nullable Long parse(@NotNull String text) {
        try {
            BigDecimal ticks = new BigDecimal(text.strip().replace(',', '.')).multiply(BigDecimal.valueOf(TICKS_PER_SECOND));

            return ticks.stripTrailingZeros().scale() <= 0 ? ticks.longValueExact() : null;
        } catch (NumberFormatException | ArithmeticException exception) {
            return null;
        }
    }


    private TriggerDurationUtils() {
    }
}
