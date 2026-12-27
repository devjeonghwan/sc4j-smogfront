package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.text.TextCutUtils;
import org.fogofwarlabs.sc4j.engine.client.ui.UiKey;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Lists maps, each on a row with its plan, its name, its number of players and its size. A press chooses the map under the pointer, a second
 * press on the chosen map soon after activates the list, the keys move the choice, and the wheel or the bar at the right scrolls a list that
 * is longer than the widget.
 */
public final class MapList extends Widget {
    /**
     * The height of a row at the scale {@code 1}.
     */
    public static final int ROW_HEIGHT = 58;
    /**
     * The choice of a list without a chosen map.
     */
    public static final int NO_SELECTION = -1;

    private static final long SECOND_PRESS_TIME = 400;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private static final float PLAN_SIZE = 46;
    private static final float PLAN_INSET = 6;
    private static final float TEXT_GAP = 12;
    private static final float ROW_GAP = 2;
    private static final float BAR_WIDTH = 6;
    private static final float BAR_ROOM = 12;
    private static final float SHADOW_OFFSET = 1;
    private static final float HALF = 0.5f;

    private static final int GROOVE_COLOR = 0x0A0806E0;
    private static final int THUMB_COLOR = 0x6A5A44FF;

    private static final @NotNull String SEPARATOR = "    ";

    private final @NotNull SmogfrontClient shared;
    private final @NotNull StringBuilder shown;

    private @NotNull List<@NotNull MapModel> maps;
    private int selection;

    private float scroll;
    private boolean barHeld;
    private int hoveredRow;

    private int pressedRow;
    private long pressTime;

    /**
     * Creates a {@link MapList} instance without maps.
     *
     * @param shared the shared services of the game's scenes
     */
    public MapList(@NotNull SmogfrontClient shared) {
        this.shared = shared;
        this.shown  = new StringBuilder();

        this.maps      = List.of();
        this.selection = NO_SELECTION;

        this.scroll     = 0;
        this.barHeld    = false;
        this.hoveredRow = NO_SELECTION;

        this.pressedRow = NO_SELECTION;
        this.pressTime  = NEVER;
    }

    /**
     * @return the index of the chosen map, or {@link #NO_SELECTION}
     */
    public int getSelection() {
        return this.selection;
    }

    /**
     * Sets the maps and the chosen one, and scrolls to it.
     *
     * @param maps      the maps
     * @param selection the index of the chosen map, or {@link #NO_SELECTION}
     */
    public void setMaps(@NotNull List<@NotNull MapModel> maps, int selection) {
        this.maps      = List.copyOf(maps);
        this.selection = selection;
        this.scroll    = 0;

        this.showSelection();
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }

    /**
     * @return {@code true} if the widget takes the focus, {@code false} otherwise
     */
    @Override
    public boolean isFocusable() {
        return true;
    }

    private float getScale() {
        return this.getTheme().getSize(InterfaceThemeUtils.SCALE);
    }

    private float getMaximumScroll() {
        return Math.max(0, this.maps.size() * ROW_HEIGHT * this.getScale() - this.getHeight());
    }

    private float getThumbHeight() {
        return this.getHeight() * this.getHeight() / (this.getHeight() + this.getMaximumScroll());
    }

    private int findRow(float x, float y) {
        int row = (int) ((y + this.scroll) / (ROW_HEIGHT * this.getScale()));

        return x >= 0 && x < this.getWidth() && y >= 0 && y < this.getHeight() && row < this.maps.size() ? row : NO_SELECTION;
    }


    private void scrollTo(float position) {
        this.scroll = Math.clamp(position, 0, this.getMaximumScroll());
    }

    private void showSelection() {
        float rowHeight = ROW_HEIGHT * this.getScale();

        if (this.selection != NO_SELECTION) {
            float top = this.selection * rowHeight;

            this.scrollTo(Math.min(Math.max(this.scroll, top + rowHeight - this.getHeight()), top));
        }
    }

    private void choose(int row) {
        if (row != this.selection) {
            this.selection = row;

            this.showSelection();
            this.reportChanged();
        }
    }

    private void dragBar(float y) {
        float height = this.getHeight();
        float thumb = this.getThumbHeight();

        this.scrollTo((y - thumb * HALF) / (height - thumb) * this.getMaximumScroll());
    }


    /**
     * Called when a left press goes to the widget.
     * <p>
     * Takes the bar, or chooses the map under the pointer. The press does not activate the list.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        this.barHeld    = this.getMaximumScroll() > 0 && x >= this.getWidth() - BAR_ROOM * this.getScale();
        this.pressedRow = NO_SELECTION;

        if (this.barHeld) {
            this.dragBar(y);

            return false;
        }

        int row = this.findRow(x, y);

        if (row != NO_SELECTION) {
            this.pressedRow = row == this.selection ? row : NO_SELECTION;

            this.choose(row);
        }

        return false;
    }

    /**
     * Called when the pointer moves while the widget holds the press.
     * <p>
     * Scrolls with a held bar.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onDragged(float x, float y) {
        if (this.barHeld) {
            this.dragBar(y);
        }
    }

    /**
     * Called when the press of the widget is released, on the widget or elsewhere. The widget no longer holds the press ({@link #isPressed}).
     * <p>
     * The second press on the chosen map within {@value #SECOND_PRESS_TIME} milliseconds activates the list.
     *
     * @param x      the x relative to the widget
     * @param y      the y relative to the widget
     * @param inside {@code true} if the release lies on the widget (a press there would go to it), {@code false} if it lies elsewhere
     * @return {@code true} if a release on the widget activates it (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onReleased(float x, float y, boolean inside) {
        long now = this.shared.getClient().getTime();
        boolean second = inside && !this.barHeld && this.pressedRow != NO_SELECTION && now - this.pressTime <= SECOND_PRESS_TIME;

        this.barHeld   = false;
        this.pressTime = second ? NEVER : now;

        return second;
    }

    /**
     * Called when the pointer moves over the widget while it is hovered and holds no press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onPointerMoved(float x, float y) {
        this.hoveredRow = this.findRow(x, y);
    }

    /**
     * Activates the widget: a released press, Enter on the focused widget or its hotkey.
     * <p>
     * Does nothing, so that Enter runs the default button of the menu.
     *
     * @return {@code true} if the layer reports the activation, {@code false} otherwise
     */
    @Override
    public boolean activate() {
        return false;
    }

    /**
     * Takes a key while the widget has the focus.
     * <p>
     * Up and down move the choice, Home and End move it to the first and the last map.
     *
     * @param key the key
     * @return {@code true} if the widget used the key, {@code false} to let the layer handle it
     */
    @Override
    public boolean handleKey(@NotNull UiKey key) {
        int last = this.maps.size() - 1;

        if (last < 0) {
            return false;
        }

        switch (key) {
            case UP -> this.choose(Math.max(this.selection - 1, 0));
            case DOWN -> this.choose(Math.min(this.selection + 1, last));
            case HOME -> this.choose(0);
            case END -> this.choose(last);
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * Takes wheel steps while the widget is hovered or focused.
     * <p>
     * Scrolls the list by a row a step.
     *
     * @param steps the steps, positive toward the end
     * @return {@code true} if the widget used the steps, {@code false} otherwise
     */
    @Override
    public boolean handleWheel(int steps) {
        this.scrollTo(this.scroll + steps * ROW_HEIGHT * this.getScale());

        return true;
    }


    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float rowHeight = ROW_HEIGHT * scale;
        float height = this.getHeight();
        boolean scrolling = this.getMaximumScroll() > 0;
        float width = this.getWidth() - (scrolling ? BAR_ROOM * scale : 0);

        canvas.setClip((int) x, (int) y, (int) this.getWidth(), (int) height);

        for (int row = 0; row < this.maps.size(); row++) {
            float rowTop = y + row * rowHeight - this.scroll;

            if (rowTop + rowHeight > y && rowTop < y + height) {
                this.drawRow(canvas, theme, scale, row, x, rowTop, width, rowHeight - ROW_GAP * scale);
            }
        }

        canvas.setClip(0, 0, -1, -1);

        if (scrolling) {
            float thumb = this.getThumbHeight();
            float barLeft = x + this.getWidth() - BAR_WIDTH * scale;
            float thumbTop = y + (height - thumb) * this.scroll / this.getMaximumScroll();

            canvas.fillRectangle(barLeft, y, BAR_WIDTH * scale, height, GROOVE_COLOR);
            canvas.fillRectangle(barLeft, thumbTop, BAR_WIDTH * scale, thumb, this.barHeld ? PaletteUtils.AMBER : THUMB_COLOR);
        }
    }

    private void drawRow(@NotNull Canvas canvas, @NotNull Theme theme, float scale, int row, float x, float y, float width, float height) {
        MapModel map = this.maps.get(row);
        GameTexts texts = this.shared.getTexts();
        MenuSkin skin = this.shared.getMenuSkin();
        Font nameFont = theme.get(InterfaceThemeUtils.NAME_FONT);
        Font font = theme.get(Widget.FONT);
        boolean chosen = row == this.selection;
        boolean marked = chosen || this.isHovered() && row == this.hoveredRow;
        float inset = PLAN_INSET * scale;
        float size = PLAN_SIZE * scale;
        float textLeft = x + inset + size + TEXT_GAP * scale;
        float textTop = y + (height - nameFont.getLineHeight() - font.getLineHeight()) * HALF;
        String details = texts.format(GameText.MAP_PLAYERS, MapDetailsUtils.countPlayers(map)) + SEPARATOR + MapDetailsUtils.describeSize(map);

        DrawUtils.drawListRow(canvas, x, y, width, height, scale, chosen, marked ? 1 : 0);
        skin.getPreview(map).draw(canvas, skin.getTextures(), x + inset, y + (height - size) * HALF, size, List.of(), List.of(), font);

        this.shown.setLength(0);
        this.shown.append(texts.getMapName(map.getName()));
        TextCutUtils.cut(nameFont, this.shown, x + width - inset - textLeft);

        DrawUtils.drawShadowed(canvas, nameFont, this.shown, textLeft, textTop, SHADOW_OFFSET * scale,
                               marked ? PaletteUtils.AMBER_BRIGHT : PaletteUtils.TEXT);
        DrawUtils.drawShadowed(canvas, font, details, textLeft, textTop + nameFont.getLineHeight(), SHADOW_OFFSET * scale,
                               PaletteUtils.TEXT_SECONDARY);
    }
}
