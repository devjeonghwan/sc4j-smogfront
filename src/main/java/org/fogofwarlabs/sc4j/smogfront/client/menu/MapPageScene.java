package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PagePanel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows the setup of a game on one map as a page: at the left the maps ({@link MapBrowser}), in the middle the plan and the details of the
 * chosen one ({@link MapView}), at the right what the setup adds, and in the footer Back, the cancel button, and Start, the default. A second
 * press on the chosen map starts as well.
 */
public abstract class MapPageScene extends PageScene {
    /**
     * The left edge of what the setup adds.
     */
    protected static final int SIDE_LEFT;
    /**
     * The width of what the setup adds.
     */
    protected static final int SIDE_WIDTH;

    private static final int LIST_WIDTH = 276;
    private static final int VIEW_WIDTH = 284;

    static {
        SIDE_LEFT  = MenuPage.LEFT + LIST_WIDTH + VIEW_WIDTH + 2 * MenuPage.GAP;
        SIDE_WIDTH = MenuPage.LEFT + MenuPage.INNER_WIDTH - SIDE_LEFT;
    }

    private final @NotNull String name;
    private final @NotNull GameText title;

    private final @NotNull List<@NotNull MapReference> maps;
    private int map;

    private @Nullable MapView view;
    private @Nullable Button startButton;

    /**
     * Creates a {@link MapPageScene} instance that is not open.
     *
     * @param shared the shared services of the game's scenes
     * @param name   the name of the menu's layer
     * @param title  the title of the page
     * @param maps   the maps to choose from
     * @param map    the index of the chosen map
     */
    protected MapPageScene(@NotNull SmogfrontClient shared, @NotNull String name, @NotNull GameText title,
                           @NotNull List<@NotNull MapReference> maps, int map) {
        super(shared);

        this.name  = name;
        this.title = title;

        this.maps = List.copyOf(maps);
        this.map  = map;

        this.view        = null;
        this.startButton = null;
    }

    /**
     * Returns the chosen map.
     *
     * @return the reference of the map, or {@code null} without maps
     */
    protected final @Nullable MapReference findReference() {
        return this.map < this.maps.size() ? this.maps.get(this.map) : null;
    }

    /**
     * Returns the model of the chosen map.
     *
     * @return the model, or {@code null} without maps
     */
    protected final @Nullable MapModel findMap() {
        MapReference reference = this.findReference();

        return reference != null ? this.getShared().getMaps().getCatalog().require(reference) : null;
    }


    /**
     * Adds what the setup shows beside the maps, between {@link #SIDE_LEFT} and the right edge of the content.
     *
     * @param page the page
     */
    protected abstract void fillPage(@NotNull MenuPage page);

    /**
     * Binds the widgets the setup added.
     *
     * @param controller the controller of the layer
     */
    protected abstract void bind(@NotNull LayerController controller);

    /**
     * Shows the setup of the chosen map in the widgets.
     */
    protected abstract void showSetup();

    /**
     * Called when the person chose another map, before the setup shows it.
     *
     * @implSpec Does nothing.
     */
    protected void onMapChanged() {
    }

    /**
     * Starts the game of the setup.
     */
    protected abstract void start();

    /**
     * Leaves the setup.
     */
    protected abstract void leave();

    /**
     * Sets the marks of the start locations of the shown plan.
     *
     * @param colors the packed colour of each start location in the map's order, {@code 0} for one nobody plays
     * @param labels the label of each start location in the map's order
     */
    protected final void showStarts(@NotNull List<@NotNull Integer> colors, @NotNull List<@NotNull String> labels) {
        MapView shown = this.view;

        if (shown != null) {
            shown.setStarts(colors, labels);
        }
    }

    /**
     * Sets whether the game can start.
     *
     * @param ready {@code true} to enable Start
     */
    protected final void setReady(boolean ready) {
        Button start = this.startButton;

        if (start != null) {
            start.setEnabled(ready);
        }
    }

    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu; called each time the scene opens and when the
     * scale or the language changes.
     *
     * @return the layer
     */
    @Override
    protected final @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        GameTexts texts = shared.getTexts();
        MenuPage page = new MenuPage(this.name, this.getTheme(), texts.get(this.title));
        int stripped = MenuPage.TOP + PagePanel.STRIP_HEIGHT + MenuPage.PADDING;
        int listInner = LIST_WIDTH - 2 * MenuPage.PADDING;
        int viewLeft = MenuPage.LEFT + LIST_WIDTH + MenuPage.GAP;
        int viewInner = VIEW_WIDTH - 2 * MenuPage.PADDING;

        page.addPanel(texts.get(GameText.MAP_CHOOSE), MenuPage.LEFT, MenuPage.TOP, LIST_WIDTH, MenuPage.INNER_HEIGHT);
        page.addPanel(texts.get(GameText.SETUP_MAP), viewLeft, MenuPage.TOP, VIEW_WIDTH, MenuPage.INNER_HEIGHT);

        MapBrowser browser = page.add(new MapBrowser(shared, this.getScale(), this.maps, this.maps.isEmpty() ? MapBrowser.NO_MAP : this.map),
                                      MenuPage.LEFT + MenuPage.PADDING, stripped, listInner,
                                      MenuPage.INNER_HEIGHT - PagePanel.STRIP_HEIGHT - 2 * MenuPage.PADDING);

        this.view = page.add(new MapView(shared), viewLeft + MenuPage.PADDING, stripped, viewInner, viewInner + MapView.TEXT_HEIGHT);

        this.fillPage(page);

        Button back = page.addBack(texts.get(GameText.SETUP_BACK));
        Button start = page.addAction(texts.get(GameText.SETUP_START));
        UiLayer menu = page.build();
        LayerController controller = menu.getController();

        start.setDefault(true);

        this.startButton = start;

        browser.bind(controller, () -> {
            this.map = browser.getChosen();

            this.onMapChanged();
            this.showMap();
        }, this::start);
        controller.bind(start).onActivated(button -> this.start());
        controller.bind(back).onActivated(button -> this.leave());

        this.bind(controller);
        browser.showMaps();
        this.showMap();

        return menu;
    }

    private void showMap() {
        MapView shown = this.view;

        if (shown != null) {
            shown.setMap(this.findMap());
        }

        this.showSetup();
    }


    /**
     * Closes the scene and releases what it holds. A switcher closes a scene it opened when the scene is left or the switcher closes, and the
     * retained scene only when the switcher closes, also if it never opened it. It closes no other scene it never opened.
     * <p>
     * Drops the layer of the menu and its widgets.
     */
    @Override
    public void close() {
        super.close();

        this.view        = null;
        this.startButton = null;
    }
}
