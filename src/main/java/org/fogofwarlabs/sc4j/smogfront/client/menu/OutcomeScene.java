package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.TextAlignment;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the outcome of an ended game for the person at this machine on a panel over the living backdrop.
 * <p>
 * A banner at the top carries the portrait of the person's faction and the outcome in large letters: Victory in the faction's accent, Defeat or Draw
 * muted, Game over for an observer and a game that ended without an outcome, with the game time, the mark of a person knocked out while the team
 * played on, the line that says why a game ended without an outcome and the mark of a game with cheats. Under it three tabs show the counts of every
 * side: Units (made and lost), Structures (built and lost) and Resources (gathered and spent of each kind), each side on a band in its faction's
 * accent with its colour and its team's outcome, and a timeline graph of the side's units, structures or gathered resources in its colour
 * ({@link GameStatistics}). The buttons at the bottom are the choices of what follows the game ({@link GameExit}). The scene plays the victory or the
 * defeat sound when it opens.
 */
public final class OutcomeScene extends MenuScene {
    private static final @NotNull String NAME = "outcome";
    private static final @NotNull String SEPARATOR = "  /  ";
    private static final @NotNull String RESULT_SEPARATOR = ", ";
    private static final @NotNull String START_TIME = "0:00";

    private static final @NotNull List<@NotNull GameText> TABS = List.of(GameText.OUTCOME_UNITS, GameText.OUTCOME_STRUCTURES,
                                                                         GameText.OUTCOME_RESOURCES);
    private static final @NotNull List<@NotNull GameText> UNIT_COLUMNS = List.of(GameText.OUTCOME_MADE, GameText.OUTCOME_LOST);
    private static final @NotNull List<@NotNull GameText> STRUCTURE_COLUMNS = List.of(GameText.OUTCOME_BUILT, GameText.OUTCOME_LOST);
    private static final int UNITS_TAB = 0;
    private static final int STRUCTURES_TAB = 1;

    private static final int WIDTH = 1100;
    private static final int BANNER_HEIGHT = 150;
    private static final int PORTRAIT_WIDTH = 230;
    private static final int PORTRAIT_HEIGHT = 345;
    private static final int TITLE_LEFT = 260;
    private static final int TITLE_TOP = 34;
    private static final int TAB_WIDTH = 150;
    private static final int TABLE_HEIGHT = 170;
    private static final int TABLE_ROW = 30;
    private static final int TABLE_STEP = 34;
    private static final int NAME_WIDTH = 480;
    private static final int FACTION_LEFT = 190;
    private static final int RESULT_LEFT = 320;
    private static final int GRAPH_HEIGHT = 150;
    private static final int GRAPH_PADDING = 10;
    private static final int GRAPH_LINES = 4;
    private static final int CHIP_SIZE = 12;
    private static final int BUTTON_WIDTH = 200;
    private static final int TEXT_INSET = 14;
    private static final int SHADOW = 2;

    private static final float PORTRAIT_SHIFT = 0.2f;
    private static final float BANNER_ALPHA = 0.85f;
    private static final float BANNER_GLOW = 0.25f;
    private static final float GRID_ALPHA = 0.35f;
    private static final float LINE_WIDTH = 2;
    private static final float HALF = 0.5f;

    /**
     * One side as the outcome screen shows it.
     */
    public static final class Side {
        private final @NotNull String name;
        private final @Nullable Faction faction;
        private final int color;
        private final @NotNull PlayerOutcome outcome;
        private final boolean knockedOut;
        private final GameStatistics.@NotNull PlayerCounts counts;

        /**
         * Creates a {@link Side} instance.
         *
         * @param name       the name of the side's player
         * @param faction    the faction of the side, or {@code null} for none
         * @param color      the packed {@code 0xRRGGBBAA} colour of the side
         * @param outcome    the outcome of the side's team, {@link PlayerOutcome#PLAYING} for none
         * @param knockedOut whether the side lost all its buildings while its team played on
         * @param counts     the counts of the side
         */
        public Side(@NotNull String name, @Nullable Faction faction, int color,
                    @NotNull PlayerOutcome outcome, boolean knockedOut, GameStatistics.@NotNull PlayerCounts counts) {
            this.name       = name;
            this.faction    = faction;
            this.color      = color;
            this.outcome    = outcome;
            this.knockedOut = knockedOut;
            this.counts     = counts;
        }
    }


    private final @NotNull List<GameExit.@NotNull Choice> choices;

    private final @Nullable PlayerOutcome outcome;
    private final boolean knockedOut;
    private final @Nullable Faction faction;
    private final @Nullable String notice;
    private final @NotNull String gameTime;
    private final boolean cheated;

    private final @NotNull List<@NotNull Side> sides;
    private final @NotNull List<@NotNull String> resourceNames;

    private final @NotNull List<@NotNull Button> tabs;
    private int tab;
    private int bodyTop;

    /**
     * Creates an {@link OutcomeScene} instance that is not open.
     *
     * @param shared        the shared services of the game's scenes
     * @param choices       the choices of what follows, from left to right ({@link GameExit#getChoices})
     * @param outcome       the outcome of the team of the person at this machine, or {@code null} for none
     * @param knockedOut    whether the person lost all its buildings while its team played on
     * @param faction       the faction of the person at this machine, or {@code null} for an observer
     * @param notice        the line that says why the game ended without an outcome, or {@code null} for none
     * @param gameTime      the game time of the ended game as text
     * @param cheated       whether a cheat ran in the game
     * @param sides         the sides of the game
     * @param resourceNames the names of the counted resource kinds in the order of the counts
     */
    public OutcomeScene(@NotNull SmogfrontClient shared, @NotNull List<GameExit.@NotNull Choice> choices,
                        @Nullable PlayerOutcome outcome, boolean knockedOut, @Nullable Faction faction,
                        @Nullable String notice, @NotNull String gameTime, boolean cheated,
                        @NotNull List<@NotNull Side> sides, @NotNull List<@NotNull String> resourceNames) {
        super(shared);

        this.choices = List.copyOf(choices);

        this.outcome    = outcome;
        this.knockedOut = knockedOut;
        this.faction    = faction;
        this.notice     = notice;
        this.gameTime   = gameTime;
        this.cheated    = cheated;

        this.sides         = List.copyOf(sides);
        this.resourceNames = List.copyOf(resourceNames);

        this.tabs    = new ArrayList<>();
        this.tab     = UNITS_TAB;
        this.bodyTop = 0;
    }


    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu; called each time the scene opens and when the
     * scale or the language changes.
     * <p>
     * The outcome has the space of its banner, the tabs, the space of the table and the graph, and a button for each choice of what follows, the
     * last one the default and the first one the cancel button.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        GameTexts texts = shared.getTexts();
        MenuForm form = new MenuForm(NAME, this.getTheme(), false, false, WIDTH, MenuForm.MARGIN);
        int inner = form.getInnerWidth();

        form.addSpace(BANNER_HEIGHT + MenuForm.ROW_GAP);
        this.tabs.clear();

        for (int index = 0; index < TABS.size(); index++) {
            Button button = form.addWidget(new Button(texts.get(TABS.get(index))), index * TAB_WIDTH, TAB_WIDTH, MenuForm.SMALL_HEIGHT);

            button.setStyleKey(InterfaceThemeUtils.TAB);
            button.setTextAlignment(TextAlignment.CENTER);
            button.setSelected(index == this.tab);

            this.tabs.add(button);
        }

        form.addSpace(MenuForm.SMALL_HEIGHT + MenuForm.ROW_GAP);

        this.bodyTop = form.getTop();

        form.addSpace(TABLE_HEIGHT + GRAPH_HEIGHT + MenuForm.ROW_GAP);

        List<Button> buttons = new ArrayList<>();

        for (int index = 0; index < this.choices.size(); index++) {
            int left = inner - BUTTON_WIDTH - (this.choices.size() - 1 - index) * (BUTTON_WIDTH + MenuForm.ROW_GAP);

            buttons.add(form.addWidget(new Button(texts.get(this.choices.get(index).getText())), left, BUTTON_WIDTH, MenuForm.BUTTON_HEIGHT));
        }

        form.addSpace(MenuForm.BUTTON_HEIGHT + MenuForm.ROW_GAP);

        UiLayer menu = form.build();

        buttons.getLast().setDefault(true);
        buttons.getFirst().setCancel(true);

        for (int index = 0; index < buttons.size(); index++) {
            GameExit.Choice choice = this.choices.get(index);

            buttons.get(index).setTextAlignment(TextAlignment.CENTER);
            menu.getController().bind(buttons.get(index)).onActivated(button -> choice.run());
        }

        for (int index = 0; index < this.tabs.size(); index++) {
            int shown = index;

            menu.getController().bind(this.tabs.get(index)).onActivated(button -> this.showTab(shown));
        }

        return menu;
    }

    private void showTab(int shown) {
        this.tab = shown;

        for (int index = 0; index < this.tabs.size(); index++) {
            this.tabs.get(index).setSelected(index == shown);
        }
    }

    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Creates the layer of the menu and plays the victory sound for a won game, the defeat sound for any other.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        super.open(context);

        this.getShared().getSounds().playAlert(this.outcome == PlayerOutcome.VICTORY ? SmogfrontSounds.VICTORY : SmogfrontSounds.DEFEAT);
    }

    /**
     * Draws what shows between the background and the placed layer of the menu.
     * <p>
     * Draws the panel, the banner, the table of the shown tab and its graph.
     *
     * @param surface the surface
     * @param menu    the placed layer of the menu
     * @throws IOException if a resource cannot be read
     */
    @Override
    protected void drawUnder(@NotNull Canvas surface, @NotNull UiLayer menu) throws IOException {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        float left = menu.getX() + scale.of(MenuForm.MARGIN);
        float width = scale.of(WIDTH - 2 * MenuForm.MARGIN);
        float bodyTop = menu.getY() + scale.of(this.bodyTop);

        skin.drawPanel(surface, scale, menu.getX(), menu.getY(), menu.getWidth(), menu.getHeight());
        this.drawBanner(surface, skin, scale, left, menu.getY() + scale.of(MenuForm.MARGIN), width);
        this.drawTable(surface, skin, scale, left, bodyTop, width);
        this.drawGraph(surface, skin, scale, left, bodyTop + scale.of(TABLE_HEIGHT), width, scale.of(GRAPH_HEIGHT - MenuForm.ROW_GAP));
    }

    private void drawBanner(@NotNull Canvas surface, @NotNull MenuSkin skin, @NotNull InterfaceScale scale, float left, float top, float width) throws IOException {
        GameTexts texts = this.getShared().getTexts();
        Font display = skin.getDisplayFont(scale);
        Font heading = skin.getHeadingFont(scale);
        float height = scale.of(BANNER_HEIGHT - MenuForm.MARGIN);
        float shadow = scale.of(SHADOW);
        float textLeft = left + scale.of(TITLE_LEFT);
        int accent = skin.getAccent(this.faction);
        boolean won = this.outcome == PlayerOutcome.VICTORY;
        int titleColor = won ? accent : this.outcome == null ? PaletteUtils.TEXT : PaletteUtils.DANGER;
        String banner = switch (this.outcome) {
            case VICTORY -> texts.get(GameText.OUTCOME_VICTORY);
            case DRAW -> texts.get(GameText.OUTCOME_DRAW);
            case DEFEAT, PLAYING -> texts.get(GameText.OUTCOME_DEFEAT);
            case null -> texts.get(GameText.OUTCOME_GAME_OVER);
        };
        List<String> details = new ArrayList<>();

        details.add(texts.format(GameText.OUTCOME_GAME_TIME, this.gameTime));

        if (this.knockedOut) {
            details.add(texts.get(GameText.OUTCOME_KNOCKED_OUT));
        }

        if (this.notice != null) {
            details.add(this.notice);
        }

        if (this.cheated) {
            details.add(texts.get(GameText.OUTCOME_CHEATED));
        }

        surface.fillRectangle(left, top, width, height, PaletteUtils.withAlpha(PaletteUtils.INK, BANNER_ALPHA));
        skin.drawGlow(surface, textLeft + scale.of(TITLE_LEFT) * HALF, top + height * HALF, scale.of(TITLE_LEFT) * 2, height,
                      PaletteUtils.withAlpha(titleColor, BANNER_GLOW));

        if (this.faction != null) {
            surface.setClip((int) left, (int) top, (int) scale.of(PORTRAIT_WIDTH), (int) height);
            skin.drawPortrait(surface, this.faction, left, top - scale.of(PORTRAIT_HEIGHT) * PORTRAIT_SHIFT, scale.of(PORTRAIT_WIDTH),
                              scale.of(PORTRAIT_HEIGHT), won ? PictureRenderer.OPAQUE_WHITE : PaletteUtils.TEXT_SECONDARY);
            surface.setClip(0, 0, -1, -1);
        }

        surface.fillRectangle(left, top + height - scale.of(SHADOW), width, scale.of(SHADOW), titleColor);
        DrawUtils.drawShadowed(surface, display, banner, textLeft, top + scale.of(TITLE_TOP) - display.getLineHeight() * HALF, shadow, titleColor);
        DrawUtils.drawShadowed(surface, heading, String.join(SEPARATOR, details), textLeft,
                               top + scale.of(TITLE_TOP) + display.getLineHeight() * HALF + scale.of(SHADOW), shadow, PaletteUtils.TEXT_SECONDARY);
    }

    private @NotNull List<@NotNull String> findColumns() {
        GameTexts texts = this.getShared().getTexts();
        List<String> columns = new ArrayList<>();

        if (this.tab == UNITS_TAB || this.tab == STRUCTURES_TAB) {
            return texts.getAll(this.tab == UNITS_TAB ? UNIT_COLUMNS : STRUCTURE_COLUMNS);
        }

        for (String resource : this.resourceNames) {
            columns.add(texts.format(GameText.OUTCOME_GATHERED, resource));
            columns.add(texts.format(GameText.OUTCOME_SPENT, resource));
        }

        return columns;
    }

    private int findValue(@NotNull Side side, int column) {
        GameStatistics.PlayerCounts counts = side.counts;

        if (this.tab == UNITS_TAB) {
            return column == 0 ? counts.getUnitsMade() : counts.getUnitsLost();
        }

        if (this.tab == STRUCTURES_TAB) {
            return column == 0 ? counts.getStructuresMade() : counts.getStructuresLost();
        }

        return column % 2 == 0 ? counts.getGathered(column / 2) : counts.getSpent(column / 2);
    }

    private void drawTable(@NotNull Canvas surface, @NotNull MenuSkin skin, @NotNull InterfaceScale scale, float left, float top, float width) {
        Font body = skin.getBodyFont(scale);
        List<String> columns = this.findColumns();
        float nameWidth = scale.of(NAME_WIDTH);
        float columnWidth = (width - nameWidth) / Math.max(columns.size(), 1);
        float inset = scale.of(TEXT_INSET);
        float row = scale.of(TABLE_ROW);
        float chip = scale.of(CHIP_SIZE);
        float textOffset = (row - body.getLineHeight()) * HALF;
        String player = this.getShared().getTexts().get(GameText.OUTCOME_PLAYER);

        DrawUtils.drawShadowed(surface, body, player, left + inset, top + textOffset, 1, PaletteUtils.TEXT_SECONDARY);

        for (int column = 0; column < columns.size(); column++) {
            DrawUtils.drawRight(surface, body, columns.get(column), left + nameWidth + (column + 1) * columnWidth - inset, top + textOffset, 1,
                                PaletteUtils.TEXT_SECONDARY);
        }

        for (int index = 0; index < this.sides.size(); index++) {
            Side side = this.sides.get(index);
            float rowTop = top + scale.of(TABLE_STEP) * (index + 1);
            String factionName = side.faction != null ? this.getShared().getTexts().getName(side.faction) : "";

            skin.drawRowBand(surface, scale, left, rowTop, width, row, skin.getAccent(side.faction));
            surface.fillRectangle(left + inset, rowTop + (row - chip) * HALF, chip, chip, side.color);

            DrawUtils.drawShadowed(surface, body, side.name, left + inset * 2 + chip, rowTop + textOffset, 1, PaletteUtils.TEXT);
            DrawUtils.drawShadowed(surface, body, factionName, left + scale.of(FACTION_LEFT), rowTop + textOffset, 1, PaletteUtils.TEXT_SECONDARY);
            DrawUtils.drawShadowed(surface, body, this.describeResult(side), left + scale.of(RESULT_LEFT), rowTop + textOffset, 1,
                                   side.outcome == PlayerOutcome.VICTORY ? skin.getAccent(side.faction) : PaletteUtils.TEXT_SECONDARY);

            for (int column = 0; column < columns.size(); column++) {
                float right = left + nameWidth + (column + 1) * columnWidth - inset;

                DrawUtils.drawRight(surface, body, Integer.toString(this.findValue(side, column)), right, rowTop + textOffset, 1, PaletteUtils.TEXT);
            }
        }
    }

    /**
     * Returns the outcome of a side's team as a word, followed by the mark of a side knocked out, or nothing for a team without an outcome.
     */
    private @NotNull String describeResult(@NotNull Side side) {
        GameTexts texts = this.getShared().getTexts();
        String result = switch (side.outcome) {
            case VICTORY -> texts.get(GameText.OUTCOME_VICTORY);
            case DEFEAT -> texts.get(GameText.OUTCOME_DEFEAT);
            case DRAW -> texts.get(GameText.OUTCOME_DRAW);
            case PLAYING -> "";
        };

        if (side.knockedOut && side.outcome != PlayerOutcome.DEFEAT) {
            return result.isEmpty() ? texts.get(GameText.OUTCOME_KNOCKED_OUT) : result + RESULT_SEPARATOR + texts.get(GameText.OUTCOME_KNOCKED_OUT);
        }

        return result;
    }

    private void drawGraph(@NotNull Canvas surface, @NotNull MenuSkin skin, @NotNull InterfaceScale scale,
                           float left, float top, float width, float height) {
        Font body = skin.getBodyFont(scale);
        int value = this.tab == UNITS_TAB ? GameStatistics.Sample.UNITS
                                          : this.tab == STRUCTURES_TAB ? GameStatistics.Sample.STRUCTURES : GameStatistics.Sample.GATHERED;
        float padding = scale.of(GRAPH_PADDING);
        float plotLeft = left + padding;
        float plotTop = top + padding;
        float plotWidth = width - 2 * padding;
        float plotHeight = height - 2 * padding - body.getLineHeight();
        int lastTick = 1;
        int highest = 1;

        for (Side side : this.sides) {
            int count = side.counts.getSampleCount();

            for (int index = 0; index < count; index++) {
                highest = Math.max(highest, side.counts.getSample(index, value));
            }

            if (count > 0) {
                lastTick = Math.max(lastTick, side.counts.getSample(count - 1, GameStatistics.Sample.TICK));
            }
        }

        surface.fillRectangle(left, top, width, height, PaletteUtils.FIELD);
        surface.drawRectangle(left, top, width, height, Math.max(1, Math.round(scale.getValue())), PaletteUtils.EDGE);

        for (int line = 0; line <= GRAPH_LINES; line++) {
            float y = plotTop + plotHeight * line / GRAPH_LINES;

            surface.drawLine(plotLeft, y, plotLeft + plotWidth, y, 1, PaletteUtils.withAlpha(PaletteUtils.EDGE, GRID_ALPHA));
        }

        DrawUtils.drawShadowed(surface, body, Integer.toString(highest), plotLeft, plotTop, 1, PaletteUtils.TEXT_MUTED);
        DrawUtils.drawShadowed(surface, body, START_TIME, plotLeft, plotTop + plotHeight, 1, PaletteUtils.TEXT_MUTED);
        DrawUtils.drawRight(surface, body, this.gameTime, plotLeft + plotWidth, plotTop + plotHeight, 1, PaletteUtils.TEXT_MUTED);

        for (Side side : this.sides) {
            GameStatistics.PlayerCounts counts = side.counts;
            float lastX = plotLeft;
            float lastY = plotTop + plotHeight;

            for (int index = 0; index < counts.getSampleCount(); index++) {
                float x = plotLeft + plotWidth * counts.getSample(index, GameStatistics.Sample.TICK) / lastTick;
                float y = plotTop + plotHeight - plotHeight * counts.getSample(index, value) / highest;

                if (index > 0) {
                    surface.drawLine(lastX, lastY, x, y, scale.of(LINE_WIDTH), side.color);
                }

                lastX = x;
                lastY = y;
            }

            if (counts.getSampleCount() > 0) {
                surface.drawLine(lastX, lastY, plotLeft + plotWidth, lastY, scale.of(LINE_WIDTH), side.color);
            }
        }
    }
}
