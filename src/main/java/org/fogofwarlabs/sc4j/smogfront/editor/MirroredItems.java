package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Holds items and their images under the chosen symmetry: for each item, the item of the same sort that stands at each image of its place,
 * found within half a cell. A move, a removal or an edit of the items is repeated on the images, so that a symmetric map stays symmetric.
 */
public final class MirroredItems {
    private static final float HALF = 0.5f;

    /**
     * Names how the images follow an edit of the items.
     */
    public enum ImageChange {
        /**
         * The images stay as they are, such as for a change of the owner.
         */
        KEEP,
        /**
         * The images get the same edit, such as a change of the type.
         */
        EDIT,
        /**
         * The images move by the image of the item's move, such as for a change of the position.
         */
        MOVE
    }


    /**
     * Holds one image: the index of its item, the index of the image under the symmetry and the item that stands there.
     */
    private static final class Image {
        private final int source;
        private final int index;
        private final @NotNull MapItem item;

        private Image(int source, int index, @NotNull MapItem item) {
            this.source = source;
            this.index  = index;
            this.item   = item;
        }
    }


    /**
     * Creates a {@link MirroredItems} instance of items without images.
     *
     * @param items the items
     * @return the created {@link MirroredItems} instance
     */
    public static @NotNull MirroredItems alone(@NotNull List<@NotNull MapItem> items) {
        return new MirroredItems(List.copyOf(items), new ArrayList<>(), Symmetry.OFF, 0, 0);
    }

    /**
     * Creates a {@link MirroredItems} instance of items and their images on the session's map under the session's symmetry; an item that is
     * itself one of the items, or the image of an earlier one, is not taken again.
     *
     * @param session the session
     * @param items   the items
     * @return the created {@link MirroredItems} instance
     */
    public static @NotNull MirroredItems find(@NotNull EditorSession session, @NotNull List<@NotNull MapItem> items) {
        GridTopology grid = session.getMap().getTileGrid();
        Symmetry symmetry = session.getOptions().getSymmetry();
        float width = grid.getWorldWidth();
        float height = grid.getWorldHeight();
        int count = symmetry.getImageCount(width, height);
        List<Image> images = new ArrayList<>();

        if (count <= 1 || items.isEmpty()) {
            return alone(items);
        }

        float reach = Math.max(grid.getCellWidth(), grid.getCellHeight()) * HALF;
        List<MapItem> candidates = session.listItems();
        Set<MapItem> taken = new HashSet<>(items);

        for (int source = 0; source < items.size(); source++) {
            MapItem item = items.get(source);

            for (int index = 1; index < count; index++) {
                float[] place = symmetry.findImage(index, item.getX(), item.getY(), width, height);
                MapItem found = findNearest(candidates, item, place, reach, taken);

                if (found != null) {
                    taken.add(found);
                    images.add(new Image(source, index, found));
                }
            }
        }

        return new MirroredItems(List.copyOf(items), images, symmetry, width, height);
    }

    private static @Nullable MapItem findNearest(@NotNull List<@NotNull MapItem> candidates, @NotNull MapItem item, float @NotNull [] place,
                                                 float reach, @NotNull Set<@NotNull MapItem> taken) {
        MapItem nearest = null;
        float nearestDistance = reach;

        for (MapItem candidate : candidates) {
            float distance = Math.max(Math.abs(candidate.getX() - place[0]), Math.abs(candidate.getY() - place[1]));

            if (distance <= nearestDistance && !taken.contains(candidate) && item.matchesImage(candidate)) {
                nearest         = candidate;
                nearestDistance = distance;
            }
        }

        return nearest;
    }

    private final @NotNull List<@NotNull MapItem> items;
    private final @NotNull List<@NotNull Image> images;

    private final @NotNull Symmetry symmetry;
    private final float width;
    private final float height;

    private MirroredItems(@NotNull List<@NotNull MapItem> items, @NotNull List<@NotNull Image> images, @NotNull Symmetry symmetry,
                          float width, float height) {
        this.items  = items;
        this.images = images;

        this.symmetry = symmetry;
        this.width    = width;
        this.height   = height;
    }


    /**
     * @return the items without their images
     */
    public @NotNull List<@NotNull MapItem> getItems() {
        return this.items;
    }

    /**
     * @return the images of the items
     */
    public @NotNull List<@NotNull MapItem> getImages() {
        List<MapItem> found = new ArrayList<>();

        this.images.forEach(image -> found.add(image.item));

        return found;
    }


    /**
     * @return the items, then their images
     */
    public @NotNull List<@NotNull MapItem> listAll() {
        List<MapItem> all = new ArrayList<>(this.items);

        all.addAll(this.getImages());

        return all;
    }

    /**
     * Moves the items by a distance and each image by the image of its item's move.
     *
     * @param map       the map
     * @param distanceX the distance across in world units
     * @param distanceY the distance down in world units
     * @return the moved items, then the moved images, in the order of {@link #listAll}
     */
    public @NotNull List<@NotNull MapItem> moveAll(@NotNull EditorMap map, int distanceX, int distanceY) {
        List<MapItem> moved = new ArrayList<>();

        for (MapItem item : this.items) {
            moved.add(item.moveBy(map, distanceX, distanceY));
        }

        for (Image image : this.images) {
            moved.add(this.moveImage(map, image, this.items.get(image.source), moved.get(image.source)));
        }

        return moved;
    }

    /**
     * Edits the items, and the images as asked.
     *
     * @param map    the map
     * @param edit   gives the edited version of an item
     * @param change how the images follow
     * @return the edited items, then the images, in the order of {@link #listAll}
     */
    public @NotNull List<@NotNull MapItem> editAll(@NotNull EditorMap map, @NotNull UnaryOperator<@NotNull MapItem> edit,
                                                   @NotNull ImageChange change) {
        List<MapItem> edited = new ArrayList<>();

        for (MapItem item : this.items) {
            edited.add(edit.apply(item));
        }

        for (Image image : this.images) {
            MapItem next = switch (change) {
                case KEEP -> image.item;
                case EDIT -> edit.apply(image.item);
                case MOVE -> this.moveImage(map, image, this.items.get(image.source), edited.get(image.source));
            };

            edited.add(next);
        }

        return edited;
    }

    private @NotNull MapItem moveImage(@NotNull EditorMap map, @NotNull Image image, @NotNull MapItem before, @NotNull MapItem after) {
        float[] from = this.symmetry.findImage(image.index, before.getX(), before.getY(), this.width, this.height);
        float[] to = this.symmetry.findImage(image.index, after.getX(), after.getY(), this.width, this.height);

        return image.item.moveBy(map, Math.round(to[0] - from[0]), Math.round(to[1] - from[1]));
    }
}
