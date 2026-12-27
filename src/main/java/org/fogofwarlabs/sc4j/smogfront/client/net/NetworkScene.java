package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSessionFactory;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuPage;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuSkin;
import org.fogofwarlabs.sc4j.smogfront.client.menu.PageScene;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.jetbrains.annotations.NotNull;

/**
 * Asks which network a multiplayer game runs on, as two large cards: Beacon.Link, which opens its lobby ({@link LinkLobbyScene}), and the local
 * network, which opens the list of its rooms ({@link LanRoomsScene}). In a run without Beacon.Link its card says so and cannot be chosen. Back
 * returns to the title.
 */
public final class NetworkScene extends PageScene {
    private static final @NotNull String NAME = "network";

    private static final @NotNull ResourceKey LINK_PICTURE = ResourceKey.of("ui/network-link");
    private static final @NotNull ResourceKey LOCAL_PICTURE = ResourceKey.of("ui/network-local");

    private static final int CARD_GAP = 24;
    private static final int CARD_INSET = 34;
    private static final int CARD_WIDTH = (MenuPage.INNER_WIDTH - CARD_GAP) / 2;
    private static final int CARD_TOP = MenuPage.TOP + CARD_INSET;
    private static final int CARD_HEIGHT = MenuPage.INNER_HEIGHT - 2 * CARD_INSET;

    private final @NotNull ClientScene title;
    private final @NotNull RoomSessionFactory factory;

    /**
     * Creates a {@link NetworkScene} instance that is not open.
     *
     * @param shared  the shared services of the game's scenes
     * @param title   the scene Back returns to and a game returns to
     * @param factory the factory of the rooms this machine hosts and joins
     */
    public NetworkScene(@NotNull SmogfrontClient shared, @NotNull ClientScene title, @NotNull RoomSessionFactory factory) {
        super(shared);

        this.title   = title;
        this.factory = factory;
    }


    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu; called each time the scene opens and when the
     * scale or the language changes.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        GameTexts texts = shared.getTexts();
        MenuSkin skin = shared.getMenuSkin();
        boolean offered = shared.getClient().getRun().getServices().findBeaconLink() != null;
        MenuPage page = new MenuPage(NAME, this.getTheme(), texts.get(GameText.MULTIPLAYER_TITLE));
        Button link = page.add(new ChoiceCard(skin, LINK_PICTURE, LinkRoomSource.TITLE,
                                              texts.get(offered ? GameText.MULTIPLAYER_LINK_HINT : GameText.NETWORK_LINK_OFF)),
                               MenuPage.LEFT, CARD_TOP, CARD_WIDTH, CARD_HEIGHT);
        Button local = page.add(new ChoiceCard(skin, LOCAL_PICTURE, texts.get(GameText.NETWORK_LOCAL), texts.get(GameText.MULTIPLAYER_LOCAL_HINT)),
                                MenuPage.LEFT + CARD_WIDTH + CARD_GAP, CARD_TOP, CARD_WIDTH, CARD_HEIGHT);
        Button back = page.addBack(texts.get(GameText.MULTIPLAYER_BACK));
        UiLayer menu = page.build();
        LayerController controller = menu.getController();

        link.setEnabled(offered);

        controller.bind(link).onActivated(button -> this.show(new LinkLobbyScene(shared, this.title, this, this.factory)));
        controller.bind(local).onActivated(button -> this.show(new LanRoomsScene(shared, this.title, this, this.factory)));
        controller.bind(back).onActivated(button -> this.show(this.title));

        return menu;
    }

    private void show(@NotNull ClientScene scene) {
        this.getShared().getClient().getScenes().replace(scene);
    }
}
