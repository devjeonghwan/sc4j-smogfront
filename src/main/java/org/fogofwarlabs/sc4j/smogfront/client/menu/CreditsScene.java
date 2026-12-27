package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.LayerController;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PagePanel;
import org.fogofwarlabs.sc4j.smogfront.client.ui.TextBlock;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Shows the credits of the game as a page: the studio and the engine, the fonts, and the recordings of the sounds. Back, the default and the
 * cancel button, returns to the title.
 */
public final class CreditsScene extends PageScene {
    private static final @NotNull String NAME = "credits";

    private static final @NotNull String STUDIO = "Fog of War Labs";
    private static final @NotNull String PRETENDARD = "Pretendard";
    private static final @NotNull String PRETENDARD_AUTHOR = "Kil Hyung-jin";
    private static final @NotNull String PRETENDARD_LICENCE = "SIL Open Font License 1.1";
    private static final @NotNull String AILERON = "Aileron";
    private static final @NotNull String AILERON_AUTHOR = "dotcolon";
    private static final @NotNull String CC0 = "CC0 1.0";
    private static final @NotNull String RECORDING_AUTHORS = "rubberduck, bart, Thimras, Joth, EZduzziteh, Spring Spring, Ben Jaszczak et al.";

    private static final int COLUMN_WIDTH = (MenuPage.INNER_WIDTH - MenuPage.GAP) / 2;
    private static final int RIGHT_COLUMN = MenuPage.LEFT + COLUMN_WIDTH + MenuPage.GAP;
    private static final int HALF_HEIGHT = (MenuPage.INNER_HEIGHT - MenuPage.GAP) / 2;
    private static final int LINE_HEIGHT = 34;

    /**
     * Adds a panel with lines of text, each a block of its own.
     */
    private static void addSection(@NotNull MenuPage page,
                                   @NotNull String title,
                                   int left, int top, int height,
                                   @NotNull List<@NotNull String> lines) {
        page.addPanel(title, left, top, COLUMN_WIDTH, height);

        int lineTop = top + PagePanel.STRIP_HEIGHT + MenuPage.PADDING;

        for (String line : lines) {
            page.add(new TextBlock(line), left + MenuPage.PADDING, lineTop, COLUMN_WIDTH - 2 * MenuPage.PADDING, LINE_HEIGHT);

            lineTop += LINE_HEIGHT;
        }
    }

    private final @NotNull ClientScene title;

    /**
     * Creates a {@link CreditsScene} instance that is not open.
     *
     * @param shared the shared services of the game's scenes
     * @param title  the scene Back returns to
     */
    public CreditsScene(@NotNull SmogfrontClient shared, @NotNull ClientScene title) {
        super(shared);

        this.title = title;
    }

    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu; called each time the scene opens and when the
     * scale or the language changes.
     * <p>
     * The page has a panel each for the game, the fonts and the sounds, and Back in the footer.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        GameTexts texts = shared.getTexts();
        MenuPage page = new MenuPage(NAME, this.getTheme(), texts.get(GameText.CREDITS_TITLE));

        addSection(page, texts.get(GameText.CREDITS_GAME), MenuPage.LEFT, MenuPage.TOP, HALF_HEIGHT, List.of(
                STUDIO,
                texts.get(GameText.CREDITS_ENGINE)
        ));
        addSection(page, texts.get(GameText.CREDITS_FONTS), MenuPage.LEFT, MenuPage.TOP + HALF_HEIGHT + MenuPage.GAP, HALF_HEIGHT, List.of(
                texts.format(GameText.CREDITS_FONT, PRETENDARD, PRETENDARD_AUTHOR, PRETENDARD_LICENCE),
                texts.format(GameText.CREDITS_FONT, AILERON, AILERON_AUTHOR, CC0)
        ));
        addSection(page, texts.get(GameText.CREDITS_SOUND), RIGHT_COLUMN, MenuPage.TOP, MenuPage.INNER_HEIGHT, List.of(
                texts.format(GameText.CREDITS_RECORDINGS, CC0),
                RECORDING_AUTHORS
        ));

        Button back = page.addBack(texts.get(GameText.CREDITS_BACK));
        UiLayer menu = page.build();
        LayerController controller = menu.getController();

        back.setDefault(true);

        controller.bind(back).onActivated(button -> shared.getClient().getScenes().replace(this.title));

        return menu;
    }
}
