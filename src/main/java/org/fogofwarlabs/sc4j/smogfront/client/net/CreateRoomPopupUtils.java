package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MapBrowser;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuForm;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.Heading;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Asks for what a new room is created with, as a popup over the list of the rooms: at the left its map ({@link MapBrowser}) with the plan of the
 * chosen one, at the right the name of the room, its password, empty for a room everybody can join, and the number of observers it takes. Create
 * hands the choices to the receiver; Cancel only closes the popup.
 */
public final class CreateRoomPopupUtils {
    /**
     * The most characters of a room name.
     */
    public static final int MAXIMUM_NAME_LENGTH = 24;
    /**
     * The most observers of a room.
     */
    public static final int MAXIMUM_OBSERVERS = 4;

    private static final @NotNull String NAME = "create-room";

    private static final int WIDTH = 900;
    private static final int FIELDS_WIDTH = 270;
    private static final int FIELDS_LEFT = MapPicker.WIDTH + MapPicker.GAP;
    private static final int FIELD_STEP = 2 * MenuForm.ROW_HEIGHT + MenuForm.ROW_GAP;
    private static final int DEFAULT_OBSERVERS = 2;

    /**
     * Receives the choices of a room that is to be created.
     */
    public interface Receiver {
        /**
         * Creates the room.
         *
         * @param roomName  the name of the room
         * @param password  the password of the room, empty for none
         * @param map       the map of the room
         * @param observers the number of members the room takes beside its slots
         */
        void create(@NotNull String roomName, @NotNull String password, @NotNull MapReference map, int observers);
    }

    /**
     * Opens the popup over the client's current scene.
     *
     * @param shared   the shared services of the game's scenes
     * @param roomName the name the room has until the person changes it
     * @param receiver receives the choices when Create is pressed
     */
    public static void open(@NotNull SmogfrontClient shared, @NotNull String roomName, @NotNull Receiver receiver) {
        UiLayerStack layers = shared.getClient().getLayers();
        GameTexts texts = shared.getTexts();
        List<String> observerCounts = new ArrayList<>();
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH);

        for (int count = 0; count <= MAXIMUM_OBSERVERS; count++) {
            observerCounts.add(Integer.toString(count));
        }

        form.addTitle(texts.get(GameText.CREATE_ROOM_TITLE));

        MapPicker picker = MapPicker.add(shared, form, 0);
        TextInput nameInput = addField(form, texts.get(GameText.CREATE_ROOM_NAME), 0, new TextInput(MAXIMUM_NAME_LENGTH));
        TextInput passwordInput = addField(form, texts.get(GameText.CREATE_ROOM_PASSWORD), 1, new TextInput(PasswordPopupUtils.MAXIMUM_LENGTH));
        ComboBox observerBox = addField(form, texts.get(GameText.CREATE_ROOM_OBSERVERS), 2, new ComboBox());

        form.addSpace(MapPicker.HEIGHT + 2 * MenuForm.ROW_GAP);

        List<Button> buttons = form.addButtons(texts.get(GameText.CREATE_ROOM_CREATE), texts.get(GameText.CREATE_ROOM_CANCEL));
        Button create = buttons.getFirst();
        Button cancel = buttons.getLast();
        UiLayer popup = form.build();
        LayerController controller = popup.getController();

        nameInput.setText(roomName);
        observerBox.setEntries(observerCounts);
        observerBox.setSelection(DEFAULT_OBSERVERS);
        create.setDefault(true);
        cancel.setCancel(true);

        shared.getSounds().bind(controller);

        Runnable accept = () -> {
            String typed = nameInput.getText().strip();
            MapReference map = picker.findChosen();

            if (map != null) {
                layers.remove(popup);
                receiver.create(typed.isEmpty() ? roomName : typed, passwordInput.getText(), map, Math.max(observerBox.getSelection(), 0));
            }
        };

        picker.bind(controller, accept);
        controller.bind(create).onActivated(button -> accept.run());
        controller.bind(cancel).onActivated(button -> layers.remove(popup));

        layers.push(popup);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);
    }

    private static <W extends Widget> @NotNull W addField(@NotNull MenuForm form, @NotNull String caption, int row, @NotNull W widget) {
        int top = row * FIELD_STEP;

        form.addWidget(new Heading(caption, Heading.Level.CAPTION), FIELDS_LEFT, top, FIELDS_WIDTH, MenuForm.ROW_HEIGHT);

        return form.addWidget(widget, FIELDS_LEFT, top + MenuForm.ROW_HEIGHT, FIELDS_WIDTH, MenuForm.ROW_HEIGHT);
    }

    private CreateRoomPopupUtils() {
    }
}
