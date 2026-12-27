package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.client.input.KeyModifier;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

/**
 * Shows the triggers of the edited map in one window over the workspace. The first page lists the triggers on the left, with a search field,
 * groups by comment and buttons to add, copy, remove, move and switch them off, and shows the chosen trigger on the right as sentences under
 * Players, Conditions and Actions ({@link SentenceView}). Each value is a link that opens a small editor for that value alone
 * ({@link AnchoredPopup}); adding a condition or an action opens a searchable list of the types in groups. Problems show under their line as
 * soon as they arise. The second page edits the players, forces, variables, counters, named units and texts of the map
 * ({@link ScenarioPage}).
 * <p>
 * Every change goes through the host's history ({@link TriggerWindowHost}), so undo and redo in the window and in the editor are the same.
 */
public final class TriggerWindow extends EditorLayer {
    private static final float MARGIN = 12;
    private static final float HEADER_EXTRA_HEIGHT = 4;
    private static final float HEADER_INSET = 2;
    private static final float FIELD_EXTRA_HEIGHT = 4;

    private static final float LIST_SHARE = 0.3f;
    private static final float LIST_MINIMUM = 240;
    private static final float LIST_MAXIMUM = 380;
    private static final float LIST_LINE_SHARE = 1.5f;
    private static final @NotNull String INDENT = "   ";

    private static final float POPUP_WIDTH = 300;
    private static final float WIDE_POPUP_WIDTH = 380;
    private static final int POPUP_ROWS = 12;
    private static final int TEXT_ROWS = 8;
    private static final int SEARCH_FROM = 12;
    private static final int TEXT_LENGTH = 400;
    private static final int NUMBER_LENGTH = 11;

    private static final int RUN_LINE = 0;
    private static final int GROUP_LINE = 1;
    private static final @NotNull String MISSION_FIELD = "mission";
    private static final @NotNull TriggerField GROUP = TriggerField.optional("group", TriggerField.Kind.TEXT, null);

    /**
     * Holds one row of the trigger list: a group heading or a trigger.
     */
    private static final class Row {
        private final @Nullable String group;
        private final int trigger;

        private Row(@Nullable String group, int trigger) {
            this.group   = group;
            this.trigger = trigger;
        }
    }

    /**
     * Takes the clicks of the sentence view.
     */
    private final class SentenceListener implements SentenceView.Listener {
        /**
         * Reports a click on a value link.
         *
         * @param line   the line of the link
         * @param field  the field of the link
         * @param left   the left edge of the link on the surface
         * @param bottom the bottom edge of the link on the surface
         */
        @Override
        public void onLink(SentenceView.@NotNull Line line, @NotNull TriggerField field, float left, float bottom) {
            if (TriggerWindow.this.chosen >= 0) {
                TriggerWindow.this.openEditor(line, field, left, bottom);
            }
        }

        /**
         * Reports a click on a link that adds a condition or an action.
         *
         * @param actions {@code true} to add an action, {@code false} a condition
         * @param left    the left edge of the link on the surface
         * @param bottom  the bottom edge of the link on the surface
         */
        @Override
        public void onAdd(boolean actions, float left, float bottom) {
            if (TriggerWindow.this.chosen >= 0) {
                TriggerWindow.this.openTypeList(actions, left, bottom);
            }
        }

        /**
         * Reports a click on a button of a condition or action line.
         *
         * @param actions {@code true} for an action, {@code false} for a condition
         * @param index   the position of the part
         * @param command what the button does
         */
        @Override
        public void onCommand(boolean actions, int index, SentenceView.@NotNull Command command) {
            TriggerWindow window = TriggerWindow.this;
            TriggerEdits edits = window.getEdits();

            if (window.chosen < 0) {
                return;
            }

            switch (command) {
                case UP -> edits.movePart(window.chosen, actions, index, -1);
                case DOWN -> edits.movePart(window.chosen, actions, index, 1);
                case DUPLICATE -> edits.duplicatePart(window.chosen, actions, index);
                case REMOVE -> edits.removePart(window.chosen, actions, index);
            }

            window.refresh();
        }
    }

    private static void stepNumber(@NotNull EditorTextField input, long step, boolean seconds, @NotNull Runnable check) {
        Long value = parseNumber(input.getText(), seconds);

        input.setText(showNumber((value != null ? value : 0) + step, seconds));
        check.run();
    }

    private static @NotNull String showNumber(long value, boolean seconds) {
        return seconds ? TriggerDurationUtils.format(value) : Long.toString(value);
    }

    private static @Nullable Long parseNumber(@NotNull String text, boolean seconds) {
        if (seconds) {
            return TriggerDurationUtils.parse(text);
        }

        try {
            return Long.parseLong(text.strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }


    private final @NotNull SmogfrontClient shared;
    private final @NotNull UiLayerStack stack;
    private final @NotNull TriggerTypeRegistry registry;
    private final @NotNull TriggerWindowHost host;
    private final @NotNull TriggerTexts texts;
    private final @NotNull TriggerReferences references;

    private final @NotNull EditorButton triggersPage;
    private final @NotNull EditorButton scenarioPage;
    private final @NotNull EditorButton undo;
    private final @NotNull EditorButton redo;
    private final @NotNull EditorButton close;

    private final @NotNull Container triggerPage;
    private final @NotNull EditorTextField search;
    private final @NotNull ListView list;
    private final @NotNull List<@NotNull EditorButton> listButtons;
    private final @NotNull EditorButton switchButton;
    private final @NotNull SentenceView sentences;
    private final @NotNull ScenarioPage scenario;

    private final @NotNull List<@NotNull Row> rows;
    private final @NotNull Set<@NotNull String> collapsed;

    private @Nullable EditorMap valuesFor;
    private @Nullable TriggerValues values;
    private @Nullable TriggerSentences describer;
    private @Nullable TriggerChecks checks;

    private int chosen;
    private boolean showingScenario;

    /**
     * Creates a {@link TriggerWindow} instance; it shows once {@link #show} is called.
     *
     * @param shared   the shared services of the game's scenes
     * @param skin     the skin of the editor
     * @param stack    the layer stack the window shows on
     * @param registry the condition and action types
     * @param host     the editor that opens the window
     */
    public TriggerWindow(@NotNull SmogfrontClient shared, @NotNull EditorSkin skin, @NotNull UiLayerStack stack,
                         @NotNull TriggerTypeRegistry registry, @NotNull TriggerWindowHost host) {
        super("trigger-window", skin, true);

        this.shared     = shared;
        this.stack      = stack;
        this.registry   = registry;
        this.host       = host;
        this.texts      = TriggerTexts.of(shared.getClient().getRun().getContext().getLocale());
        this.references = new TriggerReferences(registry);

        this.triggersPage = new EditorButton(skin, this.texts.get(TriggerText.PAGE_TRIGGERS), () -> this.showPage(false));
        this.scenarioPage = new EditorButton(skin, this.texts.get(TriggerText.PAGE_SCENARIO), () -> this.showPage(true));
        this.undo         = this.createIconButton("undo", TriggerText.UNDO, this::undo);
        this.redo         = this.createIconButton("redo", TriggerText.REDO, this::redo);
        this.close        = this.createIconButton("close", TriggerText.CLOSE, this::close);

        this.triggerPage  = new Container();
        this.search       = new EditorTextField(skin, TEXT_LENGTH);
        this.list         = new ListView(skin);
        this.listButtons  = new ArrayList<>();
        this.switchButton = this.createIconButton("hidden", TriggerText.SWITCH_OFF, this::switchChosen);
        this.sentences    = new SentenceView(skin, new SentenceListener());
        this.scenario     = new ScenarioPage(this, skin, this.texts, this.references);

        this.rows      = new ArrayList<>();
        this.collapsed = new HashSet<>();

        this.valuesFor = null;
        this.values    = null;
        this.describer = null;
        this.checks    = null;

        this.chosen          = -1;
        this.showingScenario = false;

        this.setPlacement(Placement.FILL);
        this.setMenuStack(stack);
        this.buildParts();
    }


    /**
     * @return the editor that opened the window
     */
    @NotNull TriggerWindowHost getHost() {
        return this.host;
    }

    /**
     * @return the shared services of the game's scenes
     */
    @NotNull SmogfrontClient getShared() {
        return this.shared;
    }

    /**
     * @return the layer stack the window shows on
     */
    @NotNull UiLayerStack getStack() {
        return this.stack;
    }

    /**
     * Returns the names of values of the current map, made again when the editor holds another map.
     *
     * @return the names
     */
    @NotNull TriggerValues getValues() {
        EditorMap map = this.host.getMap();
        TriggerValues current = this.values;

        if (current == null || this.valuesFor != map) {
            current = new TriggerValues(this.shared.getContent(), this.shared.getTexts(), this.texts, map);

            this.values    = current;
            this.valuesFor = map;
            this.describer = new TriggerSentences(current);
            this.checks    = new TriggerChecks(current, this.registry);
        }

        return current;
    }

    /**
     * @return {@code true} always: the window takes every press on it
     */
    @Override
    public boolean isSolid() {
        return true;
    }


    private @NotNull EditorButton createIconButton(@NotNull String icon, @NotNull TriggerText tooltip, @NotNull Runnable action) {
        EditorButton button = new EditorButton(this.getSkin(), "", icon, action);

        button.setTooltip(this.texts.get(tooltip));

        return button;
    }

    private void buildParts() {
        this.triggersPage.setActive(() -> !this.showingScenario);
        this.scenarioPage.setActive(() -> this.showingScenario);

        this.search.setIcon("search");
        this.search.setHint(this.texts.get(TriggerText.SEARCH));
        this.search.setOnEdited(text -> this.refreshList());

        this.list.setEmptyText(this.texts.get(TriggerText.NO_TRIGGERS));
        this.list.setOnSelected(this::chooseRow);
        this.list.setContextMenu(this::createRowMenu);

        this.listButtons.add(this.createIconButton("add", TriggerText.NEW_TRIGGER, this::addTrigger));
        this.listButtons.add(this.createIconButton("duplicate", TriggerText.DUPLICATE, this::duplicateChosen));
        this.listButtons.add(this.createIconButton("remove", TriggerText.REMOVE, this::removeChosen));
        this.listButtons.add(this.createIconButton("up", TriggerText.MOVE_UP, () -> this.moveChosen(-1)));
        this.listButtons.add(this.createIconButton("down", TriggerText.MOVE_DOWN, () -> this.moveChosen(1)));
        this.listButtons.add(this.switchButton);

        this.sentences.setEmptyText(this.texts.get(TriggerText.NOTHING_CHOSEN));

        this.triggerPage.add(this.search);
        this.triggerPage.add(this.list);
        this.listButtons.forEach(this.triggerPage::add);
        this.triggerPage.add(this.sentences);

        this.add(this.triggersPage);
        this.add(this.scenarioPage);
        this.add(this.undo);
        this.add(this.redo);
        this.add(this.close);
        this.add(this.triggerPage);
        this.add(this.scenario);
        this.scenario.setVisible(false);
    }


    /**
     * Shows the window on its stack with the first trigger chosen.
     */
    public void show() {
        this.chosen = this.host.getMap().getTriggers().isEmpty() ? -1 : 0;
        this.stack.push(this);
        this.refresh();
    }

    /**
     * Checks the custom map the window edits ({@link CustomMapChecks}).
     *
     * @return the findings
     */
    public @NotNull List<CustomMapChecks.@NotNull Finding> checkMap() {
        return new CustomMapChecks(this.getValues(), this.registry).check();
    }

    /**
     * Shows the window on its stack with a trigger chosen; its group unfolds.
     *
     * @param index the index of the trigger
     */
    public void showTrigger(int index) {
        List<Map<String, Object>> triggers = this.host.getMap().getTriggers();

        if (index >= 0 && index < triggers.size()) {
            String group = EditorTrigger.of(triggers.get(index)).findGroup();

            if (group != null) {
                this.collapsed.remove(group);
            }
        }

        this.show();
        this.chosen = Math.min(index, triggers.size() - 1);
        this.refresh();
    }

    /**
     * Shows the window on its stack at the page of the players, forces, variables, counters, named units and texts.
     */
    public void showScenario() {
        this.show();
        this.showPage(true);
    }

    /**
     * Closes the window.
     */
    public void close() {
        this.stack.remove(this);
    }

    /**
     * Shows the window again after it stepped aside, such as for a pick on the map.
     */
    void showAgain() {
        if (!this.stack.contains(this)) {
            this.stack.push(this);
        }

        this.refresh();
    }

    private @NotNull TriggerSentences getDescriber() {
        this.getValues();

        TriggerSentences current = this.describer;

        return current != null ? current : new TriggerSentences(this.getValues());
    }

    private @NotNull TriggerChecks getChecks() {
        this.getValues();

        TriggerChecks current = this.checks;

        return current != null ? current : new TriggerChecks(this.getValues(), this.registry);
    }

    private @NotNull TriggerEdits getEdits() {
        return new TriggerEdits(this.host.getMap(), this.host::change);
    }

    /**
     * Reads the map again and shows what it holds.
     */
    void refresh() {
        this.getValues();
        this.chosen = Math.min(this.chosen, this.host.getMap().getTriggers().size() - 1);
        this.undo.setEnabled(this.host.canUndo());
        this.redo.setEnabled(this.host.canRedo());

        if (this.showingScenario) {
            this.scenario.refresh();
        } else {
            this.refreshList();
            this.refreshSentences();
        }
    }

    private void showPage(boolean scenarioShown) {
        this.showingScenario = scenarioShown;
        this.triggerPage.setVisible(!scenarioShown);
        this.scenario.setVisible(scenarioShown);
        this.refresh();
    }

    private void undo() {
        if (this.host.undo()) {
            this.refresh();
        }
    }

    private void redo() {
        if (this.host.redo()) {
            this.refresh();
        }
    }

    /**
     * Called after the bounds changed: lays out the bar and the pages.
     */
    @Override
    protected void onBoundsChanged() {
        EditorSkin skin = this.getSkin();
        float margin = skin.of(MARGIN);
        float header = skin.getHeaderHeight() + skin.of(HEADER_EXTRA_HEIGHT);
        float left = margin;
        float top = margin;
        float width = this.getWidth() - 2 * margin;
        float height = this.getHeight() - 2 * margin;
        float button = header - skin.of(HEADER_EXTRA_HEIGHT);
        float buttonTop = top + skin.of(HEADER_INSET);
        float pageLeft = left + skin.getPadding();

        for (EditorButton page : List.of(this.triggersPage, this.scenarioPage)) {
            float pageWidth = page.getPreferredWidth();

            page.setBounds(pageLeft, buttonTop, pageWidth, button);
            pageLeft += pageWidth + skin.getGap();
        }

        float right = left + width - skin.getPadding();

        for (EditorButton icon : List.of(this.close, this.redo, this.undo)) {
            right -= button;
            icon.setBounds(right, buttonTop, button, button);
            right -= skin.getGap();
        }

        float contentTop = top + header;
        float contentHeight = height - header;

        this.triggerPage.setBounds(left, contentTop, width, contentHeight);
        this.scenario.setBounds(left, contentTop, width, contentHeight);
        this.placeTriggerPage(width, contentHeight);
    }

    private void placeTriggerPage(float width, float height) {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding();
        float listWidth = Math.clamp(width * LIST_SHARE, skin.of(LIST_MINIMUM), skin.of(LIST_MAXIMUM));
        float field = skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT);
        float button = skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT);

        this.search.setBounds(padding, padding, listWidth - padding, field);
        this.list.setBounds(padding, padding + field + skin.getGap(), listWidth - padding, height - 2 * padding - field - button - 2 * skin.getGap());

        float buttonLeft = padding;
        float buttonTop = height - padding - button;

        for (EditorButton listButton : this.listButtons) {
            listButton.setBounds(buttonLeft, buttonTop, button, button);
            buttonLeft += button + skin.getGap();
        }

        float sentencesLeft = listWidth + padding * 2;

        this.sentences.setBounds(sentencesLeft, padding, width - sentencesLeft - padding, height - 2 * padding);
    }

    /**
     * Handles an input event as the engine layer does, and keeps the pointer position for the tooltip. While no text field takes the keys, Escape
     * closes the window, and the keys of undo and redo change the history of the editor.
     *
     * @param event the event
     * @return {@code true} if the layer took the event, {@code false} otherwise
     */
    @Override
    public boolean handleInput(@NotNull InputEvent event) {
        if (event.getType() == InputEvent.Type.KEY_PRESSED && !this.isTakingText()) {
            boolean control = KeyModifier.CONTROL.isIn(event.getModifiers());
            boolean shift = KeyModifier.SHIFT.isIn(event.getModifiers());

            if (event.getKey() == Key.ESCAPE) {
                this.close();

                return true;
            }

            if (control && (event.getKey() == Key.Y || event.getKey() == Key.Z && shift)) {
                this.redo();

                return true;
            }

            if (control && event.getKey() == Key.Z) {
                this.undo();

                return true;
            }
        }

        return super.handleInput(event);
    }

    /**
     * Draws the widget itself, without its children: the backdrop, the box of the window, its bar and the line after the trigger list.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float margin = skin.of(MARGIN);
        float header = skin.getHeaderHeight() + skin.of(HEADER_EXTRA_HEIGHT);
        float width = this.getWidth() - 2 * margin;
        float height = this.getHeight() - 2 * margin;
        float line = skin.getLine();

        canvas.fillRectangle(x, y, this.getWidth(), this.getHeight(), EditorSkin.BACKDROP);
        skin.drawBox(canvas, x + margin, y + margin, width, height, EditorSkin.PANEL, EditorSkin.LINE);
        canvas.fillRectangle(x + margin + line, y + margin + line, width - 2 * line, header - line, EditorSkin.BAR);
        skin.drawLineAcross(canvas, x + margin, y + margin + header, width);

        if (!this.showingScenario) {
            float listWidth = Math.clamp(width * LIST_SHARE, skin.of(LIST_MINIMUM), skin.of(LIST_MAXIMUM));

            skin.drawLineDown(canvas, x + margin + listWidth + skin.getPadding() * LIST_LINE_SHARE, y + margin + header, height - header);
        }
    }


    private void refreshList() {
        String filter = this.search.getText().strip().toLowerCase(Locale.ROOT);
        List<EditorTrigger> triggers = this.getEdits().getTriggers();
        List<ListEntry> entries = new ArrayList<>();
        String previous = null;
        int selection = ListView.NO_SELECTION;

        this.rows.clear();

        for (int index = 0; index < triggers.size(); index++) {
            EditorTrigger trigger = triggers.get(index);
            String group = trigger.findGroup();

            if (!filter.isEmpty() && !this.matches(trigger, index, filter)) {
                continue;
            }

            if (group != null && !group.equals(previous)) {
                boolean folded = filter.isEmpty() && this.collapsed.contains(group);

                this.rows.add(new Row(group, -1));
                entries.add(new ListEntry(group, "", folded ? "down" : "layers", EditorSkin.TEXT_SECONDARY, false));
            }

            previous = group;

            if (group != null && filter.isEmpty() && this.collapsed.contains(group)) {
                continue;
            }

            if (index == this.chosen) {
                selection = entries.size();
            }

            this.rows.add(new Row(group, index));
            entries.add(this.createEntry(trigger, index, group != null));
        }

        this.list.setEntries(entries);
        this.list.setSelection(selection);
        this.list.setEmptyText(this.texts.get(filter.isEmpty() ? TriggerText.NO_TRIGGERS : TriggerText.NO_MATCHES));

        boolean any = this.chosen >= 0;

        for (int index = 1; index < this.listButtons.size(); index++) {
            this.listButtons.get(index).setEnabled(any);
        }

        boolean off = any && this.getEdits().getTrigger(this.chosen).isOff();

        this.switchButton.setTooltip(this.texts.get(off ? TriggerText.SWITCH_ON : TriggerText.SWITCH_OFF));
        this.switchButton.setActive(() -> this.chosen >= 0 && this.chosen < this.host.getMap().getTriggers().size() &&
                                          this.getEdits().getTrigger(this.chosen).isOff());
    }

    /**
     * Creates the row of a trigger: its title, the comment after the group or else the sentence of its first action, with the sentence as the
     * tooltip.
     */
    private @NotNull ListEntry createEntry(@NotNull EditorTrigger trigger, int index, boolean grouped) {
        String title = trigger.findTitle();
        String sentence = this.describeFirstAction(trigger, index);
        String text = title != null && !title.isBlank() ? title : sentence;
        boolean problem = this.findProblem(trigger) != null;
        String detail = trigger.isOff() ? this.texts.get(TriggerText.TRIGGER_OFF) : Integer.toString(index + 1);
        String icon = trigger.isOff() ? "hidden" : problem ? "warning" : null;
        int color = problem && !trigger.isOff() ? EditorSkin.DANGER : EditorSkin.TEXT;

        return new ListEntry((grouped ? INDENT : "") + text, detail, icon, color, trigger.isOff()).withTooltip(sentence);
    }

    private @NotNull String describeFirstAction(@NotNull EditorTrigger trigger, int index) {
        for (TriggerPart action : trigger.getActions()) {
            TriggerTypeDescriptor descriptor = this.registry.findAction(action.getType());

            if (descriptor != null && !action.getType().equals(EditorTrigger.COMMENT_TYPE)) {
                return this.getDescriber().describe(descriptor, action).getText();
            }
        }

        return this.texts.format(TriggerText.TRIGGER_NUMBER, index + 1);
    }

    private @Nullable TriggerProblem findProblem(@NotNull EditorTrigger trigger) {
        TriggerChecks current = this.getChecks();
        TriggerProblem whole = current.checkTrigger(trigger);

        if (whole != null) {
            return whole;
        }

        for (boolean action : new boolean[]{false, true}) {
            for (TriggerPart part : trigger.getParts(action)) {
                TriggerProblem problem = current.checkPart(action, part);

                if (problem != null) {
                    return problem;
                }
            }
        }

        return null;
    }

    private boolean matches(@NotNull EditorTrigger trigger, int index, @NotNull String filter) {
        StringBuilder text = new StringBuilder(this.texts.format(TriggerText.TRIGGER_NUMBER, index + 1)).append('\n');
        TriggerSentences current = this.getDescriber();

        if (trigger.findComment() != null) {
            text.append(trigger.findComment()).append('\n');
        }

        for (boolean action : new boolean[]{false, true}) {
            for (TriggerPart part : trigger.getParts(action)) {
                TriggerTypeDescriptor descriptor = action ? this.registry.findAction(part.getType()) : this.registry.findCondition(part.getType());

                text.append(part.getType()).append('\n');

                if (descriptor != null) {
                    text.append(this.texts.getTypeName(part.getType())).append('\n');
                    text.append(current.describe(descriptor, part).getText()).append('\n');
                }
            }
        }

        return text.toString().toLowerCase(Locale.ROOT).contains(filter);
    }

    private void chooseRow(int row) {
        if (row < 0 || row >= this.rows.size()) {
            return;
        }

        Row chosenRow = this.rows.get(row);

        if (chosenRow.trigger < 0) {
            String group = chosenRow.group;

            if (group != null && !this.collapsed.remove(group)) {
                this.collapsed.add(group);
            }

            this.refreshList();

            return;
        }

        this.chosen = chosenRow.trigger;
        this.refreshList();
        this.refreshSentences();
    }

    private @Nullable List<@NotNull MenuItem> createRowMenu(int row) {
        MenuItem add = MenuItem.of(this.texts.get(TriggerText.NEW_TRIGGER), this::addTrigger);

        if (row < 0 || row >= this.rows.size() || this.rows.get(row).trigger < 0) {
            return List.of(add);
        }

        this.chooseRow(row);

        boolean off = this.getEdits().getTrigger(this.chosen).isOff();
        List<MenuItem> items = new ArrayList<>();

        items.add(add);
        items.add(MenuItem.of(this.texts.get(TriggerText.DUPLICATE), this::duplicateChosen));
        items.add(MenuItem.of(this.texts.get(off ? TriggerText.SWITCH_ON : TriggerText.SWITCH_OFF), this::switchChosen));
        items.add(MenuItem.separator());
        items.add(MenuItem.of(this.texts.get(TriggerText.MOVE_UP), () -> this.moveChosen(-1)));
        items.add(MenuItem.of(this.texts.get(TriggerText.MOVE_DOWN), () -> this.moveChosen(1)));
        items.add(MenuItem.separator());
        items.add(MenuItem.of(this.texts.get(TriggerText.REMOVE), this::removeChosen));

        return items;
    }

    private void addTrigger() {
        TriggerEdits edits = this.getEdits();
        int position = this.chosen >= 0 ? this.chosen + 1 : edits.getCount();
        EditorTrigger trigger = EditorTrigger.create();

        if (this.chosen >= 0) {
            trigger = trigger.withGroup(edits.getTrigger(this.chosen).findGroup());
        }

        this.chosen = edits.add(position, trigger);
        this.search.setText("");
        this.refresh();
    }

    private void duplicateChosen() {
        if (this.chosen >= 0) {
            this.chosen = this.getEdits().duplicate(this.chosen);
            this.refresh();
        }
    }

    private void removeChosen() {
        if (this.chosen >= 0) {
            this.getEdits().remove(this.chosen);
            this.refresh();
        }
    }

    private void moveChosen(int offset) {
        if (this.chosen >= 0) {
            this.chosen = this.getEdits().move(this.chosen, offset);
            this.refresh();
        }
    }

    private void switchChosen() {
        if (this.chosen >= 0) {
            TriggerEdits edits = this.getEdits();

            edits.setOff(this.chosen, !edits.getTrigger(this.chosen).isOff());
            this.refresh();
        }
    }


    private void refreshSentences() {
        if (this.chosen < 0) {
            this.sentences.setLines(List.of());

            return;
        }

        EditorTrigger trigger = this.getEdits().getTrigger(this.chosen);
        TriggerSentences current = this.getDescriber();
        TriggerChecks problems = this.getChecks();
        TriggerProblem whole = problems.checkTrigger(trigger);
        List<SentenceView.Line> lines = new ArrayList<>();

        if (trigger.isOff()) {
            lines.add(SentenceView.Line.of(SentenceView.Kind.NOTE, this.texts.get(TriggerText.OFF_NOTE)));
        }

        lines.add(SentenceView.Line.of(SentenceView.Kind.HEADING, this.texts.get(TriggerText.HEADING_PLAYERS)));
        lines.add(SentenceView.Line.ofSentence(current.describeRun(trigger), null, RUN_LINE));

        if (whole != null && EditorTrigger.PLAYERS_FIELD.equals(whole.findField())) {
            lines.add(SentenceView.Line.of(SentenceView.Kind.PROBLEM, whole.getMessage()));
        }

        lines.add(SentenceView.Line.ofSentence(this.describeGroup(trigger), null, GROUP_LINE));

        for (boolean action : new boolean[]{false, true}) {
            List<TriggerPart> parts = trigger.getParts(action);
            TriggerText heading = action ? TriggerText.HEADING_ACTIONS : TriggerText.HEADING_CONDITIONS;

            lines.add(SentenceView.Line.of(SentenceView.Kind.HEADING, this.texts.get(heading)));

            if (parts.isEmpty()) {
                boolean missing = action && whole != null && whole.findField() == null;

                lines.add(SentenceView.Line.of(missing ? SentenceView.Kind.PROBLEM : SentenceView.Kind.NOTE,
                                               this.texts.get(action ? TriggerText.NO_ACTIONS : TriggerText.NO_CONDITIONS)));
            }

            for (int index = 0; index < parts.size(); index++) {
                TriggerPart part = parts.get(index);
                TriggerTypeDescriptor descriptor = action ? this.registry.findAction(part.getType()) : this.registry.findCondition(part.getType());
                TriggerSentence sentence = descriptor != null ? current.describe(descriptor, part)
                                                              : new TriggerSentence(List.of(new TriggerSentence.Piece(part.getType(), null, false)));
                TriggerProblem problem = problems.checkPart(action, part);

                lines.add(SentenceView.Line.ofSentence(sentence, action, index));

                if (problem != null) {
                    lines.add(SentenceView.Line.of(SentenceView.Kind.PROBLEM, problem.getMessage()));
                }
            }

            lines.add(SentenceView.Line.ofAdd(this.texts.get(action ? TriggerText.ADD_ACTION : TriggerText.ADD_CONDITION), action));
        }

        this.sentences.setLines(lines);
    }

    private @NotNull TriggerSentence describeGroup(@NotNull EditorTrigger trigger) {
        String group = trigger.findGroup();

        return new TriggerSentence(List.of(new TriggerSentence.Piece(this.texts.get(TriggerText.LABEL_GROUP) + " ", null, false),
                                           new TriggerSentence.Piece(group != null ? group : this.texts.get(TriggerText.NO_GROUP), GROUP, false)));
    }

    /**
     * Opens the editor of a value of the chosen trigger at a link.
     */
    private void openEditor(@NotNull SentenceView.Line line, @NotNull TriggerField field, float left, float bottom) {
        Boolean actions = line.findActions();

        if (actions == null) {
            if (line.getIndex() == GROUP_LINE) {
                this.openGroupEditor(left, bottom);
            } else if (field == TriggerSentences.REPEATING) {
                this.getEdits().setRunsEachTime(this.chosen, !this.getEdits().getTrigger(this.chosen).runsEachTime());
                this.refresh();
            } else {
                this.openPlayersEditor(left, bottom);
            }

            return;
        }

        int partIndex = line.getIndex();
        TriggerPart part = this.getEdits().getTrigger(this.chosen).getParts(actions).get(partIndex);
        Consumer<Object> apply = value -> {
            TriggerEdits current = this.getEdits();
            TriggerPart changed = current.getTrigger(this.chosen).getParts(actions).get(partIndex).withValue(field.getName(), value);

            current.setPart(this.chosen, actions, partIndex, this.references.removeVariablePlayers(current.getMap(), actions, changed));
            this.refresh();
        };

        switch (field.getKind()) {
            case NUMBER, TIMER -> this.openNumberEditor(actions, part, field, left, bottom, apply);
            case TEXT -> this.openTextEditor(actions, part, field, left, bottom, apply);
            default -> this.openChoiceEditor(actions, part, field, left, bottom, apply);
        }
    }

    private @NotNull AnchoredPopup createPopup(@NotNull String title, float width) {
        return new AnchoredPopup(this.getSkin(), this.stack, title, width);
    }

    private void openChoiceEditor(boolean actions, @NotNull TriggerPart part, @NotNull TriggerField field, float left, float bottom,
                                  @NotNull Consumer<@Nullable Object> apply) {
        EditorSkin skin = this.getSkin();
        AnchoredPopup popup = this.createPopup(this.texts.getFieldName(field.getName()), POPUP_WIDTH);
        List<TriggerChoice> choices = new ArrayList<>(this.getValues().getChoices(field));
        Object current = part.getValue(field);

        if (!field.isRequired() && field.getDefaultValue() == null) {
            choices.addFirst(new TriggerChoice(TriggerChoice.class, this.getValues().getName(field, null)));
        }

        ListView choiceList = new ListView(skin);
        EditorTextField filter = new EditorTextField(skin, TEXT_LENGTH);
        List<TriggerChoice> shown = new ArrayList<>();
        Runnable fill = () -> {
            String text = filter.getText().strip().toLowerCase(Locale.ROOT);
            List<ListEntry> entries = new ArrayList<>();
            int selection = ListView.NO_SELECTION;

            shown.clear();

            for (TriggerChoice choice : choices) {
                if (text.isEmpty() || choice.getName().toLowerCase(Locale.ROOT).contains(text) ||
                    String.valueOf(choice.getValue()).toLowerCase(Locale.ROOT).contains(text)) {
                    if (TriggerValues.isSame(choice.getValue(), current) || choice.getValue() == TriggerChoice.class && current == null) {
                        selection = entries.size();
                    }

                    shown.add(choice);
                    entries.add(ListEntry.of(choice.getName()));
                }
            }

            choiceList.setEntries(entries);
            choiceList.setSelection(selection);
        };

        if (choices.size() >= SEARCH_FROM) {
            filter.setIcon("search");
            filter.setHint(this.texts.get(TriggerText.SEARCH));
            filter.setOnEdited(text -> fill.run());
            popup.addRow(filter, skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT));
        }

        popup.addRow(choiceList, Math.min(POPUP_ROWS, Math.max(1, choices.size())) * skin.getRowHeight() + 2 * skin.getLine());
        fill.run();
        choiceList.setEmptyText(this.texts.get(TriggerText.NO_MATCHES));
        choiceList.setOnSelected(row -> {
            if (row >= 0 && row < shown.size()) {
                Object value = shown.get(row).getValue();

                popup.close();
                apply.accept(value == TriggerChoice.class ? null : value);
            }
        });

        TriggerProblem problem = this.getChecks().checkPart(actions, part);

        if (problem != null && field.getName().equals(problem.findField())) {
            popup.addMessage();
            popup.setProblem(problem.getMessage());
        }

        TriggerReferences.Target target = switch (field.getKind()) {
            case LOCATION -> TriggerReferences.Target.LOCATION;
            case NAMED_UNIT -> TriggerReferences.Target.NAMED_UNIT;
            default -> null;
        };

        if (target != null && this.host.canPick(target)) {
            popup.addButton(this.texts.get(TriggerText.PICK_ON_MAP), () -> {
                popup.close();
                this.stack.remove(this);
                this.host.pick(target, picked -> {
                    this.showAgain();

                    if (picked != null) {
                        apply.accept(picked);
                    }
                });
            }, false);
        }

        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), choices.size() >= SEARCH_FROM ? filter : choiceList);
    }

    /**
     * Opens the editor of a number; a field that holds game ticks is shown and typed in seconds, and steps by a second.
     */
    private void openNumberEditor(boolean actions, @NotNull TriggerPart part, @NotNull TriggerField field, float left, float bottom,
                                  @NotNull Consumer<@Nullable Object> apply) {
        EditorSkin skin = this.getSkin();
        boolean seconds = TriggerDurationUtils.isDuration(part.getType(), field.getName());
        AnchoredPopup popup = this.createPopup(this.texts.getFieldName(field.getName()), POPUP_WIDTH);
        EditorTextField input = new EditorTextField(skin, NUMBER_LENGTH);
        Object current = part.getValue(field);
        Runnable check = () -> popup.setProblem(this.checkNumber(actions, part, field, input.getText(), seconds));
        long step = seconds ? TriggerDurationUtils.TICKS_PER_SECOND : 1;

        popup.addNumberRow(input, () -> stepNumber(input, -step, seconds, check), () -> stepNumber(input, step, seconds, check));
        popup.addMessage();
        input.setText(current instanceof Number number ? showNumber(number.longValue(), seconds) : "");

        Runnable commit = () -> {
            Long value = parseNumber(input.getText(), seconds);

            if (value != null && this.checkNumber(actions, part, field, input.getText(), seconds) == null) {
                popup.close();
                apply.accept(value);
            }
        };

        input.setOnEdited(text -> check.run());
        input.setOnCommitted(text -> commit.run());
        popup.addButton(this.texts.get(TriggerText.APPLY), commit, true);
        check.run();
        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), input);
    }

    private @Nullable String checkNumber(boolean actions, @NotNull TriggerPart part, @NotNull TriggerField field, @NotNull String text,
                                         boolean seconds) {
        Long value = parseNumber(text, seconds);

        if (value == null) {
            return this.texts.get(seconds ? TriggerText.PROBLEM_SECONDS : TriggerText.PROBLEM_WHOLE_NUMBER);
        }

        TriggerProblem problem = this.getChecks().checkValue(actions, part, field.getName(), value);

        return problem != null ? problem.getMessage() : null;
    }

    private void openTextEditor(boolean actions, @NotNull TriggerPart part, @NotNull TriggerField field, float left, float bottom,
                                @NotNull Consumer<@Nullable Object> apply) {
        EditorSkin skin = this.getSkin();
        AnchoredPopup popup = this.createPopup(this.texts.getFieldName(field.getName()), WIDE_POPUP_WIDTH);
        Object current = part.findValue(field.getName());
        CustomMapData customMap = this.host.getMap().getCustomMap();
        boolean plain = part.getType().equals(EditorTrigger.COMMENT_TYPE) || field.getName().equals(MISSION_FIELD);
        List<MapText> declared = customMap != null && !plain ? customMap.getTexts() : List.of();

        if (!declared.isEmpty()) {
            ListView textList = new ListView(skin);
            List<ListEntry> entries = new ArrayList<>();
            int selection = ListView.NO_SELECTION;

            for (MapText text : declared) {
                if (current != null && current.equals(MapText.KEY_PREFIX + text.getKey())) {
                    selection = entries.size();
                }

                entries.add(ListEntry.of(text.get(this.getValues().getLanguageTag()), text.getKey() != null ? text.getKey() : ""));
            }

            popup.addRow(new TextLabel(skin, this.texts.get(TriggerText.MAP_TEXTS)), skin.getRowHeight());
            popup.addRow(textList, Math.min(TEXT_ROWS, declared.size()) * skin.getRowHeight() + 2 * skin.getLine());
            textList.setEntries(entries);
            textList.setSelection(selection);
            textList.setOnSelected(row -> {
                if (row >= 0 && row < declared.size()) {
                    popup.close();
                    apply.accept(MapText.KEY_PREFIX + declared.get(row).getKey());
                }
            });
            popup.addRow(new TextLabel(skin, this.texts.get(TriggerText.TYPED_TEXT)), skin.getRowHeight());
        }

        EditorTextField input = popup.addRow(new EditorTextField(skin, TEXT_LENGTH), skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT));
        boolean typed = current instanceof String text && !text.startsWith(MapText.KEY_PREFIX) || current instanceof Map<?, ?>;

        input.setText(typed ? this.getValues().getText(current) : "");

        Runnable commit = () -> {
            String text = input.getText();

            if (!text.isBlank() || plain) {
                popup.close();
                apply.accept(text.isBlank() ? null : text);
            }
        };

        input.setOnCommitted(text -> commit.run());
        popup.addButton(this.texts.get(TriggerText.APPLY), commit, true);
        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), input);
    }

    private void openGroupEditor(float left, float bottom) {
        EditorSkin skin = this.getSkin();
        AnchoredPopup popup = this.createPopup(this.texts.get(TriggerText.GROUP), POPUP_WIDTH);
        EditorTextField input = popup.addRow(new EditorTextField(skin, TEXT_LENGTH), skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT));
        String group = this.getEdits().getTrigger(this.chosen).findGroup();
        Runnable commit = () -> {
            popup.close();
            this.getEdits().setGroup(this.chosen, input.getText());
            this.refresh();
        };

        input.setText(group != null ? group : "");
        input.setHint(this.texts.get(TriggerText.NO_GROUP));
        input.setOnCommitted(text -> commit.run());
        popup.addButton(this.texts.get(TriggerText.APPLY), commit, true);
        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), input);
    }

    private void openPlayersEditor(float left, float bottom) {
        EditorSkin skin = this.getSkin();
        AnchoredPopup popup = this.createPopup(this.texts.getFieldName(EditorTrigger.PLAYERS_FIELD), POPUP_WIDTH);
        EditorTrigger trigger = this.getEdits().getTrigger(this.chosen);
        List<Integer> slots = trigger.getSlots();
        List<CheckField> checks = new ArrayList<>();
        CheckField all = popup.addRow(new CheckField(skin, this.texts.get(TriggerText.ALL_PLAYERS), slots == null, checked -> {
        }), skin.getRowHeight());

        for (int slot = 0; slot < this.host.getMap().getNeutralSlot(); slot++) {
            checks.add(popup.addRow(new CheckField(skin, this.getValues().getSlotName(slot), slots != null && slots.contains(slot), checked -> {
            }), skin.getRowHeight()));
        }

        popup.addButton(this.texts.get(TriggerText.APPLY), () -> {
            List<Integer> chosenSlots = new ArrayList<>();

            for (int slot = 0; slot < checks.size(); slot++) {
                if (checks.get(slot).isChecked()) {
                    chosenSlots.add(slot);
                }
            }

            popup.close();
            this.getEdits().setSlots(this.chosen, all.isChecked() || chosenSlots.isEmpty() ? null : chosenSlots);
            this.refresh();
        }, true);
        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), null);
    }

    /**
     * Opens the searchable list of the condition or action types in groups at a link, and adds the chosen type at the end.
     */
    private void openTypeList(boolean actions, float left, float bottom) {
        EditorSkin skin = this.getSkin();
        AnchoredPopup popup = this.createPopup(this.texts.get(actions ? TriggerText.ADD_ACTION : TriggerText.ADD_CONDITION), POPUP_WIDTH);
        EditorTextField filter = popup.addRow(new EditorTextField(skin, TEXT_LENGTH), skin.getRowHeight() + skin.of(FIELD_EXTRA_HEIGHT));
        ListView typeList = popup.addRow(new ListView(skin), POPUP_ROWS * skin.getRowHeight() + 2 * skin.getLine());
        List<TriggerTypeDescriptor> shown = new ArrayList<>();
        List<TriggerTypeDescriptor> descriptors = actions ? this.registry.getActions() : this.registry.getConditions();
        Runnable fill = () -> {
            String text = filter.getText().strip().toLowerCase(Locale.ROOT);
            List<ListEntry> entries = new ArrayList<>();

            shown.clear();

            for (TriggerTypeGroup group : TriggerTypeGroup.values()) {
                boolean headed = false;

                for (TriggerTypeDescriptor descriptor : descriptors) {
                    String name = this.texts.getTypeName(descriptor.getName());

                    if (TriggerTypeGroup.of(descriptor.getName()) != group ||
                        !text.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(text) && !descriptor.getName().contains(text)) {
                        continue;
                    }

                    if (!headed) {
                        shown.add(null);
                        entries.add(ListEntry.heading(this.texts.getGroupName(group)));
                        headed = true;
                    }

                    shown.add(descriptor);
                    entries.add(ListEntry.of(INDENT + name));
                }
            }

            typeList.setEntries(entries);
            typeList.setSelection(ListView.NO_SELECTION);
        };

        filter.setIcon("search");
        filter.setHint(this.texts.get(TriggerText.FIND_TYPE));
        filter.setOnEdited(text -> fill.run());
        typeList.setEmptyText(this.texts.get(TriggerText.NO_MATCHES));
        typeList.setOnSelected(row -> {
            TriggerTypeDescriptor descriptor = row >= 0 && row < shown.size() ? shown.get(row) : null;

            if (descriptor != null) {
                popup.close();
                this.getEdits().addPart(this.chosen, actions, Integer.MAX_VALUE, TriggerPart.create(descriptor));
                this.refresh();
            }
        });
        filter.setOnCommitted(text -> {
            for (TriggerTypeDescriptor descriptor : shown) {
                if (descriptor != null) {
                    popup.close();
                    this.getEdits().addPart(this.chosen, actions, Integer.MAX_VALUE, TriggerPart.create(descriptor));
                    this.refresh();

                    return;
                }
            }
        });
        fill.run();
        popup.show(left, bottom, this.getSurfaceWidth(), this.getSurfaceHeight(), filter);
    }
}
