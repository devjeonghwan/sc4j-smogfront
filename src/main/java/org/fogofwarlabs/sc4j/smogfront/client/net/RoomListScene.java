package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSessionFactory;
import org.fogofwarlabs.sc4j.net.discovery.FoundRoom;
import org.fogofwarlabs.sc4j.net.discovery.RoomDescription;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.*;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.net.SmogfrontRoomRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Shows the rooms of a network as a page: the rooms found with their name, host, map, players and state, the chosen one with the plan of its map,
 * the name of the person at this machine in the header, and in the footer Back, the cancel button, the state of the network and the buttons
 * Refresh, Create and Join.
 * <p>
 * The scene updates the network's source ({@link RoomSource}) each frame, which never blocks, and closes it when the scene is left. Create asks
 * for the room ({@link CreateRoomPopupUtils}) and opens it with this machine as its host; Join, or a double press on the chosen room, joins it, after
 * asking for the password of a private one ({@link PasswordPopupUtils}); both change to the room screen ({@link RoomScene}). A room that cannot be
 * joined and a room that cannot be opened show a plain message; after a failed attempt the source is created again. The typed name is kept in
 * the options when the scene is left. A person of an account plays under the name of the account, which cannot be typed.
 *
 * @param <A> the type of the network's addresses
 */
public abstract class RoomListScene<A> extends PageScene {
    private static final @NotNull Logger LOGGER = Logger.of(RoomListScene.class);

    private static final @NotNull List<@NotNull GameText> COLUMNS = List.of(GameText.MULTIPLAYER_ROOM, GameText.MULTIPLAYER_HOST,
                                                                            GameText.MULTIPLAYER_MAP, GameText.MULTIPLAYER_PLAYERS,
                                                                            GameText.MULTIPLAYER_STATE);
    private static final float @NotNull [] COLUMN_SHARES = {0.28f, 0.2f, 0.22f, 0.13f, 0.17f};
    private static final @NotNull String COUNT_SEPARATOR = " / ";
    private static final @NotNull String UNKNOWN = "-";

    private static final int TABLE_ROW_HEIGHT = 30;
    private static final int NAME_WIDTH = 240;
    private static final int NAME_CAPTION_WIDTH = 160;
    private static final int NAME_GAP = 12;
    private static final int LINE_HEIGHT = 21;
    private static final int LINES_WIDTH = 200;
    private static final int LINES_GAP = 48;

    private static final int JOINABLE_COLOR = 0xE2D8C4FF;
    private static final int OTHER_COLOR = 0x80786CFF;

    /**
     * Opens or joins a room on a source.
     */
    private interface RoomOpener<A> {
        /**
         * Opens or joins the room.
         *
         * @param source the source of the rooms
         * @return the created {@link RoomSession} instance
         * @throws IOException if the room cannot be opened or joined
         */
        @NotNull RoomSession<A> open(@NotNull RoomSource<A> source) throws IOException;
    }

    private static boolean isSameRoom(@NotNull FoundRoom<?> first, @NotNull FoundRoom<?> second) {
        return first.getNumber() == second.getNumber() && first.getHost().equals(second.getHost());
    }


    private final @NotNull String name;
    private final @NotNull ClientScene title;
    private final @NotNull ClientScene back;

    private final @NotNull RoomSessionFactory factory;
    private final @NotNull SmogfrontRoomRules rules;

    private @Nullable RoomSource<A> source;

    private @NotNull List<@NotNull FoundRoom<A>> rooms;
    private @Nullable FoundRoom<A> chosen;

    private @Nullable TextInput nameInput;
    private @Nullable Label status;
    private @Nullable TableBox table;
    private @Nullable MapView mapView;
    private @Nullable Button createButton;
    private @Nullable Button joinButton;

    /**
     * Creates a {@link RoomListScene} instance that is not open.
     *
     * @param shared  the shared services of the game's scenes
     * @param name    the name of the menu's layer
     * @param title   the scene a game returns to
     * @param back    the scene Back returns to
     * @param factory the factory of the rooms this machine hosts and joins
     */
    protected RoomListScene(@NotNull SmogfrontClient shared, @NotNull String name, @NotNull ClientScene title, @NotNull ClientScene back,
                            @NotNull RoomSessionFactory factory) {
        super(shared);

        this.name  = name;
        this.title = title;
        this.back  = back;

        this.factory = factory;
        this.rules   = new SmogfrontRoomRules(shared.getGames(), shared.getMaps().getCatalog());

        this.source = null;

        this.rooms  = List.of();
        this.chosen = null;

        this.nameInput    = null;
        this.status       = null;
        this.table        = null;
        this.mapView      = null;
        this.createButton = null;
        this.joinButton   = null;
    }


    /**
     * Creates the source of the rooms, which starts to search. Called when the scene opens and after a failed attempt to host or join.
     *
     * @param factory the factory of the rooms this machine hosts and joins
     * @param rules   the rules of a hosted room
     * @return the created source
     */
    protected abstract @NotNull RoomSource<A> createSource(@NotNull RoomSessionFactory factory, @NotNull SmogfrontRoomRules rules);

    /**
     * Adds the panels of the page, with {@link #addRooms} and {@link #addDetails} among them.
     *
     * @param page the page
     */
    protected abstract void fillPage(@NotNull MenuPage page);

    /**
     * Binds the widgets of the panels the scene added itself.
     *
     * @param controller the controller of the layer
     * @implSpec Binds nothing.
     */
    protected void bind(@NotNull LayerController controller) {
    }

    /**
     * Returns the rooms to list of those the source found.
     *
     * @param found the found rooms
     * @return the rooms to list
     * @implSpec Returns every found room.
     */
    protected @NotNull List<@NotNull FoundRoom<A>> selectRooms(@NotNull List<@NotNull FoundRoom<A>> found) {
        return found;
    }

    /**
     * Adds the panel with the table of the rooms.
     *
     * @param page   the page
     * @param left   the left edge
     * @param top    the top edge
     * @param width  the width
     * @param height the height
     */
    protected final void addRooms(@NotNull MenuPage page, int left, int top, int width, int height) {
        GameTexts texts = this.getShared().getTexts();
        TableBox created = new TableBox(page.getScale().round(TABLE_ROW_HEIGHT), COLUMN_SHARES, texts.getAll(COLUMNS), true);

        page.addPanel(texts.get(GameText.MULTIPLAYER_GAMES), left, top, width, height);

        this.table = page.add(created, left + MenuPage.PADDING, top + PagePanel.STRIP_HEIGHT + MenuPage.PADDING, width - 2 * MenuPage.PADDING,
                              height - PagePanel.STRIP_HEIGHT - 2 * MenuPage.PADDING);
    }

    /**
     * Adds the panel of the chosen room: the plan and the details of its map and, below them in a panel higher than wide or beside them in a
     * wider one, its host, players and state.
     *
     * @param page   the page
     * @param left   the left edge
     * @param top    the top edge
     * @param width  the width
     * @param height the height
     */
    protected final void addDetails(@NotNull MenuPage page, int left, int top, int width, int height) {
        SmogfrontClient shared = this.getShared();
        boolean wide = width > height;
        int innerLeft = left + MenuPage.PADDING;
        int innerTop = top + PagePanel.STRIP_HEIGHT + MenuPage.PADDING;
        int innerWidth = width - 2 * MenuPage.PADDING;
        int innerHeight = height - PagePanel.STRIP_HEIGHT - 2 * MenuPage.PADDING;
        int viewWidth = wide ? innerWidth - LINES_WIDTH - LINES_GAP : innerWidth;
        int viewHeight = wide ? innerHeight : innerWidth + MapView.TEXT_HEIGHT;
        int linesLeft = wide ? innerLeft + viewWidth + LINES_GAP : innerLeft;
        int linesTop = wide ? innerTop : innerTop + viewHeight;

        page.addPanel(shared.getTexts().get(GameText.MULTIPLAYER_DETAILS), left, top, width, height);

        this.mapView = page.add(new MapView(shared), innerLeft, innerTop, viewWidth, viewHeight);

        this.mapView.setNotice(shared.getTexts().get(GameText.MULTIPLAYER_CHOOSE));

        page.addPainted(this::paintDetails, linesLeft, linesTop, innerLeft + innerWidth - linesLeft, innerTop + innerHeight - linesTop);
    }

    /**
     * Draws the host of the chosen room, its members and its places, how many places are for observers, and its state.
     */
    private void paintDetails(@NotNull Canvas canvas, float x, float y, float width, float height) {
        GameTexts texts = this.getShared().getTexts();
        InterfaceScale scale = this.getScale();
        Font font = this.getShared().getMenuSkin().getBodyFont(scale);
        FoundRoom<A> room = this.chosen;

        if (room == null) {
            return;
        }

        RoomDescription description = room.getDescription();
        MapModel map = this.findMap(room);
        int observers = map == null ? 0 : Math.max(description.getCapacity() - MapDetailsUtils.countPlayers(map), 0);
        List<GameText> captions = List.of(GameText.MULTIPLAYER_HOST, GameText.MULTIPLAYER_PLAYERS, GameText.MULTIPLAYER_OBSERVERS,
                                          GameText.MULTIPLAYER_STATE);
        List<String> values = List.of(description.getHostName(), description.getMemberCount() + COUNT_SEPARATOR + description.getCapacity(),
                                      map == null ? UNKNOWN : Integer.toString(observers),
                                      RoomTextUtils.describeState(texts, room));

        for (int index = 0; index < captions.size(); index++) {
            float top = y + scale.of(index * LINE_HEIGHT);

            DrawUtils.drawShadowed(canvas, font, texts.get(captions.get(index)), x, top, 1, PaletteUtils.TEXT_SECONDARY);
            DrawUtils.drawRight(canvas, font, values.get(index), x + width, top, 1, PaletteUtils.TEXT);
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
        RoomSource<A> current = this.requireSource();
        MenuPage page = new MenuPage(this.name, this.getTheme(), current.getTitle());

        this.addName(page, texts, current.findAccountName());
        this.fillPage(page);

        Button leave = page.addBack(texts.get(GameText.MULTIPLAYER_BACK));
        Button join = page.addAction(texts.get(GameText.MULTIPLAYER_JOIN));
        Button create = page.addAction(texts.get(GameText.MULTIPLAYER_CREATE));
        Button refresh = page.addAction(texts.get(GameText.MULTIPLAYER_REFRESH));
        Label line = page.addFooterLine(new Label(current.getStatus()));
        TableBox shown = Objects.requireNonNull(this.table, "The page has no table of rooms.");
        UiLayer menu = page.build();
        LayerController controller = menu.getController();

        this.status       = line;
        this.createButton = create;
        this.joinButton   = join;

        join.setDefault(true);

        controller.bind(shown).onChanged(box -> this.chooseSelected()).onActivated(box -> this.joinChosen());
        controller.bind(refresh).onActivated(button -> this.requireSource().refresh());
        controller.bind(create).onActivated(button -> this.askForRoom());
        controller.bind(join).onActivated(button -> this.joinChosen());
        controller.bind(leave).onActivated(button -> this.leave(this.back));

        this.bind(controller);

        this.showRooms();

        return menu;
    }

    private void addName(@NotNull MenuPage page, @NotNull GameTexts texts, @Nullable String accountName) {
        int right = MenuPage.LEFT + MenuPage.INNER_WIDTH;
        int top = (MenuPage.HEADER_HEIGHT - MenuForm.ROW_HEIGHT) / 2;

        this.nameInput = null;

        if (accountName != null) {
            Heading account = page.add(new Heading(accountName, Heading.Level.SECTION), right - 2 * NAME_WIDTH, 0, 2 * NAME_WIDTH,
                                       MenuPage.HEADER_HEIGHT);

            account.setTextAlignment(TextAlignment.RIGHT);

            return;
        }

        Heading caption = page.add(new Heading(texts.get(GameText.MULTIPLAYER_NAME), Heading.Level.CAPTION),
                                   right - NAME_WIDTH - NAME_GAP - NAME_CAPTION_WIDTH, top, NAME_CAPTION_WIDTH, MenuForm.ROW_HEIGHT);
        TextInput input = page.add(new TextInput(SmogfrontOptions.MAXIMUM_NAME_LENGTH), right - NAME_WIDTH, top, NAME_WIDTH, MenuForm.ROW_HEIGHT);

        caption.setTextAlignment(TextAlignment.RIGHT);
        input.setText(this.getShared().getOptions().getPlayerName());

        this.nameInput = input;
    }

    private @NotNull RoomSource<A> requireSource() {
        return Objects.requireNonNull(this.source, "The scene is not open.");
    }


    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Creates the source of the rooms, which starts to search, then the layer of the menu.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        this.openSource();

        super.open(context);
    }

    /**
     * Closes the source and creates it again.
     */
    private void openSource() {
        this.closeSource();

        this.source = this.createSource(this.factory, this.rules);
        this.rooms  = List.of();
        this.chosen = null;
    }

    private void closeSource() {
        RoomSource<A> current = this.source;

        this.source = null;

        if (current != null) {
            IgnoreException.execute(
                    current::close
            );
        }
    }

    /**
     * Updates the scene at the supplied time.
     * <p>
     * Runs the music, carries out the work of the source, and shows its status and its rooms when they changed; the chosen room stays chosen
     * while it is listed.
     *
     * @param time the client time in milliseconds
     */
    @Override
    public void update(long time) {
        super.update(time);

        RoomSource<A> current = this.source;
        Label line = this.status;
        Button create = this.createButton;
        Button join = this.joinButton;

        if (current == null || line == null || create == null || join == null) {
            return;
        }

        current.update();

        String currentStatus = current.getStatus();

        if (!currentStatus.equals(line.getText())) {
            line.setText(currentStatus);
        }

        this.chooseSelected();

        this.rooms = this.selectRooms(current.getRooms());

        this.showRooms();

        create.setEnabled(current.isReady());
        join.setEnabled(current.isReady() && this.chosen != null);
    }

    /**
     * Shows the rooms in the table if their rows changed, and the map of the chosen room, which stays chosen while it is listed.
     */
    private void showRooms() {
        TableBox shown = this.table;
        List<TableRow> created = this.createRows();
        int selection = TableBox.NO_SELECTION;
        FoundRoom<A> before = this.chosen;

        for (int index = 0; index < this.rooms.size() && before != null; index++) {
            if (isSameRoom(this.rooms.get(index), before)) {
                selection = index;
            }
        }

        this.chosen = selection != TableBox.NO_SELECTION ? this.rooms.get(selection) : null;

        if (shown != null && (!created.equals(shown.getRows()) || shown.getSelection() != selection)) {
            shown.setRows(created);
            shown.setSelection(selection);
        }

        this.showMap();
    }

    private @NotNull List<@NotNull TableRow> createRows() {
        GameTexts texts = this.getShared().getTexts();
        List<TableRow> created = new ArrayList<>(this.rooms.size());

        for (FoundRoom<A> room : this.rooms) {
            RoomDescription description = room.getDescription();
            List<String> cells = List.of(description.getRoomName(), description.getHostName(), texts.getMapName(description.getMapName()),
                                         description.getMemberCount() + COUNT_SEPARATOR + description.getCapacity(),
                                         RoomTextUtils.describeState(texts, room));

            created.add(new TableRow(cells, room.isJoinable() ? JOINABLE_COLOR : OTHER_COLOR, room.getLatencyEstimate().getLatencyClass()));
        }

        return created;
    }

    /**
     * Shows the map of the chosen room, if this machine has one of its name.
     */
    private void showMap() {
        FoundRoom<A> room = this.chosen;
        MapView view = this.mapView;

        if (view != null) {
            view.setMap(room == null ? null : this.findMap(room));
        }
    }

    /**
     * Finds the map of a room by its name among the maps of this machine.
     */
    private @Nullable MapModel findMap(@NotNull FoundRoom<A> room) {
        SmogfrontClient shared = this.getShared();

        for (MapReference reference : shared.getMaps().getReferences()) {
            MapModel model = shared.getMaps().getCatalog().require(reference);

            if (model.getName().equals(room.getDescription().getMapName())) {
                return model;
            }
        }

        return null;
    }

    /**
     * Chooses the room whose row is selected in the table.
     */
    private void chooseSelected() {
        TableBox shown = this.table;
        int row = shown == null ? TableBox.NO_SELECTION : shown.getSelection();

        this.chosen = row >= 0 && row < this.rooms.size() ? this.rooms.get(row) : null;
    }

    /**
     * Keeps the typed name in the options and returns the name of the person at this machine.
     */
    private @NotNull String keepName() {
        SmogfrontOptions options = this.getShared().getOptions();
        TextInput input = this.nameInput;
        String before = options.getPlayerName();

        if (input != null) {
            options.setPlayerName(input.getText());
        }

        if (!options.getPlayerName().equals(before)) {
            try {
                options.save();
            } catch (IOException exception) {
                LOGGER.warning("OPTIONS NOT STORED: {0}", exception.getMessage());
            }
        }

        return options.getPlayerName();
    }

    private void askForRoom() {
        String player = this.keepName();

        if (this.requireSource().isReady()) {
            CreateRoomPopupUtils.open(this.getShared(), this.getShared().getTexts().format(GameText.MULTIPLAYER_ROOM_NAME, player),
                                      (roomName, password, map, observers) -> this.enter(
                                              roomName,
                                              current -> current.host(player, roomName, password, map, observers),
                                              GameText.MULTIPLAYER_NOT_OPENED
                                      ));
        }
    }

    /**
     * Joins the chosen room: a room this machine cannot join shows why instead, and a private one asks for its password first.
     */
    private void joinChosen() {
        FoundRoom<A> room = this.chosen;
        String player = this.keepName();

        if (room == null || !this.requireSource().isReady()) {
            return;
        }

        if (!room.isJoinable()) {
            MessagePopupUtils.show(this.getShared(), RoomTextUtils.describeRefusal(this.getShared().getTexts(), room), null);
        } else if (room.isPrivate()) {
            PasswordPopupUtils.open(this.getShared(), room.getDescription().getRoomName(), password -> this.join(room, player, password));
        } else {
            this.join(room, player, "");
        }
    }

    private void join(@NotNull FoundRoom<A> room, @NotNull String player, @NotNull String password) {
        this.enter(room.getDescription().getRoomName(), current -> current.join(player, room, password), GameText.MULTIPLAYER_NOT_JOINED);
    }

    /**
     * Opens or joins a room and changes to its screen; a failure shows a message and creates the source again.
     */
    private void enter(@NotNull String roomName, @NotNull RoomOpener<A> opener, @NotNull GameText failure) {
        RoomSource<A> current = this.source;

        if (current == null || !current.isReady()) {
            return;
        }

        try {
            this.leave(new RoomScene<>(this.getShared(), this.title, this, opener.open(current), roomName));
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            LOGGER.warning("ROOM NOT ENTERED: {0}", exception.getMessage());
            MessagePopupUtils.show(this.getShared(), this.getShared().getTexts().get(failure), null);

            this.openSource();
        }
    }

    private void leave(@NotNull ClientScene next) {
        this.keepName();
        this.getShared().getClient().getScenes().replace(next);
    }


    /**
     * Closes the scene and releases what it holds. A switcher closes a scene it opened when the scene is left or the switcher closes, and the
     * retained scene only when the switcher closes, also if it never opened it. It closes no other scene it never opened.
     * <p>
     * Drops the layer of the menu and closes the source of the rooms.
     */
    @Override
    public void close() {
        super.close();

        this.closeSource();

        this.nameInput    = null;
        this.status       = null;
        this.table        = null;
        this.mapView      = null;
        this.createButton = null;
        this.joinButton   = null;
    }
}
