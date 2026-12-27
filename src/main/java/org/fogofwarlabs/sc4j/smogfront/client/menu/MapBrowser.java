package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.TextAlignment;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Lets the person choose a map: a row of buttons that narrows the maps to a number of players, shown when the maps differ in it, over the list
 * of the maps ({@link MapList}). The chosen map stays chosen while the filter hides it.
 */
public final class MapBrowser extends Container {
    /**
     * The index of no map.
     */
    public static final int NO_MAP = -1;

    private static final int ALL = 0;

    private static final int FILTER_HEIGHT = 30;
    private static final int FILTER_GAP = 4;
    private static final int LIST_GAP = 8;

    private final @NotNull SmogfrontClient shared;
    private final @NotNull InterfaceScale scale;

    private final @NotNull List<@NotNull MapReference> references;
    private final @NotNull List<@NotNull MapModel> models;

    private final @NotNull List<@NotNull Integer> counts;
    private final @NotNull List<@NotNull Button> filters;
    private final @NotNull MapList list;

    private final @NotNull List<@NotNull Integer> listed;
    private int filter;
    private int chosen;

    /**
     * Creates a {@link MapBrowser} instance.
     *
     * @param shared     the shared services of the game's scenes
     * @param scale      the scale the browser lays out at
     * @param references the maps
     * @param chosen     the index of the chosen map, or {@link #NO_MAP}
     */
    public MapBrowser(@NotNull SmogfrontClient shared, @NotNull InterfaceScale scale, @NotNull List<@NotNull MapReference> references, int chosen) {
        TreeSet<Integer> found = new TreeSet<>();

        this.shared = shared;
        this.scale  = scale;

        this.references = List.copyOf(references);
        this.models     = new ArrayList<>(references.size());

        this.counts  = new ArrayList<>();
        this.filters = new ArrayList<>();
        this.list    = new MapList(shared);

        this.listed = new ArrayList<>();
        this.filter = ALL;
        this.chosen = chosen;

        for (MapReference reference : references) {
            MapModel model = shared.getMaps().getCatalog().require(reference);

            this.models.add(model);
            found.add(MapDetailsUtils.countPlayers(model));
        }

        if (found.size() > 1) {
            this.addFilter(ALL, shared.getTexts().get(GameText.MAP_FILTER_ALL));

            for (int count : found) {
                this.addFilter(count, Integer.toString(count));
            }
        }

        this.add(this.list);
    }

    private void addFilter(int count, @NotNull String text) {
        Button button = new Button(text);

        button.setStyleKey(InterfaceThemeUtils.SMALL);
        button.setTextAlignment(TextAlignment.CENTER);

        this.counts.add(count);
        this.filters.add(button);
        this.add(button);
    }

    /**
     * @return the index of the chosen map, or {@link #NO_MAP}
     */
    public int getChosen() {
        return this.chosen;
    }

    /**
     * @return the chosen map, or {@code null} for none
     */
    public @Nullable MapReference findChosen() {
        return this.chosen != NO_MAP ? this.references.get(this.chosen) : null;
    }

    /**
     * @return the model of the chosen map, or {@code null} for none
     */
    public @Nullable MapModel findModel() {
        return this.chosen != NO_MAP ? this.models.get(this.chosen) : null;
    }


    /**
     * Binds the widgets of the browser.
     *
     * @param controller the controller of the layer the browser stands in
     * @param changed    called when the person chooses another map
     * @param accepted   called when the person presses the chosen map twice
     */
    public void bind(@NotNull LayerController controller, @NotNull Runnable changed, @NotNull Runnable accepted) {
        for (int index = 0; index < this.filters.size(); index++) {
            int count = this.counts.get(index);

            controller.bind(this.filters.get(index)).onActivated(button -> {
                this.filter = count;

                this.showMaps();
            });
        }

        controller.bind(this.list).onChanged(shown -> {
            this.chosen = this.listed.get(shown.getSelection());

            changed.run();
        }).onActivated(shown -> accepted.run());
    }

    /**
     * Called after the bounds changed.
     * <p>
     * Lays out the filter and the list.
     */
    @Override
    protected void onBoundsChanged() {
        int gap = this.scale.round(FILTER_GAP);
        int filterHeight = this.filters.isEmpty() ? 0 : this.scale.round(FILTER_HEIGHT);
        int listTop = this.filters.isEmpty() ? 0 : filterHeight + this.scale.round(LIST_GAP);
        float width = (this.getWidth() + gap) / Math.max(this.filters.size(), 1) - gap;

        for (int index = 0; index < this.filters.size(); index++) {
            this.filters.get(index).setBounds(index * (width + gap), 0, width, filterHeight);
        }

        this.list.setBounds(0, listTop, this.getWidth(), this.getHeight() - listTop);
    }

    /**
     * Shows the maps of the chosen number of players in the list. Called once the browser stands in its layer, and when the filter changes.
     */
    public void showMaps() {
        List<MapModel> shown = new ArrayList<>();

        this.listed.clear();

        for (int index = 0; index < this.models.size(); index++) {
            if (this.filter == ALL || MapDetailsUtils.countPlayers(this.models.get(index)) == this.filter) {
                this.listed.add(index);
                shown.add(this.models.get(index));
            }
        }

        for (int index = 0; index < this.filters.size(); index++) {
            this.filters.get(index).setSelected(this.counts.get(index) == this.filter);
        }

        this.list.setMaps(shown, this.listed.indexOf(this.chosen));
    }
}
