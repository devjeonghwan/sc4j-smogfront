package org.fogofwarlabs.sc4j.smogfront.client.campaign;

import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.campaign.*;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.*;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.*;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the missions of the campaign: a tab for each act, the missions of the shown act as rows with their numbers and what is done of them,
 * and at the right the chosen mission with its summary and the choice of the difficulty. A locked mission shows its name muted and cannot be
 * chosen. The buttons are Back, which returns to the title, and Briefing, which shows the briefing of the chosen mission.
 * <p>
 * The list opens on the mission to play next: the one played last while it is not done, else the one that follows it.
 */
public final class CampaignScene extends PageScene {
    private static final @NotNull String NAME = "campaign";
    private static final @NotNull String STATE_SEPARATOR = "  /  ";

    private static final int LIST_WIDTH = 440;
    private static final int LIST_LEFT = MenuPage.LEFT + MenuPage.PADDING;
    private static final int DETAILS_LEFT = MenuPage.LEFT + LIST_WIDTH + MenuPage.GAP + MenuPage.PADDING;
    private static final int DETAILS_WIDTH = MenuPage.LEFT + MenuPage.INNER_WIDTH - MenuPage.PADDING - DETAILS_LEFT;
    private static final int BODY_TOP = MenuPage.TOP + PagePanel.STRIP_HEIGHT + MenuPage.PADDING;
    private static final int BODY_HEIGHT = MenuPage.INNER_HEIGHT - PagePanel.STRIP_HEIGHT - 2 * MenuPage.PADDING;
    private static final int PORTRAIT_WIDTH = 318;
    private static final int PORTRAIT_GAP = 26;
    private static final int TEXT_WIDTH = DETAILS_WIDTH - PORTRAIT_WIDTH - PORTRAIT_GAP;

    private static final int TAB_GAP = 4;
    private static final int ROW_STEP = 58;
    private static final int ROW_GAP = 2;
    private static final int NUMBER_WIDTH = 48;
    private static final int TEXT_INSET = 14;
    private static final int CHOICE_WIDTH = 200;
    private static final int LINE_GAP = 4;
    private static final int EDGE = 2;
    private static final int SHADOW = 2;

    private static final float HALF = 0.5f;

    private final @NotNull MissionLauncher launcher;
    private final @NotNull CampaignPlay play;

    private int act;
    private @Nullable CampaignMission chosen;
    private @NotNull ComputerLevel difficulty;

    private final @NotNull List<@NotNull Button> rows;

    /**
     * Creates a {@link CampaignScene} instance that is not open.
     *
     * @param shared   the shared services of the game's scenes
     * @param launcher changes to the other scenes of the campaign
     */
    public CampaignScene(@NotNull SmogfrontClient shared, @NotNull MissionLauncher launcher) {
        super(shared);

        this.launcher = launcher;
        this.play     = launcher.getPlay();

        this.act        = 0;
        this.chosen     = null;
        this.difficulty = this.play.getProgress().getDifficulty();

        this.rows = new ArrayList<>();
    }


    /**
     * Creates the layer of the menu with its widgets and their handlers at the scale of the menu ({@link #getScale}, {@link #getTheme}); called
     * each time the scene opens and when the scale or the language changes. The menu keeps what the person chose outside the layer, so that a
     * new layer shows it.
     * <p>
     * The page has at the left the missions of the shown act, a button for each, below the tabs of the acts if there are several, at the right the
     * chosen mission over the choice of the difficulty, and in the footer Back, the cancel button, and Briefing, the default.
     *
     * @return the layer
     */
    @Override
    protected @NotNull UiLayer createLayer() {
        SmogfrontClient shared = this.getShared();
        GameTexts texts = shared.getTexts();
        String language = texts.getLanguage().getTag();
        List<CampaignAct> acts = this.play.getCampaign().getActs();
        List<CampaignMission> missions = acts.get(this.act).getMissions();
        CampaignMission shown = this.chosen;

        MenuPage page = new MenuPage(NAME, this.getTheme(), texts.get(GameText.CAMPAIGN_TITLE));
        int listWidth = LIST_WIDTH - 2 * MenuPage.PADDING;
        int listTop = BODY_TOP;
        List<Button> tabs = new ArrayList<>();

        page.addPanel(texts.get(GameText.CAMPAIGN_MISSION_LIST), MenuPage.LEFT, MenuPage.TOP, LIST_WIDTH, MenuPage.INNER_HEIGHT);
        page.addPanel(acts.get(this.act).getName().get(language), DETAILS_LEFT - MenuPage.PADDING, MenuPage.TOP, DETAILS_WIDTH + 2 * MenuPage.PADDING,
                      MenuPage.INNER_HEIGHT);

        if (acts.size() > 1) {
            int tabWidth = (listWidth + TAB_GAP) / acts.size();

            for (int index = 0; index < acts.size(); index++) {
                Button tab = page.add(new Button(acts.get(index).getName().get(language)), LIST_LEFT + index * tabWidth, listTop, tabWidth - TAB_GAP,
                                      MenuForm.SMALL_HEIGHT);

                tab.setStyleKey(InterfaceThemeUtils.SMALL);
                tab.setTextAlignment(TextAlignment.CENTER);
                tab.setSelected(index == this.act);

                tabs.add(tab);
            }

            listTop += MenuForm.SMALL_HEIGHT + MenuForm.ROW_GAP;
        }

        int rowStep = Math.min(ROW_STEP, (BODY_TOP + BODY_HEIGHT - listTop) / Math.max(missions.size(), 1));

        this.rows.clear();

        for (int index = 0; index < missions.size(); index++) {
            Button row = page.add(new Button(""), LIST_LEFT, listTop + index * rowStep, listWidth, rowStep - ROW_GAP);

            row.setStyleKey(InterfaceThemeUtils.ROW);
            row.setEnabled(this.play.isOpen(missions.get(index)));
            row.setSelected(missions.get(index) == shown);

            this.rows.add(row);
        }

        if (shown != null) {
            page.addPainted((canvas, x, y, width, height) -> this.paintMission(canvas, shown, x, y, width, height), DETAILS_LEFT, BODY_TOP,
                            DETAILS_WIDTH, BODY_HEIGHT);
        }

        int choiceTop = BODY_TOP + BODY_HEIGHT - MenuForm.ROW_HEIGHT;

        page.add(new Label(texts.get(GameText.CAMPAIGN_DIFFICULTY)), DETAILS_LEFT, choiceTop, TEXT_WIDTH - CHOICE_WIDTH, MenuForm.ROW_HEIGHT);

        ComboBox choice = page.add(new ComboBox(), DETAILS_LEFT + TEXT_WIDTH - CHOICE_WIDTH, choiceTop, CHOICE_WIDTH, MenuForm.ROW_HEIGHT);

        choice.setEntries(texts.getAll(SetupScene.LEVEL_NAMES));
        choice.setSelection(SetupScene.LEVELS.indexOf(this.difficulty));

        boolean briefed = shown == null || !this.launcher.getData(shown).getBriefing().getSteps().isEmpty();
        Button back = page.addBack(texts.get(GameText.SETUP_BACK));
        Button proceed = page.addAction(texts.get(briefed ? GameText.CAMPAIGN_BRIEFING : GameText.SETUP_START));
        UiLayer menu = page.build();
        LayerController controller = menu.getController();

        proceed.setDefault(true);
        proceed.setEnabled(shown != null);

        for (int index = 0; index < tabs.size(); index++) {
            int selected = index;

            controller.bind(tabs.get(index)).onActivated(button -> this.showAct(selected));
        }

        for (int index = 0; index < missions.size(); index++) {
            CampaignMission mission = missions.get(index);

            controller.bind(this.rows.get(index)).onActivated(button -> this.choose(mission));
        }

        controller.bind(choice).onChanged(box -> this.difficulty = SetupScene.LEVELS.get(box.getSelection()));
        controller.bind(back).onActivated(button -> shared.getClient().getScenes().replace(this.launcher.getTitle()));
        controller.bind(proceed).onActivated(button -> this.proceed());

        return menu;
    }

    /**
     * Shows another act with its first open mission that is not done chosen, else its first open one.
     */
    private void showAct(int selected) {
        this.act    = selected;
        this.chosen = this.findFirstMission(this.play.getCampaign().getActs().get(selected).getMissions());

        this.rebuild();
    }

    private void choose(@NotNull CampaignMission mission) {
        this.chosen = mission;

        this.rebuild();
    }

    private void proceed() {
        CampaignMission shown = this.chosen;

        if (shown != null) {
            this.launcher.showBriefing(this, shown, this.difficulty);
        }
    }

    private @Nullable CampaignMission findFirstMission(@NotNull List<@NotNull CampaignMission> missions) {
        CampaignMission first = null;

        for (CampaignMission mission : missions) {
            if (this.play.isOpen(mission) && !this.play.isDone(mission)) {
                return mission;
            }

            if (first == null && this.play.isOpen(mission)) {
                first = mission;
            }
        }

        return first;
    }

    /**
     * Finds the mission to play next: the one played last while it is not done, else the one that follows it, else the first one to play.
     */
    private @Nullable CampaignMission findNextMission() {
        Campaign campaign = this.play.getCampaign();
        String lastId = this.play.getProgress().getLastMission();
        CampaignMission last = lastId != null ? campaign.findMission(lastId) : null;

        if (last == null) {
            return this.findFirstMission(campaign.getMissions());
        }

        CampaignMission next = this.play.isDone(last) ? this.play.findNext(last) : last;

        return next != null ? next : last;
    }

    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Chooses the mission to play next if none is chosen, creates the layer of the menu and plays the sound of an opening menu.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        if (this.chosen == null) {
            CampaignMission next = this.findNextMission();

            this.chosen = next;
            this.act    = next != null ? this.play.getCampaign().getActs().indexOf(this.play.getCampaign().getAct(next)) : 0;
        }

        super.open(context);
    }

    /**
     * Draws a mission: at the left its number, its name, what is done of it and what it is about, at the right the portrait of its act's faction.
     */
    private void paintMission(@NotNull Canvas canvas, @NotNull CampaignMission mission, float x, float y, float width, float height) throws IOException {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        GameTexts texts = this.getShared().getTexts();
        String language = texts.getLanguage().getTag();
        CampaignAct missionAct = this.play.getCampaign().getAct(mission);

        Font body = skin.getBodyFont(scale);
        Font heading = skin.getHeadingFont(scale);
        int accent = skin.getAccent(missionAct.getFaction());

        float edge = scale.of(EDGE);
        float portraitWidth = scale.of(PORTRAIT_WIDTH);
        float portraitLeft = x + width - portraitWidth;
        float textWidth = scale.of(TEXT_WIDTH);
        float lineHeight = body.getLineHeight() + scale.of(LINE_GAP);
        float lineTop = y;

        canvas.fillRectangle(portraitLeft, y, portraitWidth, height, PaletteUtils.INK);
        skin.drawPortrait(canvas, missionAct.getFaction(), portraitLeft, y, portraitWidth, height, PictureRenderer.OPAQUE_WHITE);
        canvas.fillRectangle(portraitLeft, y + height - edge, portraitWidth, edge, accent);

        DrawUtils.drawShadowed(canvas, body, texts.format(GameText.CAMPAIGN_MISSION_NUMBER, missionAct.getMissions().indexOf(mission) + 1), x,
                               lineTop, 1, accent);
        DrawUtils.drawRight(canvas, body, this.describeState(mission), x + textWidth, lineTop, 1,
                            this.play.isDone(mission) ? PaletteUtils.GOOD : PaletteUtils.TEXT_SECONDARY);

        lineTop += lineHeight;

        for (String line : TextWrapUtils.wrap(heading, mission.getName().get(language), textWidth)) {
            DrawUtils.drawShadowed(canvas, heading, line, x, lineTop, scale.of(SHADOW), PaletteUtils.TEXT);

            lineTop += heading.getLineHeight();
        }

        lineTop += scale.of(LINE_GAP);
        canvas.fillRectangle(x, lineTop, textWidth, Math.max(1, scale.round(1)), PaletteUtils.EDGE);
        lineTop += scale.of(TEXT_INSET);

        for (String line : TextWrapUtils.wrap(body, mission.getSummary().get(language), textWidth)) {
            DrawUtils.drawShadowed(canvas, body, line, x, lineTop, 1, PaletteUtils.TEXT);

            lineTop += lineHeight;
        }
    }

    /**
     * Returns what is done of a mission: locked, open, or done with the hardest difficulty it was won at.
     */
    private @NotNull String describeState(@NotNull CampaignMission mission) {
        GameTexts texts = this.getShared().getTexts();
        MissionResult result = this.play.getProgress().findResult(mission.getId());

        if (result != null) {
            return texts.get(GameText.CAMPAIGN_DONE) + STATE_SEPARATOR +
                   texts.get(SetupScene.LEVEL_NAMES.get(SetupScene.LEVELS.indexOf(result.getDifficulty())));
        }

        return texts.get(this.play.isOpen(mission) ? GameText.CAMPAIGN_OPEN : GameText.CAMPAIGN_LOCKED);
    }

    /**
     * Draws what shows over the layer of the menu.
     * <p>
     * Draws the number, the name and the state of each mission over its row.
     *
     * @param surface the surface
     * @param menu    the placed layer of the menu
     */
    @Override
    protected void drawOver(@NotNull Canvas surface, @NotNull UiLayer menu) {
        InterfaceScale scale = this.getScale();
        CampaignAct shownAct = this.play.getCampaign().getActs().get(this.act);
        MenuSkin skin = this.getShared().getMenuSkin();
        Font nameFont = this.getTheme().get(InterfaceThemeUtils.NAME_FONT);
        Font font = skin.getBodyFont(scale);
        String language = this.getShared().getTexts().getLanguage().getTag();

        for (int index = 0; index < this.rows.size(); index++) {
            CampaignMission mission = shownAct.getMissions().get(index);
            Button row = this.rows.get(index);
            boolean open = this.play.isOpen(mission);
            boolean done = this.play.isDone(mission);

            float left = menu.getX() + row.getX();
            float top = menu.getY() + row.getY() + (row.getHeight() - nameFont.getLineHeight() - font.getLineHeight()) * HALF;
            float textLeft = left + scale.of(NUMBER_WIDTH);
            int nameColor = mission == this.chosen ? PaletteUtils.AMBER_BRIGHT : open ? PaletteUtils.TEXT : PaletteUtils.TEXT_MUTED;

            DrawUtils.drawCentered(surface, nameFont, Integer.toString(index + 1), left + scale.of(NUMBER_WIDTH) * HALF,
                                   menu.getY() + row.getY() + (row.getHeight() - nameFont.getLineHeight()) * HALF, 1,
                                   open ? skin.getAccent(shownAct.getFaction()) : PaletteUtils.TEXT_MUTED);
            DrawUtils.drawShadowed(surface, nameFont, mission.getName().get(language), textLeft, top, 1, nameColor);
            DrawUtils.drawShadowed(surface, font, this.describeState(mission), textLeft, top + nameFont.getLineHeight(), 1,
                                   done ? PaletteUtils.GOOD : open ? PaletteUtils.TEXT_SECONDARY : PaletteUtils.TEXT_MUTED);
        }
    }
}
