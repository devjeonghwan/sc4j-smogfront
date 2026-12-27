package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.ui.Heading;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Builds the layer of a menu row by row from the top: titles, section headings, texts, choices, sliders and check boxes with their captions,
 * rows of columns and buttons, all as wide as the menu inside its margin, and widgets the menu places itself. A framed menu stands on a panel
 * with a margin of {@value #MARGIN}; a bare menu has neither.
 * <p>
 * Every position and size the form takes and returns is in the menus' own units, at the scale {@code 1}; the form lays the widgets out at the
 * scale of its theme ({@link InterfaceThemeUtils#SCALE}).
 */
public final class MenuForm {
    /**
     * The margin between the edge of a framed menu and its rows.
     */
    public static final int MARGIN = 30;
    /**
     * The height of a row of text, of a field or of a choice.
     */
    public static final int ROW_HEIGHT = 28;
    /**
     * The height of a wide button.
     */
    public static final int BUTTON_HEIGHT = 44;
    /**
     * The height of a small button or a tab.
     */
    public static final int SMALL_HEIGHT = 30;
    /**
     * The height of a title.
     */
    public static final int TITLE_HEIGHT = 52;
    /**
     * The height of a section heading.
     */
    public static final int SECTION_HEIGHT = 32;
    /**
     * The gap between rows.
     */
    public static final int ROW_GAP = 10;

    private static final float LABEL_SHARE = 0.42f;

    /**
     * Creates a {@link MenuForm} instance of a modal popup on a panel, at the scale of the menus for the client's surface.
     *
     * @param shared the shared services of the game's scenes
     * @param name   the name of the popup's layer
     * @param width  the width of the popup in base units
     * @return the created {@link MenuForm} instance
     */
    public static @NotNull MenuForm createPopup(@NotNull SmogfrontClient shared, @NotNull String name, int width) {
        SceneClient client = shared.getClient();
        Theme theme = shared.getMenuSkin().getTheme(InterfaceScale.of(client.getWidth(), client.getHeight()));

        return new MenuForm(name, theme, true, true, width);
    }


    private final @NotNull UiLayer layer;
    private final @NotNull Container rows;
    private final @NotNull InterfaceScale scale;

    private final int margin;
    private final int innerWidth;

    private int top;

    /**
     * Creates a {@link MenuForm} instance with no rows.
     *
     * @param name   the name of the menu's layer
     * @param theme  the theme of the layer, whose scale the form lays out at
     * @param modal  whether the layer is modal
     * @param framed whether the menu stands on a panel with a margin
     * @param width  the width of the menu
     */
    public MenuForm(@NotNull String name, @NotNull Theme theme, boolean modal, boolean framed, int width) {
        this(name, theme, modal, framed, width, framed ? MARGIN : 0);
    }

    /**
     * Creates a {@link MenuForm} instance with no rows and a margin of its own, such as a bare menu over a panel the menu draws itself.
     *
     * @param name   the name of the menu's layer
     * @param theme  the theme of the layer, whose scale the form lays out at
     * @param modal  whether the layer is modal
     * @param framed whether the menu stands on a panel
     * @param width  the width of the menu
     * @param margin the margin between the edge of the menu and its rows
     */
    public MenuForm(@NotNull String name, @NotNull Theme theme, boolean modal, boolean framed, int width, int margin) {
        this.layer = new UiLayer(name, theme, modal);
        this.rows  = framed ? new Panel() : new Container();
        this.scale = InterfaceScale.of(theme);

        this.margin     = margin;
        this.innerWidth = width - 2 * this.margin;

        this.top = this.margin;
    }

    /**
     * @return the scale the form lays out at
     */
    public @NotNull InterfaceScale getScale() {
        return this.scale;
    }

    /**
     * @return the top of the next row
     */
    public int getTop() {
        return this.top;
    }

    /**
     * @return the width of the rows inside the margin
     */
    public int getInnerWidth() {
        return this.innerWidth;
    }


    /**
     * Adds a title, centered.
     *
     * @param text the text
     * @return the heading of the title
     */
    public @NotNull Heading addTitle(@NotNull String text) {
        Heading heading = new Heading(text, Heading.Level.TITLE);

        heading.setTextAlignment(TextAlignment.CENTER);
        this.place(heading, this.margin, this.innerWidth, TITLE_HEIGHT);

        this.top += TITLE_HEIGHT + ROW_GAP;

        return heading;
    }

    /**
     * Adds a section heading.
     *
     * @param text the text
     * @return the heading
     */
    public @NotNull Heading addSection(@NotNull String text) {
        Heading heading = new Heading(text, Heading.Level.SECTION);

        this.place(heading, this.margin, this.innerWidth, SECTION_HEIGHT);

        this.top += SECTION_HEIGHT + ROW_GAP;

        return heading;
    }

    /**
     * Adds a line of text.
     *
     * @param text      the text
     * @param alignment the alignment of the text
     * @return the label
     */
    public @NotNull Label addText(@NotNull String text, @NotNull TextAlignment alignment) {
        Label label = new Label(text);

        label.setTextAlignment(alignment);
        this.place(label, this.margin, this.innerWidth, ROW_HEIGHT);

        this.top += ROW_HEIGHT + ROW_GAP;

        return label;
    }

    /**
     * Adds a choice: a caption on the left, a drop-down box on the right.
     *
     * @param caption   the caption
     * @param entries   the entries
     * @param selection the index of the chosen entry
     * @return the drop-down box
     */
    public @NotNull ComboBox addChoice(@NotNull String caption, @NotNull List<@NotNull String> entries, int selection) {
        ComboBox box = new ComboBox();

        box.setEntries(entries);
        box.setSelection(selection);

        return this.addField(caption, box);
    }

    /**
     * Adds a row of a widget beside its caption, such as a text field.
     *
     * @param caption the caption at the left of the row
     * @param widget  the widget at the right of the row
     * @param <W>     the type of the widget
     * @return the widget
     */
    public <W extends Widget> @NotNull W addField(@NotNull String caption, @NotNull W widget) {
        int captionWidth = (int) (this.innerWidth * LABEL_SHARE);

        this.place(new Heading(caption, Heading.Level.CAPTION), this.margin, captionWidth, ROW_HEIGHT);
        this.place(widget, this.margin + captionWidth, this.innerWidth - captionWidth, ROW_HEIGHT);

        this.top += ROW_HEIGHT + ROW_GAP;

        return widget;
    }

    /**
     * Adds a check box as wide as the rows.
     *
     * @param text    the text
     * @param checked whether the box is checked
     * @return the check box
     */
    public @NotNull CheckBox addCheck(@NotNull String text, boolean checked) {
        CheckBox box = new CheckBox(text, false);

        box.setChecked(checked);
        this.place(box, this.margin, this.innerWidth, ROW_HEIGHT);

        this.top += ROW_HEIGHT + ROW_GAP;

        return box;
    }

    /**
     * Adds a wide button as wide as the rows.
     *
     * @param text the text
     * @return the button
     */
    public @NotNull Button addButton(@NotNull String text) {
        Button button = new Button(text);

        button.setTextAlignment(TextAlignment.CENTER);
        this.place(button, this.margin, this.innerWidth, BUTTON_HEIGHT);

        this.top += BUTTON_HEIGHT + ROW_GAP;

        return button;
    }

    /**
     * Adds two wide buttons side by side.
     *
     * @param leftText  the text of the left button
     * @param rightText the text of the right button
     * @return the left and the right button
     */
    public @NotNull List<@NotNull Button> addButtons(@NotNull String leftText, @NotNull String rightText) {
        int buttonWidth = (this.innerWidth - ROW_GAP) / 2;
        Button left = new Button(leftText);
        Button right = new Button(rightText);

        left.setTextAlignment(TextAlignment.CENTER);
        right.setTextAlignment(TextAlignment.CENTER);
        this.place(left, this.margin, buttonWidth, BUTTON_HEIGHT);
        this.place(right, this.margin + this.innerWidth - buttonWidth, buttonWidth, BUTTON_HEIGHT);

        this.top += BUTTON_HEIGHT + ROW_GAP;

        return List.of(left, right);
    }

    /**
     * Adds a widget at the top of the next row; the row does not move down.
     *
     * @param widget the widget
     * @param left   the left edge of the widget, from the left of the rows
     * @param width  the width of the widget
     * @param height the height of the widget
     * @param <W>    the type of the widget
     * @return the widget
     */
    public <W extends Widget> @NotNull W addWidget(@NotNull W widget, int left, int width, int height) {
        this.place(widget, this.margin + left, width, height);

        return widget;
    }

    /**
     * Adds a widget below the top of the next row; the row does not move down.
     *
     * @param widget the widget
     * @param left   the left edge of the widget, from the left of the rows
     * @param below  the offset of the widget's top below the top of the next row
     * @param width  the width of the widget
     * @param height the height of the widget
     * @param <W>    the type of the widget
     * @return the widget
     */
    public <W extends Widget> @NotNull W addWidget(@NotNull W widget, int left, int below, int width, int height) {
        widget.setBounds(this.scale.round(this.margin + left), this.scale.round(this.top + below), this.scale.round(width), this.scale.round(height));
        this.rows.add(widget);

        return widget;
    }

    /**
     * Moves the next row down.
     *
     * @param height the space to leave
     */
    public void addSpace(int height) {
        this.top += height;
    }

    private void place(@NotNull Widget widget, int left, int width, int height) {
        widget.setBounds(this.scale.round(left), this.scale.round(this.top), this.scale.round(width), this.scale.round(height));
        this.rows.add(widget);
    }


    /**
     * Builds the layer: the rows stand in a panel or a bare container as wide as the menu and as high as its rows, the layer is centered.
     *
     * @return the layer
     */
    public @NotNull UiLayer build() {
        int width = this.scale.round(this.innerWidth + 2 * this.margin);
        int height = this.scale.round(Math.max(this.top - ROW_GAP, 0) + this.margin);

        this.rows.setBounds(0, 0, width, height);
        this.layer.setBounds(0, 0, width, height);
        this.layer.setPlacement(UiLayer.Placement.CENTERED);
        this.layer.add(this.rows);

        return this.layer;
    }
}
