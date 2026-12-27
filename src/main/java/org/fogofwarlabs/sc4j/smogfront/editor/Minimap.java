package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.render.TextureSampling;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.client.GroundColors;
import org.fogofwarlabs.sc4j.smogfront.client.menu.SetupScene;
import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorWidget;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Shows the whole edited map small: the ground in the colours of its tileset, the smog tinted, the starts and units in their players' colours
 * and the part the view shows as a frame. A click or drag moves the view there. The picture is built again after the map changed, at most a few
 * times a second.
 */
public final class Minimap extends EditorWidget implements AutoCloseable {
    private static final long REBUILD_INTERVAL = 150;

    private static final int FALLBACK_GROUND = 0xFF4A443C;
    private static final int SMOG_COLOR = 0xFFA08A58;
    private static final int SMOG_MIX_PER_LEVEL = 7;
    private static final int NEUTRAL_COLOR = 0xB8B0A4FF;
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;

    private static final int CHANNEL_MASK = 0xFF;
    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;
    private static final int OPAQUE = 0xFF000000;
    private static final int PERCENT = 100;
    private static final int COLOR_MASK = 0xFFFFFF00;
    private static final int OPAQUE_ALPHA = 0xFF;

    private static final float UNIT_DOT = 2;
    private static final float START_MARK = 5;
    private static final float HALF = 0.5f;

    /**
     * Moves the view of the map.
     */
    @FunctionalInterface
    public interface Navigator {
        /**
         * Centres the view on a world position.
         *
         * @param worldX the world x
         * @param worldY the world y
         */
        void centerOn(float worldX, float worldY);
    }

    private static int mix(int color, int other, int percent) {
        int red = mixChannel(color >>> RED_SHIFT, other >>> RED_SHIFT, percent);
        int green = mixChannel(color >>> GREEN_SHIFT, other >>> GREEN_SHIFT, percent);
        int blue = mixChannel(color, other, percent);

        return OPAQUE | red << RED_SHIFT | green << GREEN_SHIFT | blue;
    }

    private static int mixChannel(int channel, int other, int percent) {
        return ((channel & CHANNEL_MASK) * (PERCENT - percent) + (other & CHANNEL_MASK) * percent) / PERCENT;
    }

    private final @NotNull EditorSession session;
    private final @NotNull Function<@NotNull String, @Nullable GroundColors> colors;
    private final @NotNull Supplier<@Nullable WorldArea> shown;
    private final @NotNull Navigator navigator;

    private @Nullable Texture texture;
    private @Nullable EditorMap builtMap;
    private int builtRevision;
    private long builtTime;

    /**
     * Creates a {@link Minimap} instance.
     *
     * @param skin      the skin
     * @param session   the session
     * @param colors    gives the ground colours of a tileset
     * @param shown     gives the part of the world the view shows
     * @param navigator moves the view
     */
    public Minimap(@NotNull EditorSkin skin, @NotNull EditorSession session, @NotNull Function<@NotNull String, @Nullable GroundColors> colors,
                   @NotNull Supplier<@Nullable WorldArea> shown, @NotNull Navigator navigator) {
        super(skin);

        this.session   = session;
        this.colors    = colors;
        this.shown     = shown;
        this.navigator = navigator;

        this.texture       = null;
        this.builtMap      = null;
        this.builtRevision = -1;
        this.builtTime     = 0;
    }


    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    /**
     * Called when a left press goes to the widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        this.navigate(x, y);

        return false;
    }

    /**
     * Called when the pointer moves while the widget holds the press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onDragged(float x, float y) {
        this.navigate(x, y);
    }

    /**
     * Called when the press of the widget is released, on the widget or elsewhere. The widget no longer holds the press ({@link #isPressed}).
     *
     * @param x      the x relative to the widget
     * @param y      the y relative to the widget
     * @param inside {@code true} if the release lies on the widget (a press there would go to it), {@code false} if it lies elsewhere
     * @return {@code true} if a release on the widget activates it (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onReleased(float x, float y, boolean inside) {
        return false;
    }

    private void navigate(float x, float y) {
        float[] frame = this.findFrame();
        GridTopology grid = this.session.getMap().getTileGrid();
        float worldX = (x - frame[0]) / frame[2] * grid.getWorldWidth();
        float worldY = (y - frame[1]) / frame[3] * grid.getWorldHeight();

        this.navigator.centerOn(Math.clamp(worldX, 0, grid.getWorldWidth()), Math.clamp(worldY, 0, grid.getWorldHeight()));
    }

    /**
     * Finds the rectangle the map takes in the widget, relative to it: the map keeps its shape and stands in the middle.
     */
    private float @NotNull [] findFrame() {
        GridTopology grid = this.session.getMap().getTileGrid();
        float scale = Math.min(this.getWidth() / grid.getColumnCount(), this.getHeight() / grid.getRowCount());
        float width = grid.getColumnCount() * scale;
        float height = grid.getRowCount() * scale;

        return new float[]{(this.getWidth() - width) * HALF, (this.getHeight() - height) * HALF, width, height};
    }

    private void rebuild(@NotNull Canvas canvas) {
        EditorMap map = this.session.getMap();
        GridTopology grid = map.getTileGrid();
        GroundColors ground = this.colors.apply(map.getTilesetName());
        CellLayer smog = map.findLayer(EditorMapCodec.SMOG_LAYER);
        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();
        int[] pixels = new int[columns * rows];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int color = ground != null ? ground.getColor(map.getGround(column, row)) : FALLBACK_GROUND;
                int level = smog != null ? smog.get(column, row) : 0;

                pixels[row * columns + column] = level > 0 ? mix(color, SMOG_COLOR, level * SMOG_MIX_PER_LEVEL) : color;
            }
        }

        this.close();

        this.texture       = canvas.uploadTexture(columns, rows, pixels, TextureSampling.NEAREST);
        this.builtMap      = map;
        this.builtRevision = this.session.getRevision();
        this.builtTime     = System.currentTimeMillis();
    }

    /**
     * Draws the widget itself, without its children: the picture of the map, the units and starts and the frame of the view.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorMap map = this.session.getMap();
        long now = System.currentTimeMillis();
        boolean stale = this.builtRevision != this.session.getRevision() && now - this.builtTime >= REBUILD_INTERVAL;

        if (this.texture == null || this.builtMap != map || stale) {
            this.rebuild(canvas);
        }

        float[] frame = this.findFrame();
        float left = Math.round(x + frame[0]);
        float top = Math.round(y + frame[1]);
        float width = Math.round(frame[2]);
        float height = Math.round(frame[3]);
        GridTopology grid = map.getTileGrid();
        float scaleX = width / grid.getWorldWidth();
        float scaleY = height / grid.getWorldHeight();
        Texture current = this.texture;

        canvas.fillRectangle(x, y, this.getWidth(), this.getHeight(), EditorSkin.FIELD);

        if (current != null) {
            canvas.drawTexture(current, left, top, width, height, OPAQUE_WHITE);
        }

        float dot = this.getSkin().of(UNIT_DOT);

        for (PreplacedUnit unit : map.getUnits()) {
            int owner = unit.getOwnerSlotIndex();
            int color = owner == map.getNeutralSlot() ? NEUTRAL_COLOR : SetupScene.getColor(owner) & COLOR_MASK | OPAQUE_ALPHA;

            canvas.fillRectangle(left + unit.getX() * scaleX - dot * HALF, top + unit.getY() * scaleY - dot * HALF, dot, dot, color);
        }

        float mark = this.getSkin().of(START_MARK);

        for (StartLocation start : map.getStartLocations()) {
            int color = SetupScene.getColor(start.getSlotIndex()) & COLOR_MASK | OPAQUE_ALPHA;
            float markLeft = Math.round(left + start.getX() * scaleX - mark * HALF);
            float markTop = Math.round(top + start.getY() * scaleY - mark * HALF);

            canvas.fillRectangle(markLeft, markTop, mark, mark, color);
            this.getSkin().drawFrame(canvas, markLeft, markTop, mark, mark, this.getSkin().getLine(), EditorSkin.WORKSPACE);
        }

        WorldArea view = this.shown.get();

        if (view != null) {
            float viewLeft = Math.max(left, Math.round(left + view.getLeft() * scaleX));
            float viewTop = Math.max(top, Math.round(top + view.getTop() * scaleY));
            float viewRight = Math.min(left + width, Math.round(left + view.getRight() * scaleX));
            float viewBottom = Math.min(top + height, Math.round(top + view.getBottom() * scaleY));

            if (viewRight > viewLeft && viewBottom > viewTop) {
                this.getSkin().drawFrame(canvas, viewLeft, viewTop, viewRight - viewLeft, viewBottom - viewTop,
                                         this.getSkin().getLine(), EditorSkin.TEXT);
            }
        }

        this.getSkin().drawFrame(canvas, x, y, this.getWidth(), this.getHeight(), this.getSkin().getLine(), EditorSkin.LINE);
    }


    /**
     * Frees the picture of the map.
     */
    @Override
    public void close() {
        Texture current = this.texture;

        this.texture = null;

        if (current != null) {
            current.close();
        }
    }
}
