package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Changes the lists of an edited map by the identity of their values, so that equal values stay apart.
 */
final class ItemListUtils {
    private ItemListUtils() {
    }


    /**
     * Tells whether a list holds a value object.
     *
     * @param values the values
     * @param value  the value object
     * @return {@code true} if the list holds the object, {@code false} otherwise
     */
    static boolean holds(@NotNull List<?> values, @NotNull Object value) {
        for (Object held : values) {
            if (held == value) {
                return true;
            }
        }

        return false;
    }

    /**
     * Creates a copy of a list without a value object.
     *
     * @param values the values
     * @param value  the value object
     * @param <T>    the type of the values
     * @return the copy
     */
    static <T> @NotNull List<T> copyWithout(@NotNull List<T> values, @NotNull Object value) {
        List<T> changed = new ArrayList<>(values);

        for (int index = 0; index < changed.size(); index++) {
            if (changed.get(index) == value) {
                changed.remove(index);

                break;
            }
        }

        return changed;
    }

    /**
     * Creates a copy of a list with a value object in the place of another.
     *
     * @param values the values
     * @param value  the value object to replace; the new one goes to the end if the list does not hold it
     * @param with   the new value object
     * @param <T>    the type of the values
     * @return the copy
     */
    static <T> @NotNull List<T> replace(@NotNull List<T> values, @NotNull Object value, @NotNull T with) {
        List<T> changed = new ArrayList<>(values);

        for (int index = 0; index < changed.size(); index++) {
            if (changed.get(index) == value) {
                changed.set(index, with);

                return changed;
            }
        }

        changed.add(with);

        return changed;
    }

    /**
     * Creates a copy of a list with a value at its end.
     *
     * @param values the values
     * @param value  the value
     * @param <T>    the type of the values
     * @return the copy
     */
    static <T> @NotNull List<T> copyWith(@NotNull List<T> values, @NotNull T value) {
        List<T> changed = new ArrayList<>(values);

        changed.add(value);

        return changed;
    }

    /**
     * Keeps a value between limits.
     *
     * @param value   the value
     * @param minimum the lower limit, returned if it is above the upper one
     * @param maximum the upper limit
     * @return the value inside the limits
     */
    static int clamp(int value, int minimum, int maximum) {
        return Math.clamp(value, minimum, Math.max(minimum, maximum));
    }
}
