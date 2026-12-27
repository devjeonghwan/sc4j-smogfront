package org.fogofwarlabs.sc4j.smogfront.client.run;

import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.scene.LoadingService;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.smogfront.client.GameScene;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.*;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Shows the game that is about to start over the darkened backdrop: the map's name, a large plan of the map with the starts in the colours of
 * the sides, the card of each side with its faction's portrait, its name and its colour, a tip about the game and a bar that shows how much of the
 * game is loaded. Once the screen has been drawn, the game's scene is prepared behind it ({@link GameScene#prepare}); when it is, the
 * screen changes to it. A game that cannot be opened leaves the screen with a message, after which the title shows.
 * <p>
 * A room on a network keeps carrying out its network while the screen shows, so that no member of the room times out.
 */
public final class LoadingScene extends MenuScene {
    private static final @NotNull Logger LOGGER = Logger.of(LoadingScene.class);

    private static final @NotNull String NAME = "loading";
    private static final @NotNull List<@NotNull GameText> TIPS = List.of(GameText.LOADING_TIP_SMOG, GameText.LOADING_TIP_SOURCES,
                                                                         GameText.LOADING_TIP_WRECKS, GameText.LOADING_TIP_RESOURCES);

    /**
     * The time a frame loads, in nanoseconds.
     */
    private static final long LOADING_TIME = 12_000_000;

    private static final int SHOWN_WIDTH = 1180;
    private static final int TOP = 70;
    private static final int TITLE_GAP = 8;
    private static final int PLAN_SIZE = 380;
    private static final int PLAN_TOP = 160;
    private static final int CARDS_LEFT = 440;
    private static final int CARD_GAP = 16;
    private static final int CARDS_HEIGHT = 380;
    private static final int ROW_CARDS = 4;
    private static final int CHIP_SIZE = 14;
    private static final int CHIP_INSET = 10;
    private static final int TIP_TOP = 600;
    private static final int BAR_TOP = 640;
    private static final int BAR_WIDTH = 560;
    private static final int BAR_HEIGHT = 4;
    private static final int BAR_GLOW_SIZE = 16;
    private static final int SHADOW = 2;

    private static final float SHADE = 0.6f;
    private static final float BAR_GLOW = 0.6f;
    private static final float HALF = 0.5f;

    /**
     * Holds a side as the loading screen shows it.
     */
    public static final class Entrant {
        private final @NotNull String name;
        private final @Nullable Faction faction;
        private final int color;

        /**
         * Creates an {@link Entrant} instance.
         *
         * @param name    the name of the side's player
         * @param faction the faction of the side, or {@code null} if it is not known yet
         * @param color   the packed {@code 0xRRGGBBAA} colour of the side
         */
        public Entrant(@NotNull String name, @Nullable Faction faction, int color) {
            this.name    = name;
            this.faction = faction;
            this.color   = color;
        }

        /**
         * @return the name of the side's player
         */
        public @NotNull String getName() {
            return this.name;
        }

        /**
         * @return the faction of the side, or {@code null} if it is not known yet
         */
        public @Nullable Faction getFaction() {
            return this.faction;
        }

        /**
         * @return the packed {@code 0xRRGGBBAA} colour of the side
         */
        public int getColor() {
            return this.color;
        }
    }


    private final @NotNull GameScene next;
    private final @NotNull MapModel map;
    private final @NotNull List<@NotNull Entrant> entrants;
    private final @NotNull List<@NotNull Integer> startColors;
    private final @Nullable RoomSession<?> room;

    private final @NotNull String tip;
    private final @NotNull LoadingService loading;

    private @Nullable MapPreview preview;
    private boolean drawn;
    private boolean prepared;
    private boolean leaving;
    private boolean failed;

    /**
     * Creates a {@link LoadingScene} instance that is not open.
     *
     * @param shared      the shared services of the game's scenes
     * @param next        the game's scene, which the screen changes to
     * @param map         the map of the game
     * @param entrants    the sides of the game
     * @param startColors the packed {@code 0xRRGGBBAA} colour of the side at each start of the map in the map's order, {@code 0} for none
     * @param room        the room on a network whose game starts, or {@code null} for a game on this machine
     */
    public LoadingScene(@NotNull SmogfrontClient shared, @NotNull GameScene next, @NotNull MapModel map, @NotNull List<@NotNull Entrant> entrants,
                        @NotNull List<@NotNull Integer> startColors, @Nullable RoomSession<?> room) {
        super(shared);

        this.next        = next;
        this.map         = map;
        this.entrants    = List.copyOf(entrants);
        this.startColors = List.copyOf(startColors);
        this.room        = room;

        this.tip     = shared.getTexts().get(TIPS.get(Math.floorMod(shared.getClient().getTime(), TIPS.size())));
        this.loading = new LoadingService();

        this.preview  = null;
        this.drawn    = false;
        this.prepared = false;
        this.leaving  = false;
        this.failed   = false;
    }


    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu; called each time the scene opens and when the
     * scale changes.
     * <p>
     * The loading screen has no widgets: its layer is empty.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        return new MenuForm(NAME, this.getTheme(), false, false, SHOWN_WIDTH, 0).build();
    }

    /**
     * Returns how much the backdrop behind the menu is darkened.
     *
     * @return the shade, {@code 0} (not at all) to {@code 1}
     */
    @Override
    protected float getShade() {
        return SHADE;
    }

    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Creates the empty layer and lays out the plan of the map.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        super.open(context);

        this.preview  = new MapPreview(this.map, this.getShared().getMenuSkin().findGroundColors(MapDetailsUtils.getTileset(this.map)));
        this.drawn    = false;
        this.prepared = false;
        this.leaving  = false;
        this.failed   = false;
    }

    /**
     * Updates the scene at the supplied time.
     * <p>
     * Carries out the network of a room, loads the game after the screen was first drawn and changes to its scene once it is loaded. If that
     * scene does not open, shows a message that leads back to the title.
     *
     * @param time the client time in milliseconds
     */
    @Override
    public void update(long time) {
        RoomSession<?> network = this.room;

        super.update(time);

        if (this.leaving) {
            this.showFailure();

            return;
        }

        if (network != null) {
            try {
                network.poll();
            } catch (IOException | UncheckedIOException exception) {
                LOGGER.warning("ROOM FAILED WHILE LOADING: {0}", exception.getMessage());
            }
        }

        if (!this.drawn) {
            return;
        }

        if (!this.prepared) {
            this.prepared = true;

            this.next.prepare(this.loading);
        }

        this.loading.advance(LOADING_TIME);

        if (!this.loading.isLoading()) {
            this.leaving = true;

            this.getShared().getClient().getScenes().replace(this.next);
        }
    }

    /**
     * Shows once that the game cannot be opened; closing the message changes to the title.
     */
    private void showFailure() {
        SmogfrontClient shared = this.getShared();

        if (this.failed) {
            return;
        }

        this.failed = true;

        MessagePopupUtils.show(shared, shared.getTexts().get(GameText.LOADING_FAILED),
                               () -> shared.getClient().getScenes().replace(this.next.getTitle()));
    }

    /**
     * Draws what shows between the backdrop and the placed layer of the menu.
     * <p>
     * Draws the map's name, its plan and details, the cards of the sides, the tip and the bar.
     *
     * @param surface the surface
     * @param menu    the placed layer of the menu
     * @throws IOException if a picture cannot be read
     */
    @Override
    protected void drawUnder(@NotNull Canvas surface, @NotNull UiLayer menu) throws IOException {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        GameTexts texts = this.getShared().getTexts();
        Font display = skin.getDisplayFont(scale);
        Font heading = skin.getHeadingFont(scale);
        Font body = skin.getBodyFont(scale);

        float left = (surface.getWidth() - scale.of(SHOWN_WIDTH)) * HALF;
        float top = (surface.getHeight() - scale.of(InterfaceScale.BASE_HEIGHT)) * HALF;
        float center = surface.getWidth() * HALF;
        float shadow = scale.of(SHADOW);
        float barWidth = scale.of(BAR_WIDTH);
        float filled = this.prepared ? this.loading.getQueueProgress() : 0;
        float titleTop = top + scale.of(TOP) - heading.getLineHeight() - scale.of(TITLE_GAP);

        DrawUtils.drawCentered(surface, heading, texts.get(GameText.LOADING_TITLE), center, titleTop, shadow, PaletteUtils.AMBER);
        DrawUtils.drawCentered(surface, display, texts.getMapName(this.map.getName()), center, top + scale.of(TOP), shadow, PaletteUtils.TEXT);

        this.drawPlan(surface, skin, scale, left, top + scale.of(PLAN_TOP));
        this.drawCards(surface, skin, scale, left + scale.of(CARDS_LEFT), top + scale.of(PLAN_TOP), left + scale.of(SHOWN_WIDTH));

        DrawUtils.drawCentered(surface, body, this.tip, center, top + scale.of(TIP_TOP), 1, PaletteUtils.TEXT_SECONDARY);
        surface.fillRectangle(center - barWidth * HALF, top + scale.of(BAR_TOP), barWidth, scale.of(BAR_HEIGHT), PaletteUtils.FIELD);
        surface.fillRectangle(center - barWidth * HALF, top + scale.of(BAR_TOP), barWidth * filled, scale.of(BAR_HEIGHT), PaletteUtils.AMBER);
        skin.drawGlow(surface, center - barWidth * HALF + barWidth * filled, top + scale.of(BAR_TOP + BAR_HEIGHT * HALF), scale.of(BAR_GLOW_SIZE),
                      scale.of(BAR_GLOW_SIZE), PaletteUtils.withAlpha(PaletteUtils.AMBER_BRIGHT, BAR_GLOW));

        this.drawn = true;
    }

    private void drawPlan(@NotNull Canvas surface, @NotNull MenuSkin skin, @NotNull InterfaceScale scale, float left, float top) {
        MapPreview plan = this.preview;
        float size = scale.of(PLAN_SIZE);

        if (plan == null) {
            return;
        }

        skin.drawPanel(surface, scale, left - scale.of(MenuForm.ROW_GAP), top - scale.of(MenuForm.ROW_GAP), size + scale.of(2 * MenuForm.ROW_GAP),
                       size + scale.of(2 * MenuForm.ROW_GAP));
        surface.fillRectangle(left, top, size, size, PaletteUtils.INK);
        plan.draw(surface, skin.getTextures(), left, top, size, this.startColors, List.of(), skin.getBodyFont(scale));
    }

    private void drawCards(@NotNull Canvas surface, @NotNull MenuSkin skin, @NotNull InterfaceScale scale, float left, float top, float right) throws IOException {
        GameTexts texts = this.getShared().getTexts();
        int count = this.entrants.size();
        int columns = Math.max(1, Math.min(count, ROW_CARDS));
        int rows = (count + columns - 1) / columns;
        float gap = scale.of(CARD_GAP);
        float cardWidth = (right - left - gap * (columns - 1)) / columns;
        float cardHeight = (scale.of(CARDS_HEIGHT) - gap * (rows - 1)) / Math.max(rows, 1);
        float chip = scale.of(CHIP_SIZE);
        float inset = scale.of(CHIP_INSET);

        for (int index = 0; index < count; index++) {
            Entrant entrant = this.entrants.get(index);
            Faction faction = entrant.getFaction();
            float x = left + index % columns * (cardWidth + gap);
            float y = top + (float) (index / columns) * (cardHeight + gap);
            String factionName = faction != null ? texts.getName(faction) : texts.get(GameText.LOADING_RANDOM);

            skin.drawCard(surface, scale, faction, x, y, cardWidth, cardHeight, entrant.getName(), factionName);
            surface.fillRectangle(x + cardWidth - inset - chip - 1, y + inset - 1, chip + 2, chip + 2, PaletteUtils.INK);
            surface.fillRectangle(x + cardWidth - inset - chip, y + inset, chip, chip, entrant.getColor());
        }
    }

    /**
     * Closes the scene and releases what it holds. A switcher closes a scene it opened when the scene is left or the switcher closes, and the
     * retained scene only when the switcher closes, also if it never opened it. It closes no other scene it never opened.
     * <p>
     * Stops the loading and drops the empty layer and the plan of the map.
     */
    @Override
    public void close() {
        MapPreview plan = this.preview;

        super.close();

        this.loading.cancel();

        if (plan != null) {
            plan.close();
        }

        this.preview = null;
    }
}
