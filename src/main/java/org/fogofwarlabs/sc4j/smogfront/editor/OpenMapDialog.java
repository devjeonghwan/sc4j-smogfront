package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Asks which map to open: a search field over one list of the recent maps, the person's maps by their names with the file names beside them,
 * and the maps of the game, each group under its heading, and the picture and facts of the chosen map at the right. The first map the search
 * shows is chosen.
 */
final class OpenMapDialog {
    private static final float WIDTH = 720;
    private static final float HEIGHT = 460;
    private static final float LIST_SHARE = 0.56f;

    private static final float FIELD_PADDING = 4;
    private static final int SEARCH_LENGTH = 40;

    private final @NotNull EditorSkin skin;
    private final @NotNull EditorTexts texts;

    private final @NotNull List<@NotNull MapChoice> recent;
    private final @NotNull List<@NotNull MapChoice> own;
    private final @NotNull List<@NotNull MapChoice> game;
    private final @NotNull Function<@NotNull MapChoice, @Nullable MapModel> reader;
    private final @NotNull List<@Nullable MapChoice> shown;

    private final @NotNull EditorDialog dialog;
    private final @NotNull EditorTextField search;
    private final @NotNull ListView list;
    private final @NotNull MapPicture picture;

    /**
     * Creates an {@link OpenMapDialog} instance.
     *
     * @param skin   the skin
     * @param stack  the layer stack the dialog shows on
     * @param shared the shared services of the game's scenes
     * @param texts  the texts
     * @param recent the recent maps, the newest first
     * @param own    the person's maps
     * @param game   the maps of the game
     * @param reader reads the map of a choice for its picture, {@code null} if it cannot be read
     */
    OpenMapDialog(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull SmogfrontClient shared, @NotNull EditorTexts texts,
                  @NotNull List<@NotNull MapChoice> recent, @NotNull List<@NotNull MapChoice> own, @NotNull List<@NotNull MapChoice> game,
                  @NotNull Function<@NotNull MapChoice, @Nullable MapModel> reader) {
        this.skin  = skin;
        this.texts = texts;

        this.recent = recent;
        this.own    = own;
        this.game   = game;
        this.reader = reader;
        this.shown  = new ArrayList<>();

        this.dialog  = new EditorDialog(skin, stack, texts.get(EditorText.OPEN_TITLE), WIDTH, HEIGHT);
        this.search  = new EditorTextField(skin, SEARCH_LENGTH);
        this.list    = new ListView(skin);
        this.picture = new MapPicture(skin, shared, texts);
    }


    /**
     * Shows the dialog with the first map chosen.
     *
     * @param open opens the chosen map after the dialog closed
     */
    void show(@NotNull Consumer<@NotNull MapChoice> open) {
        float contentWidth = this.dialog.getContent().getWidth();
        float contentHeight = this.dialog.getContent().getHeight();
        float listWidth = Math.round(contentWidth * LIST_SHARE);
        float fieldHeight = this.skin.getRowHeight() + this.skin.of(FIELD_PADDING);
        float listTop = fieldHeight + this.skin.getGap();
        Runnable close = () -> {
            this.picture.setMap(null);
            this.dialog.close();
        };
        Runnable confirm = () -> {
            MapChoice chosen = this.findChosen();

            if (chosen != null) {
                close.run();
                open.accept(chosen);
            }
        };

        this.search.setIcon("search");
        this.search.setHint(this.texts.get(EditorText.SEARCH));
        this.search.setBounds(0, 0, listWidth, fieldHeight);
        this.search.setOnEdited(text -> this.fill());
        this.search.setOnEntered(confirm);

        this.list.setBounds(0, listTop, listWidth, contentHeight - listTop);
        this.list.setEmptyText(this.texts.get(EditorText.OPEN_EMPTY));
        this.list.setOnSelected(index -> this.showPicture());
        this.list.setOnActivated(index -> confirm.run());

        this.picture.setBounds(listWidth + this.skin.getPadding() * 2, 0, contentWidth - listWidth - this.skin.getPadding() * 2, contentHeight);

        this.fill();

        this.dialog.getContent().add(this.search);
        this.dialog.getContent().add(this.list);
        this.dialog.getContent().add(this.picture);

        this.dialog.setCancelAction(close);
        this.dialog.addButton(this.texts.get(EditorText.CANCEL), close, false);
        this.dialog.addButton(this.texts.get(EditorText.OPEN), confirm, true);

        this.dialog.show();
        this.dialog.setFocused(this.search);
    }

    private void showPicture() {
        MapChoice chosen = this.findChosen();

        this.picture.setMap(chosen != null ? this.reader.apply(chosen) : null);
    }

    /**
     * Finds the chosen map: the selected row, else the first map the search shows.
     */
    private @Nullable MapChoice findChosen() {
        int selection = this.list.getSelection();

        if (selection >= 0 && selection < this.shown.size() && this.shown.get(selection) != null) {
            return this.shown.get(selection);
        }

        return this.findChosenFirst();
    }

    private @Nullable MapChoice findChosenFirst() {
        for (MapChoice choice : this.shown) {
            if (choice != null) {
                return choice;
            }
        }

        return null;
    }

    private void fill() {
        String filter = this.search.getText().strip().toLowerCase(Locale.ROOT);
        List<ListEntry> entries = new ArrayList<>();

        this.shown.clear();

        this.addGroup(entries, EditorText.RECENT_MAPS, this.recent, filter, true);
        this.addGroup(entries, EditorText.OWN_MAPS, this.own, filter, false);
        this.addGroup(entries, EditorText.GAME_MAPS, this.game, filter, false);

        this.list.setEntries(entries);
        this.list.setSelection(this.shown.indexOf(this.findChosenFirst()));
        this.showPicture();
    }

    private void addGroup(@NotNull List<@NotNull ListEntry> entries, @NotNull EditorText heading, @NotNull List<@NotNull MapChoice> choices,
                          @NotNull String filter, boolean marked) {
        List<MapChoice> matching = choices.stream().filter(choice -> choice.matches(filter)).toList();

        if (matching.isEmpty()) {
            return;
        }

        entries.add(ListEntry.heading(this.texts.get(heading)));
        this.shown.add(null);

        for (MapChoice choice : matching) {
            String detail = marked && choice.getGame() != null ? this.texts.get(EditorText.GAME_MAP) : choice.getFileName();

            entries.add(ListEntry.of(choice.getName(), detail));
            this.shown.add(choice);
        }
    }
}
