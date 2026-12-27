package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.trigger.CustomMapUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerVariableUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gives the texts of a custom map in the language of the game, with the variables they name in braces replaced by their values for the viewed
 * player or for another one. A name with {@code :time} at its end shows the value as minutes and seconds; a name that is no variable of the
 * map stays.
 */
public final class MapTextFiller {
    private static final char VALUE_START = '{';
    private static final char VALUE_END = '}';
    private static final @NotNull String TIME_SUFFIX = ":time";
    private static final int SECONDS_PER_MINUTE = 60;

    /**
     * Appends a time in minutes and seconds.
     *
     * @param target  the text it is appended to
     * @param seconds the time in seconds
     */
    public static void appendTime(@NotNull StringBuilder target, int seconds) {
        target.append(seconds / SECONDS_PER_MINUTE).append(':');

        if (seconds % SECONDS_PER_MINUTE < 10) {
            target.append('0');
        }

        target.append(seconds % SECONDS_PER_MINUTE);
    }


    private final @NotNull Game game;
    private final @NotNull GameView view;
    private final @NotNull GameTexts texts;
    private final @Nullable CustomMapData data;

    /**
     * Creates a {@link MapTextFiller} instance.
     *
     * @param game  the game
     * @param view  the read-only view of the game
     * @param texts the texts of the game, whose language the map's texts show in
     */
    public MapTextFiller(@NotNull Game game, @NotNull GameView view, @NotNull GameTexts texts) {
        this.game  = game;
        this.view  = view;
        this.texts = texts;
        this.data  = CustomMapUtils.findData(game);
    }

    /**
     * Returns a text as the viewed player reads it.
     *
     * @param text the text of the map
     * @return the text in the language of the game with its values
     */
    public @NotNull String fill(@NotNull MapText text) {
        return this.fill(text, this.view.findViewedPlayer());
    }

    /**
     * Returns a text as a player reads it.
     *
     * @param text   the text of the map
     * @param player the player whose values the variables held for each player show, or {@code null} for none
     * @return the text in the language of the game with its values
     */
    public @NotNull String fill(@NotNull MapText text, @Nullable Player player) {
        String written = text.get(this.texts.getLanguage().getTag());
        StringBuilder filled = new StringBuilder();
        int start = written.indexOf(VALUE_START);
        int end = start < 0 ? -1 : written.indexOf(VALUE_END, start);
        int position = 0;

        while (end >= 0) {
            String name = written.substring(start + 1, end);
            boolean time = name.endsWith(TIME_SUFFIX);
            String variableName = time ? name.substring(0, name.length() - TIME_SUFFIX.length()) : name;
            TriggerVariable variable = this.data != null ? this.data.findVariable(variableName) : null;

            if (variable != null) {
                int value = TriggerVariableUtils.get(this.game, variable, player);

                filled.append(written, position, start);

                if (time) {
                    appendTime(filled, value);
                } else {
                    filled.append(value);
                }

                position = end + 1;
            }

            start = written.indexOf(VALUE_START, end);
            end   = start < 0 ? -1 : written.indexOf(VALUE_END, start);
        }

        return filled.append(written, position, written.length()).toString();
    }
}
