package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows a short message or question of the game as a popup on a panel over the client's current scene, at the scale of the menus: one line
 * of text over one button that closes it ({@link #show}), or over two buttons of which the first confirms ({@link #ask}).
 */
public final class MessagePopupUtils {
    private static final @NotNull String NAME = "message";

    private static final int WIDTH = 560;

    /**
     * Shows a message over the client's current scene until its button is pressed.
     *
     * @param shared the shared services of the game's scenes
     * @param text   the message
     * @param closed what runs after the button closed the popup, or {@code null} for nothing
     * @return the open popup's layer
     */
    public static @NotNull UiLayer show(@NotNull SmogfrontClient shared, @NotNull String text, @Nullable Runnable closed) {
        UiLayerStack layers = shared.getClient().getLayers();
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH);

        form.addSpace(MenuForm.ROW_GAP);
        form.addText(text, TextAlignment.CENTER);
        form.addSpace(MenuForm.ROW_GAP);

        Button accept = form.addButton(shared.getTexts().get(GameText.POPUP_OK));
        UiLayer popup = form.build();
        LayerController controller = popup.getController();

        accept.setDefault(true);
        accept.setCancel(true);

        shared.getSounds().bind(controller);

        controller.bind(accept).onActivated(button -> {
            layers.remove(popup);

            if (closed != null) {
                closed.run();
            }
        });

        layers.push(popup);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);

        return popup;
    }

    /**
     * Asks a question over the client's current scene until one of its two buttons is pressed.
     *
     * @param shared      the shared services of the game's scenes
     * @param text        the question
     * @param confirmText the text of the button that confirms
     * @param cancelText  the text of the button that only closes the popup, the default and the cancel button
     * @param confirmed   what runs after the confirming button closed the popup
     * @return the open popup's layer
     */
    public static @NotNull UiLayer ask(@NotNull SmogfrontClient shared, @NotNull String text,
                                       @NotNull String confirmText, @NotNull String cancelText, @NotNull Runnable confirmed) {
        UiLayerStack layers = shared.getClient().getLayers();
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH);

        form.addSpace(MenuForm.ROW_GAP);
        form.addText(text, TextAlignment.CENTER);
        form.addSpace(MenuForm.ROW_GAP);

        List<Button> buttons = form.addButtons(confirmText, cancelText);
        Button confirm = buttons.getFirst();
        Button cancel = buttons.getLast();
        UiLayer popup = form.build();
        LayerController controller = popup.getController();

        cancel.setDefault(true);
        cancel.setCancel(true);

        shared.getSounds().bind(controller);

        controller.bind(confirm).onActivated(button -> {
            layers.remove(popup);
            confirmed.run();
        });
        controller.bind(cancel).onActivated(button -> layers.remove(popup));

        layers.push(popup);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);

        return popup;
    }

    private MessagePopupUtils() {
    }
}
