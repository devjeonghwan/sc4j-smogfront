package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.smogfront.client.ui.Heading;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PagePanel;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaintedArea;
import org.jetbrains.annotations.NotNull;

/**
 * Builds the layer of a menu that fills the window: a header with the title, the content with its panels, and a footer with the way back at the
 * left and the actions at the right.
 * <p>
 * A page is laid out on {@value #WIDTH} x {@value #HEIGHT} units at the scale {@code 1}; every position and size it takes is in these units, from
 * the page's top left corner, and is laid out at the scale of its theme.
 */
public final class MenuPage {
    private static final int CONTENT_GAP = 16;

    /**
     * The width of a page.
     */
    public static final int WIDTH = InterfaceScale.BASE_WIDTH;
    /**
     * The height of a page.
     */
    public static final int HEIGHT = InterfaceScale.BASE_HEIGHT;
    /**
     * The height of the header.
     */
    public static final int HEADER_HEIGHT = 72;
    /**
     * The height of the footer.
     */
    public static final int FOOTER_HEIGHT = 72;
    /**
     * The left edge of the content.
     */
    public static final int LEFT = 40;
    /**
     * The width of the content.
     */
    public static final int INNER_WIDTH = WIDTH - 2 * LEFT;
    /**
     * The top edge of the content.
     */
    public static final int TOP = HEADER_HEIGHT + CONTENT_GAP;
    /**
     * The height of the content.
     */
    public static final int INNER_HEIGHT = HEIGHT - FOOTER_HEIGHT - CONTENT_GAP - TOP;
    /**
     * The gap between panels.
     */
    public static final int GAP = 16;
    /**
     * The space between the edge of a panel and what it holds.
     */
    public static final int PADDING = 14;
    /**
     * The width of a button of the footer.
     */
    public static final int BUTTON_WIDTH = 200;

    private static final int TITLE_WIDTH = 700;
    private static final int BUTTON_TOP = HEIGHT - FOOTER_HEIGHT + (FOOTER_HEIGHT - MenuForm.BUTTON_HEIGHT) / 2;

    private final @NotNull UiLayer layer;
    private final @NotNull Container parts;
    private final @NotNull InterfaceScale scale;

    private int actionCount;

    /**
     * Creates a {@link MenuPage} instance with its title.
     *
     * @param name  the name of the menu's layer
     * @param theme the theme of the layer, whose scale the page lays out at
     * @param title the title
     */
    public MenuPage(@NotNull String name, @NotNull Theme theme, @NotNull String title) {
        this.layer = new UiLayer(name, theme, false);
        this.parts = new Container();
        this.scale = InterfaceScale.of(theme);

        this.actionCount = 0;

        this.add(new Heading(title, Heading.Level.TITLE), LEFT, 0, TITLE_WIDTH, HEADER_HEIGHT);
    }

    /**
     * @return the scale the page lays out at
     */
    public @NotNull InterfaceScale getScale() {
        return this.scale;
    }


    /**
     * Adds a widget.
     *
     * @param widget the widget
     * @param left   the left edge
     * @param top    the top edge
     * @param width  the width
     * @param height the height
     * @param <W>    the type of the widget
     * @return the widget
     */
    public <W extends Widget> @NotNull W add(@NotNull W widget, int left, int top, int width, int height) {
        widget.setBounds(this.scale.round(left), this.scale.round(top), this.scale.round(width), this.scale.round(height));
        this.parts.add(widget);

        return widget;
    }

    /**
     * Adds an area the menu paints itself.
     *
     * @param painter paints the area
     * @param left    the left edge
     * @param top     the top edge
     * @param width   the width
     * @param height  the height
     */
    public void addPainted(PaintedArea.@NotNull Painter painter, int left, int top, int width, int height) {
        this.add(new PaintedArea(painter), left, top, width, height);
    }

    /**
     * Adds a panel; what stands on it is added after it.
     *
     * @param title  the title of the panel, empty for none
     * @param left   the left edge
     * @param top    the top edge
     * @param width  the width
     * @param height the height
     * @return the panel
     */
    public @NotNull PagePanel addPanel(@NotNull String title, int left, int top, int width, int height) {
        return this.add(new PagePanel(title), left, top, width, height);
    }

    /**
     * Adds the button of the footer that leaves the page, its cancel button.
     *
     * @param text the text
     * @return the button
     */
    public @NotNull Button addBack(@NotNull String text) {
        Button button = this.add(new Button(text), LEFT, BUTTON_TOP, BUTTON_WIDTH, MenuForm.BUTTON_HEIGHT);

        button.setTextAlignment(TextAlignment.CENTER);
        button.setCancel(true);

        return button;
    }

    /**
     * Adds a button at the right of the footer, left of those added before.
     *
     * @param text the text
     * @return the button
     */
    public @NotNull Button addAction(@NotNull String text) {
        this.actionCount++;

        int left = LEFT + INNER_WIDTH - this.actionCount * BUTTON_WIDTH - (this.actionCount - 1) * MenuForm.ROW_GAP;
        Button button = this.add(new Button(text), left, BUTTON_TOP, BUTTON_WIDTH, MenuForm.BUTTON_HEIGHT);

        button.setTextAlignment(TextAlignment.CENTER);

        return button;
    }

    /**
     * Adds a button at the place of another one, of which one at a time shows.
     *
     * @param button the button that stands there
     * @param text   the text
     * @return the button
     */
    public @NotNull Button addTwin(@NotNull Button button, @NotNull String text) {
        Button twin = new Button(text);

        twin.setBounds(button.getX(), button.getY(), button.getWidth(), button.getHeight());
        twin.setTextAlignment(TextAlignment.CENTER);
        this.parts.add(twin);

        return twin;
    }

    /**
     * Adds a line of text to the footer, between the way back and the actions added before.
     *
     * @param line the line
     * @param <W>  the type of the line
     * @return the line
     */
    public <W extends Widget> @NotNull W addFooterLine(@NotNull W line) {
        int left = LEFT + BUTTON_WIDTH + 2 * MenuForm.ROW_GAP;
        int right = LEFT + INNER_WIDTH - this.actionCount * (BUTTON_WIDTH + MenuForm.ROW_GAP) - MenuForm.ROW_GAP;

        return this.add(line, left, BUTTON_TOP, right - left, MenuForm.BUTTON_HEIGHT);
    }


    /**
     * Builds the layer.
     *
     * @return the layer, as large as the page
     */
    public @NotNull UiLayer build() {
        int width = this.scale.round(WIDTH);
        int height = this.scale.round(HEIGHT);

        this.parts.setBounds(0, 0, width, height);
        this.layer.setBounds(0, 0, width, height);
        this.layer.setPlacement(UiLayer.Placement.CENTERED);
        this.layer.add(this.parts);

        return this.layer;
    }
}
