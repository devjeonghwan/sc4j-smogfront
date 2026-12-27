package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MapBrowser;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MapView;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuForm;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Lets the person choose a map in a popup: the maps ({@link MapBrowser}) beside the plan of the chosen one ({@link MapView}).
 */
public final class MapPicker {
    /**
     * The width of the picker in base units.
     */
    public static final int WIDTH;
    /**
     * The height of the picker in base units.
     */
    public static final int HEIGHT;
    /**
     * The gap between the parts of the picker in base units.
     */
    public static final int GAP = 20;

    private static final int LIST_WIDTH = 290;
    private static final int VIEW_WIDTH = 240;

    private static final @NotNull String NAME = "map-picker";

    static {
        WIDTH  = LIST_WIDTH + GAP + VIEW_WIDTH;
        HEIGHT = VIEW_WIDTH + MapView.TEXT_HEIGHT;
    }

    /**
     * Adds a picker of every map at the left of the next row of a form; the row does not move down.
     *
     * @param shared the shared services of the game's scenes
     * @param form   the form
     * @param chosen the index of the chosen map among the game's maps
     * @return the created {@link MapPicker} instance
     */
    public static @NotNull MapPicker add(@NotNull SmogfrontClient shared, @NotNull MenuForm form, int chosen) {
        MapBrowser browser = new MapBrowser(shared, form.getScale(), shared.getMaps().getReferences(), chosen);

        return new MapPicker(form.addWidget(browser, 0, LIST_WIDTH, HEIGHT),
                             form.addWidget(new MapView(shared), LIST_WIDTH + GAP, VIEW_WIDTH, HEIGHT));
    }

    /**
     * Opens a popup over the client's current scene that asks for a map.
     *
     * @param shared   the shared services of the game's scenes
     * @param chosen   the index of the chosen map among the game's maps
     * @param receiver receives the map when the person accepts it
     */
    public static void open(@NotNull SmogfrontClient shared, int chosen, @NotNull Consumer<@NotNull MapReference> receiver) {
        UiLayerStack layers = shared.getClient().getLayers();
        GameTexts texts = shared.getTexts();
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH + 2 * MenuForm.MARGIN);

        form.addTitle(texts.get(GameText.MAP_CHOOSE));

        MapPicker picker = add(shared, form, chosen);

        form.addSpace(HEIGHT + 2 * MenuForm.ROW_GAP);

        List<Button> buttons = form.addButtons(texts.get(GameText.POPUP_OK), texts.get(GameText.CREATE_ROOM_CANCEL));
        Button accept = buttons.getFirst();
        Button cancel = buttons.getLast();
        UiLayer popup = form.build();
        LayerController controller = popup.getController();
        Runnable accepted = () -> {
            MapReference map = picker.findChosen();

            layers.remove(popup);

            if (map != null) {
                receiver.accept(map);
            }
        };

        accept.setDefault(true);
        cancel.setCancel(true);

        shared.getSounds().bind(controller);

        picker.bind(controller, accepted);
        controller.bind(accept).onActivated(button -> accepted.run());
        controller.bind(cancel).onActivated(button -> layers.remove(popup));

        layers.push(popup);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);
    }


    private final @NotNull MapBrowser browser;
    private final @NotNull MapView view;

    private MapPicker(@NotNull MapBrowser browser, @NotNull MapView view) {
        this.browser = browser;
        this.view    = view;
    }

    /**
     * @return the chosen map, or {@code null} for none
     */
    public @Nullable MapReference findChosen() {
        return this.browser.findChosen();
    }


    /**
     * Binds the widgets of the picker and shows the maps; called once the layer is built.
     *
     * @param controller the controller of the layer
     * @param accepted   called when the person presses the chosen map twice
     */
    public void bind(@NotNull LayerController controller, @NotNull Runnable accepted) {
        this.browser.bind(controller, () -> this.view.setMap(this.browser.findModel()), accepted);
        this.browser.showMaps();
        this.view.setMap(this.browser.findModel());
    }
}
