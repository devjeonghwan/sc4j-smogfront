package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuForm;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;

/**
 * Asks for the password of a room, as a popup over the list of the rooms. Join hands the typed password to the receiver; Cancel only closes the
 * popup.
 */
public final class PasswordPopupUtils {
    /**
     * The most characters of a password.
     */
    public static final int MAXIMUM_LENGTH = 24;

    private static final @NotNull String NAME = "room-password";

    private static final int WIDTH = 480;

    /**
     * Opens the popup over the client's current scene.
     *
     * @param shared   the shared services of the game's scenes
     * @param roomName the name of the room
     * @param receiver receives the typed password when Join is pressed
     */
    public static void open(@NotNull SmogfrontClient shared, @NotNull String roomName, @NotNull Consumer<@NotNull String> receiver) {
        UiLayerStack layers = shared.getClient().getLayers();
        GameTexts texts = shared.getTexts();
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH);

        form.addTitle(texts.get(GameText.CREATE_ROOM_PASSWORD));
        form.addText(roomName, TextAlignment.CENTER);

        TextInput input = form.addField(texts.get(GameText.CREATE_ROOM_PASSWORD), new TextInput(MAXIMUM_LENGTH));

        form.addSpace(MenuForm.ROW_GAP);

        List<Button> buttons = form.addButtons(texts.get(GameText.MULTIPLAYER_JOIN), texts.get(GameText.CREATE_ROOM_CANCEL));
        Button join = buttons.getFirst();
        Button cancel = buttons.getLast();
        UiLayer popup = form.build();
        LayerController controller = popup.getController();

        join.setDefault(true);
        cancel.setCancel(true);

        shared.getSounds().bind(controller);

        controller.bind(join).onActivated(button -> {
            layers.remove(popup);
            receiver.accept(input.getText());
        });
        controller.bind(cancel).onActivated(button -> layers.remove(popup));

        layers.push(popup);
        popup.setFocused(input);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);
    }

    private PasswordPopupUtils() {
    }
}
