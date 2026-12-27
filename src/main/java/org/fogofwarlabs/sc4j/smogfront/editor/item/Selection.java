package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Holds the selected items of an edited map in the order they were selected, each once.
 */
public final class Selection {
    private final @NotNull Set<@NotNull MapItem> items;

    /**
     * Creates an empty {@link Selection} instance.
     */
    public Selection() {
        this.items = new LinkedHashSet<>();
    }


    /**
     * @return the selected items in their order
     */
    public @NotNull List<@NotNull MapItem> getItems() {
        return List.copyOf(this.items);
    }

    /**
     * @return the number of selected items
     */
    public int size() {
        return this.items.size();
    }

    /**
     * @return {@code true} if nothing is selected, {@code false} otherwise
     */
    public boolean isEmpty() {
        return this.items.isEmpty();
    }


    /**
     * Tells whether an item is selected.
     *
     * @param item the item
     * @return {@code true} if it is selected, {@code false} otherwise
     */
    public boolean contains(@NotNull MapItem item) {
        return this.items.contains(item);
    }

    /**
     * Tells whether the item of a value of the map's lists is selected.
     *
     * @param value the value
     * @return {@code true} if it is selected, {@code false} otherwise
     */
    public boolean containsValue(@NotNull Object value) {
        for (MapItem item : this.items) {
            if (item.getValue() == value) {
                return true;
            }
        }

        return false;
    }

    /**
     * Selects items in the place of the selected ones.
     *
     * @param chosen the items
     */
    public void set(@NotNull Collection<? extends @NotNull MapItem> chosen) {
        this.items.clear();
        this.items.addAll(chosen);
    }

    /**
     * Adds items to the selection.
     *
     * @param chosen the items
     */
    public void addAll(@NotNull Collection<? extends @NotNull MapItem> chosen) {
        this.items.addAll(chosen);
    }

    /**
     * Selects an item that is not selected, and takes a selected one out of the selection.
     *
     * @param item the item
     */
    public void toggle(@NotNull MapItem item) {
        if (!this.items.remove(item)) {
            this.items.add(item);
        }
    }

    /**
     * Takes everything out of the selection.
     */
    public void clear() {
        this.items.clear();
    }

    /**
     * Takes the items out of the selection whose values the map does not hold.
     *
     * @param map the map
     * @return {@code true} if the selection changed, {@code false} otherwise
     */
    public boolean retainIn(@NotNull EditorMap map) {
        List<MapItem> gone = new ArrayList<>();

        for (MapItem item : this.items) {
            if (!item.isIn(map)) {
                gone.add(item);
            }
        }

        gone.forEach(this.items::remove);

        return !gone.isEmpty();
    }
}
