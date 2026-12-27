package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.ComboBox;
import org.fogofwarlabs.sc4j.engine.client.ui.Label;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.TextAlignment;
import org.fogofwarlabs.sc4j.engine.client.view.StandardGameView;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.game.*;
import org.fogofwarlabs.sc4j.engine.map.MapCatalog;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.net.lobby.SlotState;
import org.fogofwarlabs.sc4j.manifest.settings.value.SettingValues;
import org.fogofwarlabs.sc4j.smogfront.client.GameScene;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.TitleScene;
import org.fogofwarlabs.sc4j.smogfront.client.run.LoadingScene;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevelUtils;
import org.fogofwarlabs.sc4j.smogfront.game.SmogfrontGames;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Shows the setup of a skirmish against computer players: the maps, the plan and the details of the chosen one, a row for each of its start
 * locations and the cards of the person's faction and of the first opponent's. The first row is the person at this machine; every other start
 * holds a computer player of a level (Easy, Normal or Hard), stays empty (Open) or is closed (Closed). A played row chooses its faction (one of
 * the playable factions or Random, for a computer player one of the factions computers play ({@link SmogfrontGames#getComputerFactions}) or
 * Random), its colour among the colours no other played row has, and its team: a row of no team plays for itself, the rows of one team are
 * allies. The plan marks each start in the colour of the side that starts there and with the number of its row.
 * <p>
 * Start, enabled while the person has an opponent, begins the game of the choices through the loading screen ({@link LoadingScene}), seeded
 * with the client time: each row plays at the start of its row, the person in the slot {@value SmogfrontGames#PERSON_SLOT}, and a Random row
 * gets a faction drawn from the seed. Back returns to the title.
 * <p>
 * The scene keeps its choices while it is closed, and Start and Back keep the map, the faction and the colour of the person, what holds
 * the other starts and the team of every start in the game's options ({@link SmogfrontOptions}), so the next setup starts from the last one.
 * A changed map keeps the choices of the rows it still has.
 */
public final class SetupScene extends MapPageScene {
    /**
     * The levels a computer player's row offers, in the order of {@link #LEVEL_NAMES}.
     */
    public static final @NotNull List<@NotNull ComputerLevel> LEVELS = List.of(ComputerLevel.EASY, ComputerLevel.NORMAL, ComputerLevel.HARD);
    /**
     * The names of the levels as a computer player's row shows them, in the order of {@link #LEVELS}.
     */
    public static final @NotNull List<@NotNull GameText> LEVEL_NAMES = List.of(GameText.SETUP_EASY, GameText.SETUP_NORMAL, GameText.SETUP_HARD);
    /**
     * The names of the team choices of a row, no team first, then the teams from {@code 1} in order.
     */
    public static final @NotNull List<@NotNull GameText> TEAM_NAMES = List.of(GameText.SETUP_NO_TEAM, GameText.SETUP_TEAM_1, GameText.SETUP_TEAM_2,
                                                                              GameText.SETUP_TEAM_3, GameText.SETUP_TEAM_4);

    private static final @NotNull String NAME = "setup";
    private static final @NotNull String NO_REASON = "";

    private static final @NotNull List<@NotNull SlotState> STATES = List.of(SlotState.OPEN, SlotState.CLOSED, SlotState.COMPUTER);
    private static final @NotNull List<@NotNull GameText> STATE_NAMES = List.of(GameText.SETUP_OPEN, GameText.SETUP_CLOSED, GameText.SETUP_COMPUTER);

    private static final @NotNull String OPEN_CHOICE = "open";
    private static final @NotNull String CLOSED_CHOICE = "closed";
    private static final @NotNull String CHOICE_SEPARATOR = ",";

    private static final int ROW_HEIGHT = 34;
    private static final int ROW_STEP = 37;
    private static final int FIELD_TOP = 3;
    private static final int NUMBER_WIDTH = 32;
    private static final int CELL_GAP = 6;
    private static final int STATE_WIDTH = 112;
    private static final int LEVEL_WIDTH = 88;
    private static final int OCCUPANT_WIDTH = STATE_WIDTH + CELL_GAP + LEVEL_WIDTH;
    private static final int FACTION_WIDTH = 128;
    private static final int COLOR_WIDTH = 62;
    private static final int CARD_MAXIMUM_HEIGHT = 236;
    private static final int CARDS_GAP = 14;
    private static final int CARD_GAP = 52;
    private static final int VERSUS_SHADOW = 2;

    private static final int ROWS_LEFT = SIDE_LEFT + MenuPage.PADDING;
    private static final int ROWS_WIDTH = SIDE_WIDTH - 2 * MenuPage.PADDING;
    private static final int CAPTION_GAP = 4;
    private static final int CAPTION_TOP = MenuPage.TOP + PagePanel.STRIP_HEIGHT + CAPTION_GAP;
    private static final int ROWS_TOP = CAPTION_TOP + MenuForm.ROW_HEIGHT;
    private static final int ROWS_HEIGHT = MenuPage.TOP + MenuPage.INNER_HEIGHT - MenuPage.PADDING - ROWS_TOP;

    private static final int PERSON_ROW = 0;
    private static final int NO_ROW = -1;
    private static final int NO_TEAM = 0;
    private static final int COLOR_ALPHA = 0xFF;
    private static final int COLOR_SHIFT = 8;

    private static final float HALF = 0.5f;

    /**
     * Holds the choices of one start: what holds it, the level of a computer player, and the faction choice, the colour index and the team
     * choice of a played start.
     */
    private static final class Side {
        private @NotNull SlotState state;
        private @NotNull ComputerLevel level;

        private int faction;
        private int color;
        private int team;

        private Side(@NotNull SlotState state, @NotNull ComputerLevel level, int faction, int color) {
            this.state = state;
            this.level = level;

            this.faction = faction;
            this.color   = color;
            this.team    = NO_TEAM;
        }

        private boolean isPlayed() {
            return this.state == SlotState.HUMAN || this.state == SlotState.COMPUTER;
        }
    }

    /**
     * Holds the widgets of one start's row and the colours its colour choice offers.
     */
    private static final class SideRow {
        private final @NotNull Label nameLabel;
        private final @NotNull ComboBox stateBox;
        private final @NotNull ComboBox levelBox;
        private final @NotNull ComboBox factionBox;
        private final @NotNull SwatchBox colorBox;
        private final @NotNull ComboBox teamBox;

        private @NotNull List<@NotNull Integer> colors;

        private SideRow(@NotNull Label nameLabel, @NotNull ComboBox stateBox, @NotNull ComboBox levelBox, @NotNull ComboBox factionBox,
                        @NotNull SwatchBox colorBox, @NotNull ComboBox teamBox) {
            this.nameLabel  = nameLabel;
            this.stateBox   = stateBox;
            this.levelBox   = levelBox;
            this.factionBox = factionBox;
            this.colorBox   = colorBox;
            this.teamBox    = teamBox;

            this.colors = List.of();
        }

        private void setVisible(boolean visible) {
            this.nameLabel.setVisible(visible);
            this.stateBox.setVisible(visible);
            this.levelBox.setVisible(visible);
            this.factionBox.setVisible(visible);
            this.colorBox.setVisible(visible);
            this.teamBox.setVisible(visible);
        }
    }

    /**
     * Returns the colour of a colour index, packed {@code 0xRRGGBBAA}.
     *
     * @param color the colour index
     * @return the packed colour of the game view's team colour of the index
     */
    public static int getColor(int color) {
        List<Integer> colors = StandardGameView.DEFAULT_TEAM_COLORS;

        return colors.get(Math.floorMod(color, colors.size())) << COLOR_SHIFT | COLOR_ALPHA;
    }

    private static int findSideCount(@NotNull MapCatalog catalog, @NotNull List<@NotNull MapReference> references) {
        int sideCount = 0;

        for (MapReference reference : references) {
            sideCount = Math.max(sideCount, catalog.require(reference).getStartLocations().size());
        }

        return sideCount;
    }

    /**
     * Finds the index of the map of the last skirmish, {@code 0} without one.
     */
    private static int findKeptMap(@NotNull SmogfrontClient shared) {
        String mapName = shared.getOptions().getGameOptions().get(SmogfrontOptions.SKIRMISH_MAP);
        List<MapReference> references = shared.getMaps().getReferences(false);

        for (int index = 0; index < references.size(); index++) {
            if (references.get(index).getName().equals(mapName)) {
                return index;
            }
        }

        return 0;
    }

    /**
     * Creates the choices of the start of a row other than the person's from the kept choice of the row, a computer player at
     * {@link ComputerLevel#NORMAL} without one.
     */
    private static @NotNull Side createOpponent(int row, @NotNull String choice, int factionCount) {
        ComputerLevel level = ComputerLevel.find(choice);
        SlotState state = switch (choice) {
            case OPEN_CHOICE -> SlotState.OPEN;
            case CLOSED_CHOICE -> SlotState.CLOSED;
            default -> SlotState.COMPUTER;
        };

        return new Side(state, level != null ? level : ComputerLevel.NORMAL, row % factionCount, row % GameText.COLOR_NAMES.size());
    }

    /**
     * Reads a kept team choice: the team from {@code 1}, or {@link #NO_TEAM} for no team or a text that names no team.
     */
    private static int readTeam(@NotNull String choice) {
        try {
            return Math.clamp(Integer.parseInt(choice), NO_TEAM, TEAM_NAMES.size() - 1);
        } catch (NumberFormatException exception) {
            return NO_TEAM;
        }
    }


    private final @NotNull TitleScene title;

    private final @NotNull List<@NotNull Faction> factions;
    private final @NotNull List<@NotNull Faction> computerFactions;

    private final @NotNull List<@NotNull Side> sides;
    private final @NotNull List<@NotNull SideRow> rows;

    private @Nullable Label reasonLabel;

    /**
     * Creates a {@link SetupScene} instance that is not open, with the choices the game's options kept: the map of the last skirmish, else
     * the first; the person with the faction and the colour of the last skirmish; and every other start as the last skirmish left it, else a
     * computer player at {@link ComputerLevel#NORMAL} with the next faction and colour, of no team.
     *
     * @param shared the shared services of the game's scenes
     * @param title  the title, which Back returns to and a game returns to when it is left
     */
    public SetupScene(@NotNull SmogfrontClient shared, @NotNull TitleScene title) {
        super(shared, NAME, GameText.SETUP_TITLE, shared.getMaps().getReferences(false), findKeptMap(shared));

        SettingValues options = shared.getOptions().getGameOptions();
        List<String> opponents = List.of(options.get(SmogfrontOptions.SKIRMISH_OPPONENTS).split(CHOICE_SEPARATOR));
        List<String> teams = List.of(options.get(SmogfrontOptions.SKIRMISH_TEAMS).split(CHOICE_SEPARATOR));
        List<Faction> playable = shared.getGames().getPlayableFactions();
        List<Faction> computer = shared.getGames().getComputerFactions();
        int sideCount = findSideCount(shared.getMaps().getCatalog(), shared.getMaps().getReferences(false));
        int personFaction = Math.clamp(options.get(SmogfrontOptions.SKIRMISH_FACTION), 0, playable.size());
        int personColor = Math.clamp(options.get(SmogfrontOptions.SKIRMISH_COLOR), 0, GameText.COLOR_NAMES.size() - 1);

        this.title = title;

        this.factions         = playable;
        this.computerFactions = computer;

        this.sides = new ArrayList<>(sideCount);
        this.rows  = new ArrayList<>(sideCount);

        this.reasonLabel = null;

        this.sides.add(new Side(SlotState.HUMAN, ComputerLevel.NORMAL, personFaction, personColor));

        for (int row = PERSON_ROW + 1; row < sideCount; row++) {
            String choice = row - 1 < opponents.size() ? opponents.get(row - 1) : ComputerLevel.NORMAL.getName();

            this.sides.add(createOpponent(row, choice, computer.size()));
        }

        for (int row = PERSON_ROW; row < Math.min(sideCount, teams.size()); row++) {
            this.sides.get(row).team = readTeam(teams.get(row));
        }
    }


    /**
     * Adds what the setup shows beside the maps, between {@link #SIDE_LEFT} and the right edge of the content.
     * <p>
     * Adds the rows of the starts under their captions, the space of the cards and the line that says why the game cannot start.
     *
     * @param page the page
     */
    @Override
    protected void fillPage(@NotNull MenuPage page) {
        GameTexts texts = this.getShared().getTexts();
        int occupantLeft = ROWS_LEFT + NUMBER_WIDTH;
        int levelLeft = occupantLeft + STATE_WIDTH + CELL_GAP;
        int factionLeft = occupantLeft + OCCUPANT_WIDTH + CELL_GAP;
        int colorLeft = factionLeft + FACTION_WIDTH + CELL_GAP;
        int teamLeft = colorLeft + COLOR_WIDTH + CELL_GAP;
        int teamWidth = ROWS_LEFT + ROWS_WIDTH - teamLeft - CELL_GAP;
        List<String> factionNames = this.listNames(this.factions);
        List<String> computerNames = this.listNames(this.computerFactions);

        page.addPanel(texts.get(GameText.SETUP_SIDES), SIDE_LEFT, MenuPage.TOP, SIDE_WIDTH, MenuPage.INNER_HEIGHT);
        page.add(new Heading(texts.get(GameText.SETUP_PLAYER), Heading.Level.CAPTION), occupantLeft, CAPTION_TOP, OCCUPANT_WIDTH,
                 MenuForm.ROW_HEIGHT);
        page.add(new Heading(texts.get(GameText.SETUP_FACTION), Heading.Level.CAPTION), factionLeft, CAPTION_TOP, FACTION_WIDTH, MenuForm.ROW_HEIGHT);
        page.add(new Heading(texts.get(GameText.SETUP_COLOR), Heading.Level.CAPTION), colorLeft, CAPTION_TOP, COLOR_WIDTH, MenuForm.ROW_HEIGHT);
        page.add(new Heading(texts.get(GameText.SETUP_TEAM), Heading.Level.CAPTION), teamLeft, CAPTION_TOP, teamWidth, MenuForm.ROW_HEIGHT);

        page.addPainted(this::paintRows, ROWS_LEFT, ROWS_TOP, ROWS_WIDTH, ROWS_HEIGHT);
        page.addPainted(this::paintCards, ROWS_LEFT, ROWS_TOP, ROWS_WIDTH, ROWS_HEIGHT);

        this.rows.clear();

        for (int index = 0; index < this.sides.size(); index++) {
            int top = ROWS_TOP + index * ROW_STEP + FIELD_TOP;
            SideRow row = new SideRow(page.add(new Label(""), occupantLeft, top, OCCUPANT_WIDTH, MenuForm.ROW_HEIGHT),
                                      page.add(new ComboBox(), occupantLeft, top, STATE_WIDTH, MenuForm.ROW_HEIGHT),
                                      page.add(new ComboBox(), levelLeft, top, LEVEL_WIDTH, MenuForm.ROW_HEIGHT),
                                      page.add(new ComboBox(), factionLeft, top, FACTION_WIDTH, MenuForm.ROW_HEIGHT),
                                      page.add(new SwatchBox(), colorLeft, top, COLOR_WIDTH, MenuForm.ROW_HEIGHT),
                                      page.add(new ComboBox(), teamLeft, top, teamWidth, MenuForm.ROW_HEIGHT));

            row.stateBox.setEntries(texts.getAll(STATE_NAMES));
            row.levelBox.setEntries(texts.getAll(LEVEL_NAMES));
            row.factionBox.setEntries(index == PERSON_ROW ? factionNames : computerNames);
            row.teamBox.setEntries(texts.getAll(TEAM_NAMES));

            this.rows.add(row);
        }

        this.reasonLabel = page.addFooterLine(new Label(NO_REASON));

        this.reasonLabel.setTextAlignment(TextAlignment.LEFT);
    }

    private @NotNull List<@NotNull String> listNames(@NotNull List<@NotNull Faction> choices) {
        GameTexts texts = this.getShared().getTexts();
        List<String> names = new ArrayList<>(choices.size() + 1);

        for (Faction faction : choices) {
            names.add(texts.getName(faction));
        }

        names.add(texts.get(GameText.SETUP_RANDOM));

        return names;
    }

    /**
     * Binds the widgets the setup added.
     * <p>
     * Binds the choices of the rows.
     *
     * @param controller the controller of the layer
     */
    @Override
    protected void bind(@NotNull LayerController controller) {
        for (int index = 0; index < this.rows.size(); index++) {
            SideRow row = this.rows.get(index);
            Side side = this.sides.get(index);

            controller.bind(row.stateBox).onChanged(box -> {
                side.state = STATES.get(box.getSelection());

                this.showSetup();
            });
            controller.bind(row.levelBox).onChanged(box -> side.level = LEVELS.get(box.getSelection()));
            controller.bind(row.factionBox).onChanged(box -> side.faction = box.getSelection());
            controller.bind(row.colorBox).onChanged(box -> {
                side.color = row.colors.get(box.getSelection());

                this.showSetup();
            });
            controller.bind(row.teamBox).onChanged(box -> {
                side.team = box.getSelection();

                this.showSetup();
            });
        }
    }

    private @NotNull MapModel requireMap() {
        return this.getShared().getMaps().getCatalog().require(this.requireReference());
    }

    private @NotNull MapReference requireReference() {
        return Objects.requireNonNull(this.findReference(), "The game has no maps.");
    }

    private int findStartCount() {
        return Math.min(this.requireMap().getStartLocations().size(), this.sides.size());
    }

    /**
     * Gives each played row of the map whose colour an earlier played row has the first colour no other played row has.
     */
    private void fixColors() {
        int startCount = this.findStartCount();

        for (int index = 0; index < startCount; index++) {
            Side side = this.sides.get(index);

            if (side.isPlayed() && this.isColorTaken(index, side.color, index)) {
                side.color = this.findFreeColor(index, startCount);
            }
        }
    }

    /**
     * Checks whether a played row other than a row has a colour, among the first rows of a count.
     */
    private boolean isColorTaken(int row, int color, int rowCount) {
        for (int index = 0; index < rowCount; index++) {
            Side other = this.sides.get(index);

            if (index != row && other.isPlayed() && other.color == color) {
                return true;
            }
        }

        return false;
    }

    private int findFreeColor(int row, int startCount) {
        for (int color = 0; color < GameText.COLOR_NAMES.size(); color++) {
            if (!this.isColorTaken(row, color, startCount)) {
                return color;
            }
        }

        return this.sides.get(row).color;
    }

    /**
     * Checks whether a computer player of the map plays against the person: one of no team or of another team than the person's.
     */
    private boolean hasOpponent(int startCount) {
        for (int index = 0; index < startCount; index++) {
            if (this.isOpponent(this.sides.get(index))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Checks whether a side is a computer player against the person: one of no team or of another team than the person's.
     */
    private boolean isOpponent(@NotNull Side side) {
        return side.state == SlotState.COMPUTER && (side.team == NO_TEAM || side.team != this.sides.get(PERSON_ROW).team);
    }

    /**
     * Shows the setup of the chosen map in the widgets.
     * <p>
     * Gives each played row a colour no earlier row has, then shows the rows of the map's starts, the marks of the plan, the line that says why
     * the game cannot start, and Start, enabled while the person has an opponent.
     */
    @Override
    protected void showSetup() {
        Label reason = this.reasonLabel;

        this.fixColors();

        int startCount = this.findStartCount();
        boolean ready = this.hasOpponent(startCount);

        if (reason == null) {
            return;
        }

        for (int index = 0; index < this.rows.size(); index++) {
            SideRow row = this.rows.get(index);

            if (index < startCount) {
                this.showSide(row, index, startCount);
            } else {
                row.setVisible(false);
            }
        }

        reason.setText(ready ? NO_REASON : this.getShared().getTexts().get(GameText.SETUP_NO_OPPONENT));
        this.setReady(ready);
        this.showStarts(this.findStartColors(), this.findStartLabels());
    }

    /**
     * Shows a start in its row: the person's name, or what holds the start and the level of a computer player, and the faction, the
     * colour and the team of a played start.
     */
    private void showSide(@NotNull SideRow row, int index, int startCount) {
        Side side = this.sides.get(index);
        boolean person = index == PERSON_ROW;
        List<Integer> colors = new ArrayList<>();
        List<Integer> swatches = new ArrayList<>();
        List<String> colorNames = new ArrayList<>();

        for (int color = 0; color < GameText.COLOR_NAMES.size(); color++) {
            if (color == side.color || !this.isColorTaken(index, color, startCount)) {
                colors.add(color);
                swatches.add(getColor(color));
                colorNames.add(this.getShared().getTexts().get(GameText.COLOR_NAMES.get(color)));
            }
        }

        row.colors = colors;

        row.nameLabel.setVisible(person);
        row.nameLabel.setText(this.getShared().getOptions().getPlayerName());
        row.stateBox.setVisible(!person);
        row.stateBox.setSelection(STATES.indexOf(side.state));
        row.levelBox.setVisible(side.state == SlotState.COMPUTER);
        row.levelBox.setSelection(LEVELS.indexOf(side.level));

        row.factionBox.setVisible(side.isPlayed());
        row.factionBox.setSelection(side.faction);

        if (!colorNames.equals(row.colorBox.getEntries())) {
            row.colorBox.setColors(colorNames, swatches);
        }

        row.colorBox.setVisible(side.isPlayed());
        row.colorBox.setSelection(colors.indexOf(side.color));

        row.teamBox.setVisible(side.isPlayed());
        row.teamBox.setSelection(side.team);
    }

    /**
     * Starts the game of the setup.
     * <p>
     * The game starts through the loading screen with the played rows of the map seated at their starts with their teams, and with the levels of
     * the computer players.
     */
    @Override
    protected void start() {
        SmogfrontClient shared = this.getShared();
        int startCount = this.findStartCount();

        if (!this.hasOpponent(startCount)) {
            return;
        }

        long seed = shared.getClient().getTime();
        Random random = new Random(seed);
        List<Integer> slots = this.findStartSlots();
        List<PlayerSlot> players = new ArrayList<>(startCount);
        List<LoadingScene.Entrant> entrants = new ArrayList<>(startCount);
        int levels = ComputerLevelUtils.DEFAULT;

        for (int index = 0; index < startCount; index++) {
            Side side = this.sides.get(index);

            if (!side.isPlayed()) {
                continue;
            }

            int slotIndex = slots.get(index);
            ControllerKind kind = index == PERSON_ROW ? ControllerKind.HUMAN : ControllerKind.COMPUTER;
            Faction faction = this.drawFaction(side, random);
            String level = shared.getTexts().get(LEVEL_NAMES.get(LEVELS.indexOf(side.level)));
            String name = index == PERSON_ROW ? shared.getOptions().getPlayerName() : shared.getTexts().format(GameText.SETUP_COMPUTER_LEVEL, level);

            players.add(new PlayerSlot(slotIndex, kind, side.team == NO_TEAM ? Team.NONE : Team.of(side.team), side.color, faction));
            entrants.add(new LoadingScene.Entrant(name, faction, getColor(side.color)));

            if (side.state == SlotState.COMPUTER) {
                levels = ComputerLevelUtils.setLevel(levels, slotIndex, side.level);
            }
        }

        GameSetup setup = shared.getGames().createSkirmishSetup(this.requireReference(), players, levels, seed);

        this.keepChoices();

        GameScene game = new GameScene(shared, this.title, setup);

        shared.getClient().getScenes().replace(new LoadingScene(shared, game, this.requireMap(), entrants, this.findStartColors(), null));
    }

    /**
     * Leaves the setup.
     * <p>
     * Keeps the choices and returns to the title.
     */
    @Override
    protected void leave() {
        this.keepChoices();

        this.getShared().getClient().getScenes().replace(this.title);
    }

    /**
     * Lists the slots of the rows: the person's slot first, then the slots of the map's other start locations in the map's order.
     */
    private @NotNull List<@NotNull Integer> findStartSlots() {
        List<Integer> slots = new ArrayList<>();

        slots.add(SmogfrontGames.PERSON_SLOT);

        for (StartLocation location : this.requireMap().getStartLocations()) {
            if (location.getSlotIndex() != SmogfrontGames.PERSON_SLOT) {
                slots.add(location.getSlotIndex());
            }
        }

        return slots;
    }

    private @NotNull Faction drawFaction(@NotNull Side side, @NotNull Random random) {
        Faction chosen = this.findFaction(side);
        List<Faction> choices = this.findChoices(side);

        return chosen != null ? chosen : choices.get(random.nextInt(choices.size()));
    }

    private @Nullable Faction findFaction(@NotNull Side side) {
        List<Faction> choices = this.findChoices(side);

        return side.faction < choices.size() ? choices.get(side.faction) : null;
    }

    /**
     * Lists the factions a row chooses from: the playable factions for the person's row, the factions of the computer players for the others.
     */
    private @NotNull List<@NotNull Faction> findChoices(@NotNull Side side) {
        return this.sides.indexOf(side) == PERSON_ROW ? this.factions : this.computerFactions;
    }

    /**
     * Keeps the map, the faction and the colour of the person, what holds each other start and the team of every start in the game's options.
     */
    private void keepChoices() {
        SettingValues options = this.getShared().getOptions().getGameOptions();
        Side person = this.sides.get(PERSON_ROW);
        List<String> opponents = new ArrayList<>(this.sides.size());
        List<String> teams = new ArrayList<>(this.sides.size());

        for (int index = PERSON_ROW + 1; index < this.sides.size(); index++) {
            Side side = this.sides.get(index);

            opponents.add(switch (side.state) {
                case COMPUTER -> side.level.getName();
                case CLOSED -> CLOSED_CHOICE;
                case OPEN, HUMAN -> OPEN_CHOICE;
            });
        }

        for (Side side : this.sides) {
            teams.add(Integer.toString(side.team));
        }

        options.set(SmogfrontOptions.SKIRMISH_MAP, this.requireReference().getName());
        options.set(SmogfrontOptions.SKIRMISH_FACTION, person.faction);
        options.set(SmogfrontOptions.SKIRMISH_COLOR, person.color);
        options.set(SmogfrontOptions.SKIRMISH_OPPONENTS, String.join(CHOICE_SEPARATOR, opponents));
        options.set(SmogfrontOptions.SKIRMISH_TEAMS, String.join(CHOICE_SEPARATOR, teams));
    }

    /**
     * Lists the colour of the side at each start location of the map in the map's order, {@code 0} for a start nobody plays.
     */
    private @NotNull List<@NotNull Integer> findStartColors() {
        int startCount = this.findStartCount();
        List<Integer> slots = this.findStartSlots();
        List<Integer> colors = new ArrayList<>();

        for (StartLocation location : this.requireMap().getStartLocations()) {
            int row = slots.indexOf(location.getSlotIndex());
            boolean played = row >= 0 && row < startCount && this.sides.get(row).isPlayed();

            colors.add(played ? getColor(this.sides.get(row).color) : 0);
        }

        return colors;
    }

    /**
     * Lists the number of the row of each start location of the map in the map's order.
     */
    private @NotNull List<@NotNull String> findStartLabels() {
        List<Integer> slots = this.findStartSlots();
        List<String> labels = new ArrayList<>();

        for (StartLocation location : this.requireMap().getStartLocations()) {
            int row = slots.indexOf(location.getSlotIndex());

            labels.add(row >= 0 ? Integer.toString(row + 1) : "");
        }

        return labels;
    }

    private int findOpponentRow() {
        int startCount = this.findStartCount();

        for (int index = PERSON_ROW + 1; index < startCount; index++) {
            if (this.isOpponent(this.sides.get(index))) {
                return index;
            }
        }

        return NO_ROW;
    }

    /**
     * Draws the band of each row of a start.
     */
    private void paintRows(@NotNull Canvas canvas, float x, float y, float width, float height) {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        int startCount = this.findStartCount();

        for (int index = 0; index < startCount; index++) {
            Side side = this.sides.get(index);
            int accent = side.isPlayed() ? skin.getAccent(this.findFaction(side)) : PaletteUtils.EDGE;

            skin.drawSide(canvas, scale, x, y + scale.of(index * ROW_STEP), width, scale.of(ROW_HEIGHT), index + 1, accent,
                          side.isPlayed() ? getColor(side.color) : 0);
        }
    }

    /**
     * Draws the cards of the person's faction and of the first opponent's at the bottom of the space the rows leave.
     */
    private void paintCards(@NotNull Canvas canvas, float x, float y, float width, float height) throws IOException {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        GameTexts texts = this.getShared().getTexts();
        Font display = skin.getDisplayFont(scale);
        float gap = scale.of(CARD_GAP);
        float cardWidth = (width - gap) * HALF;
        float cardHeight = Math.min(height - scale.of(this.findStartCount() * ROW_STEP + CARDS_GAP), scale.of(CARD_MAXIMUM_HEIGHT));
        float cardTop = y + height - cardHeight;
        Faction personFaction = this.findFaction(this.sides.get(PERSON_ROW));
        int opponentRow = this.findOpponentRow();

        skin.drawCard(canvas, scale, personFaction, x, cardTop, cardWidth, cardHeight, this.describeFaction(personFaction),
                      texts.get(GameText.SEAT_YOU));

        if (opponentRow >= 0) {
            Faction opponentFaction = this.findFaction(this.sides.get(opponentRow));

            skin.drawCard(canvas, scale, opponentFaction, x + width - cardWidth, cardTop, cardWidth, cardHeight,
                          this.describeFaction(opponentFaction), texts.get(GameText.SEAT_OPPONENT));
        }

        DrawUtils.drawCentered(canvas, display, texts.get(GameText.SETUP_VERSUS), x + width * HALF,
                               cardTop + (cardHeight - display.getLineHeight()) * HALF, scale.of(VERSUS_SHADOW), PaletteUtils.AMBER);
    }

    private @NotNull String describeFaction(@Nullable Faction faction) {
        GameTexts texts = this.getShared().getTexts();

        return faction != null ? texts.getName(faction) : texts.get(GameText.SETUP_RANDOM);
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

        this.rows.clear();

        this.reasonLabel = null;
    }
}
