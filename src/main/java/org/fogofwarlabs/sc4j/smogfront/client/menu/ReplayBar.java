package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.game.GameTimeUtils;
import org.fogofwarlabs.sc4j.engine.game.TickRate;
import org.fogofwarlabs.sc4j.engine.session.ReplayPlayer;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.run.ReplayRun;
import org.fogofwarlabs.sc4j.smogfront.client.run.Seat;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the controls of a playback as a bar at the top centre of the game's screen in the look of the menus at the interface scale of the
 * window ({@link InterfaceScale}): a button that pauses and resumes, the choice of the speed ({@link ReplayRun#SPEEDS}), the choice of the
 * view, and the game time of the playback over the game time of its end.
 * <p>
 * The view is everything, without fog, or the sight of one side: the screen then shows the game through the eyes of that side's player
 * ({@link GameView#setViewedPlayer}). The resources at the top are those of the chosen side, with everything those of every side.
 */
public final class ReplayBar implements AutoCloseable {
    private static final @NotNull String NAME = "replay";

    private static final @NotNull String SPEED_PREFIX = "x";
    private static final @NotNull String TIME_SEPARATOR = " / ";

    private static final float PADDING = 8;
    private static final float GAP = 8;
    private static final float ROW_HEIGHT = 30;
    private static final float PAUSE_WIDTH = 96;
    private static final float SPEED_WIDTH = 72;
    private static final float VIEW_WIDTH = 190;
    private static final float TIME_WIDTH = 190;
    private static final float TOP_GAP = 6;

    private static final float HALF = 0.5f;

    /**
     * Holds the widgets of the bar and takes the pointer only, so that the keys reach the game's screen and its menu.
     */
    private static final class BarLayer extends UiLayer {
        private BarLayer(@NotNull Theme theme) {
            super(NAME, theme, false);
        }

        /**
         * Takes a key through the layer's key routing: the focused widget first, then Tab, Enter and Escape.
         * <p>
         * The bar takes no key.
         *
         * @param key the key
         * @return {@code true} if the layer used the key, {@code false} otherwise
         */
        @Override
        public boolean handleKey(@NotNull UiKey key) {
            return false;
        }

        /**
         * Takes a typed character through the layer's key routing: the focused widget first, else the first shown, enabled widget whose hotkey
         * the character stands for ({@link TextWidget#findHotkey}) activates.
         * <p>
         * The bar takes no character.
         *
         * @param codePoint the character
         * @return {@code true} if the layer used the character, {@code false} otherwise
         */
        @Override
        public boolean handleCharacter(int codePoint) {
            return false;
        }
    }


    private final @NotNull SmogfrontClient shared;

    private final @NotNull ReplayPlayer player;
    private final @NotNull GameView view;
    private final @NotNull List<@NotNull Seat> seats;

    private final @NotNull UiLayer layer;
    private final @NotNull Panel panel;
    private final @NotNull Button pauseButton;
    private final @NotNull ComboBox speedBox;
    private final @NotNull ComboBox viewBox;
    private final @NotNull Label timeLabel;

    private @NotNull InterfaceScale scale;

    /**
     * Creates a {@link ReplayBar} instance on the client's layers, with the view on everything.
     *
     * @param shared the shared services of the game's scenes
     * @param player the replay player of the playback
     * @param view   the view of the game, whose viewed player the bar chooses
     * @param seats  the playing sides of the game
     */
    public ReplayBar(@NotNull SmogfrontClient shared, @NotNull ReplayPlayer player, @NotNull GameView view, @NotNull List<@NotNull Seat> seats) {
        List<String> speeds = new ArrayList<>();

        this.shared = shared;

        this.player = player;
        this.view   = view;
        this.seats  = List.copyOf(seats);

        this.layer       = new BarLayer(shared.getMenuSkin().getTheme());
        this.panel       = new Panel();
        this.pauseButton = new Button(shared.getTexts().get(GameText.REPLAY_PAUSE));
        this.speedBox    = new ComboBox();
        this.viewBox     = new ComboBox();
        this.timeLabel   = new Label("");

        this.scale = InterfaceScale.ONE;

        for (int speed : ReplayRun.SPEEDS) {
            speeds.add(SPEED_PREFIX + speed);
        }

        this.speedBox.setEntries(speeds);
        this.speedBox.setSelection(Math.max(ReplayRun.SPEEDS.indexOf(player.getPacer().getSpeed()), 0));
        this.showViews();
        this.viewBox.setSelection(0);

        this.pauseButton.setTextAlignment(TextAlignment.CENTER);
        this.timeLabel.setTextAlignment(TextAlignment.CENTER);

        this.panel.add(this.pauseButton);
        this.panel.add(this.speedBox);
        this.panel.add(this.viewBox);
        this.panel.add(this.timeLabel);

        this.layer.setPlacement(UiLayer.Placement.FIXED);
        this.layer.add(this.panel);
        this.layOut();

        LayerController controller = this.layer.getController();

        shared.getSounds().bind(controller);

        controller.bind(this.pauseButton).onActivated(button -> player.setPaused(!player.isPaused()));
        controller.bind(this.speedBox).onChanged(box -> player.getPacer().setSpeed(ReplayRun.SPEEDS.get(Math.max(box.getSelection(), 0))));
        controller.bind(this.viewBox).onChanged(box -> this.showView(box.getSelection()));

        this.showView(0);

        shared.getClient().getLayers().push(this.layer);
    }

    /**
     * @return the bottom of the bar on the surface
     */
    public float getBottom() {
        return this.layer.getY() + this.layer.getHeight();
    }


    /**
     * Lays the bar out at its interface scale.
     */
    private void layOut() {
        InterfaceScale shown = this.scale;
        float padding = shown.of(PADDING);
        float gap = shown.of(GAP);
        float rowHeight = shown.of(ROW_HEIGHT);
        float speedLeft = padding + shown.of(PAUSE_WIDTH) + gap;
        float viewLeft = speedLeft + shown.of(SPEED_WIDTH) + gap;
        float timeLeft = viewLeft + shown.of(VIEW_WIDTH) + gap;
        float width = timeLeft + shown.of(TIME_WIDTH) + padding;
        float height = 2 * padding + rowHeight;

        this.pauseButton.setBounds(padding, padding, shown.of(PAUSE_WIDTH), rowHeight);
        this.speedBox.setBounds(speedLeft, padding, shown.of(SPEED_WIDTH), rowHeight);
        this.viewBox.setBounds(viewLeft, padding, shown.of(VIEW_WIDTH), rowHeight);
        this.timeLabel.setBounds(timeLeft, padding, shown.of(TIME_WIDTH), rowHeight);

        this.panel.setBounds(0, 0, width, height);
        this.layer.setBounds(0, 0, width, height);
    }

    /**
     * Shows the choices of the view, everything and each side by its name, in the current language; the chosen one stays chosen.
     */
    public void showViews() {
        int selection = this.viewBox.getSelection();
        List<String> views = new ArrayList<>();

        views.add(this.shared.getTexts().get(GameText.REPLAY_EVERYTHING));

        for (Seat seat : this.seats) {
            views.add(seat.getName());
        }

        this.viewBox.setEntries(views);
        this.viewBox.setSelection(selection);
    }

    /**
     * Shows the game through a choice of the view: {@code 0} is everything, a higher choice the sight of the side before it in the list.
     */
    private void showView(int choice) {
        Seat seat = choice > 0 && choice <= this.seats.size() ? this.seats.get(choice - 1) : null;

        this.view.setViewedPlayer(seat != null ? seat.getPlayer() : null);
    }

    /**
     * Updates the bar before a frame: the text of the pause button, the game time, the look and the layout of the surface's interface scale
     * and its place at the top centre of the surface.
     *
     * @param surface the surface the game's screen draws on
     */
    public void update(@NotNull Canvas surface) {
        TickRate tickRate = this.player.getSimulation().getGame().getClock().getTickRate();
        String time = GameTimeUtils.format(this.player.getTick(), tickRate) + TIME_SEPARATOR +
                      GameTimeUtils.format(this.player.getEndTick(), tickRate);
        GameTexts texts = this.shared.getTexts();

        this.pauseButton.setText(texts.get(this.player.isPaused() ? GameText.REPLAY_PLAY : GameText.REPLAY_PAUSE));
        this.pauseButton.setEnabled(!this.player.isFinished());
        this.timeLabel.setText(this.player.isFinished() ? texts.format(GameText.REPLAY_ENDED, time) : time);

        InterfaceScale shown = InterfaceScale.of(surface.getWidth(), surface.getHeight());

        if (!shown.equals(this.scale)) {
            this.scale = shown;

            this.layer.setTheme(this.shared.getMenuSkin().getTheme(shown));
            this.layOut();
        }

        this.layer.setPosition((surface.getWidth() - this.layer.getWidth()) * HALF, shown.of(TOP_GAP));
    }


    /**
     * Disposes resources.
     * <p>
     * Takes the bar off the client's layers.
     */
    @Override
    public void close() {
        this.shared.getClient().getLayers().remove(this.layer);
    }
}
