package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuScene;
import org.fogofwarlabs.sc4j.smogfront.editor.tool.*;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Shows the map editor: the workspace ({@link EditorWorkspace}) over the whole surface, built again when the interface scale or the language
 * changes, and the view of the edited map ({@link EditorView}), opened again when another map is edited. What the editor works on lives in the
 * session ({@link EditorSession}), which outlasts test plays and visits to the title; the tools ({@code editor/tool}) do what the map's input
 * asks, and the commands beyond the map are the editor's actions ({@link EditorActions}).
 */
public final class EditorScene extends MenuScene {
    private static final int DEFAULT_SIZE = 96;
    private static final int DEFAULT_PLAYERS = 2;

    private final @NotNull EditorSession session;
    private final @NotNull EditorActions actions;
    private final @NotNull Map<@NotNull EditorTool, @NotNull MapTool> tools;

    private @Nullable EditorView view;
    private @Nullable EditorMap viewMap;

    private @Nullable EditorWorkspace workspace;

    private boolean fitPending;
    private float @Nullable [] savedView;
    private @Nullable EditorMap savedViewMap;

    /**
     * Creates an {@link EditorScene} instance with a new map.
     *
     * @param shared the shared services of the game's scenes
     * @param title  the scene the editor returns to when it exits
     */
    public EditorScene(@NotNull SmogfrontClient shared, @NotNull ClientScene title) {
        super(shared);

        EditorMapCodec codec = new EditorMapCodec(shared.getContent().getSchema(), shared.getMaps().getFormat());
        EditorTexts texts = EditorTexts.of(shared.getClient().getRun().getContext().getLocale());
        EditorMap blank = EditorSession.createBlank(shared.getContent(), codec,
                                                    texts.get(EditorText.NEW_NAME), BlankMapUtils.TILESETS.getFirst(), DEFAULT_SIZE, DEFAULT_PLAYERS);

        this.session = new EditorSession(shared.getContent(), codec, texts, blank);
        this.actions = new EditorActions(shared, this.session, this, title);
        this.tools   = new EnumMap<>(EditorTool.class);

        this.view    = null;
        this.viewMap = null;

        this.workspace = null;

        this.fitPending   = false;
        this.savedView    = null;
        this.savedViewMap = null;

        this.tools.put(EditorTool.SELECT, new SelectTool(this.session));
        this.tools.put(EditorTool.GROUND, new GroundTool(this.session));
        this.tools.put(EditorTool.SMOG, new SmogTool(this.session));
        this.tools.put(EditorTool.UNITS, UnitTool.createUnits(this.session));
        this.tools.put(EditorTool.OBJECTS, UnitTool.createObjects(this.session));
        this.tools.put(EditorTool.DECALS, new DecalTool(this.session));
        this.tools.put(EditorTool.STARTS, new StartTool(this.session));
        this.tools.put(EditorTool.LOCATIONS, new LocationTool(this.session));
    }


    /**
     * @return the session of the editor
     */
    public @NotNull EditorSession getSession() {
        return this.session;
    }


    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Creates the workspace and opens the view of the edited map.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        super.open(context);

        this.ensureView();
    }

    /**
     * Opens the view of the edited map if it has none yet or shows another map; the view then shows the map whole, or the part it showed when the
     * editor closed for a test play.
     */
    private void ensureView() {
        EditorMap map = this.session.getMap();

        if (this.view != null && this.viewMap == map) {
            return;
        }

        try {
            this.getShared().getSprites().awaitResident();

            EditorView created = new EditorView(this.getShared(), map);

            this.closeView();

            this.view       = created;
            this.viewMap    = map;
            this.fitPending = true;
        } catch (IOException exception) {
            this.viewMap = map;

            this.session.setMessage(this.session.getTexts().format(EditorText.OPEN_FAILED, exception.getMessage()));
        }
    }

    private void closeView() {
        EditorView current = this.view;

        this.view = null;

        if (current != null) {
            current.close();
        }
    }

    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu ({@link #getScale}, {@link #getTheme}); called
     * each time the scene opens and when the scale or the language changes. The menu keeps what the person chose outside the layer, so that a
     * new layer shows it.
     * <p>
     * The layer is the workspace of the editor.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        EditorWorkspace former = this.workspace;

        if (former != null) {
            former.dispose();
        }

        this.session.setTexts(EditorTexts.of(shared.getClient().getRun().getContext().getLocale()));

        EditorWorkspace created = new EditorWorkspace(shared, new EditorSkin(shared, this.getScale()), this.session, this.actions,
                                                      this.tools::get, () -> this.view);

        this.workspace = created;

        this.actions.setWorkspace(created);

        return created;
    }

    /**
     * Draws the scene: the workspace over the whole surface, with the view of the map in its middle.
     *
     * @param surface the surface
     */
    @Override
    public void draw(@NotNull Canvas surface) {
        UiLayer layer = this.requireLayer();

        this.ensureView();
        this.getShared().getResidency().beginFrame();

        layer.place(surface.getWidth(), surface.getHeight());

        if (this.fitPending && this.workspace != null) {
            float[] saved = this.savedView;

            if (saved != null && this.savedViewMap == this.viewMap) {
                this.workspace.getMapArea().restoreView(saved);
            } else {
                this.workspace.getMapArea().fitMap();
            }

            this.fitPending   = false;
            this.savedView    = null;
            this.savedViewMap = null;
        }

        layer.draw(surface);

        this.actions.offerRecovery();
        this.actions.keepRecovery();

        this.getShared().getResidency().endFrame();
    }

    /**
     * Handles an input event while the scene is current and no layer over it took the event. The workspace takes every event.
     *
     * @param event the event
     * @return {@code true} if the scene used the event, {@code false} otherwise
     */
    @Override
    public boolean handleInput(@NotNull InputEvent event) {
        return this.requireLayer().handleInput(event);
    }

    /**
     * Closes the scene and releases what it holds. A switcher closes a scene it opened when the scene is left or the switcher closes, and the
     * retained scene only when the switcher closes, also if it never opened it. It closes no other scene it never opened.
     * <p>
     * Ends the action of every tool, keeps the shown part of the map for the next opening, and drops the workspace and the view of the map.
     */
    @Override
    public void close() {
        super.close();

        for (MapTool tool : this.tools.values()) {
            tool.cancel();
        }

        EditorWorkspace former = this.workspace;

        this.workspace = null;

        this.actions.setWorkspace(null);

        if (former != null) {
            this.savedView    = former.getMapArea().saveView();
            this.savedViewMap = this.viewMap;

            former.dispose();
        }

        this.closeView();

        this.viewMap = null;
    }
}
