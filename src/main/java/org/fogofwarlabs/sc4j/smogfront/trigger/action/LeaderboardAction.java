package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.content.type.ResourceKind;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.economy.EconomySystem;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerEventCounters;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerVariableUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows the leaderboard to every player ({@link TriggerPresentation#setLeaderboard}): a title and one value for each player, from a variable
 * of the map, the stock of a resource, or the kills or deaths of a unit type, with an optional goal.
 */
public final class LeaderboardAction implements TriggerAction {
    /**
     * The goal of a leaderboard without goal.
     */
    public static final int NO_GOAL = 0;

    /**
     * Tells where the values of the leaderboard come from.
     */
    public enum Source {
        /**
         * A variable of the map.
         */
        VARIABLE("variable"),
        /**
         * The stock of a resource.
         */
        RESOURCE("resource"),
        /**
         * The kills of a unit type, or of every type.
         */
        KILLS("kills"),
        /**
         * The deaths of a unit type, or of every type.
         */
        DEATHS("deaths");

        /**
         * Finds the source of a name in a map file.
         *
         * @param name the name
         * @return the source, or {@code null} if no source has the name
         */
        public static @Nullable Source find(@NotNull String name) {
            for (Source source : values()) {
                if (source.mapName.equals(name)) {
                    return source;
                }
            }

            return null;
        }


        private final @NotNull String mapName;

        Source(@NotNull String mapName) {
            this.mapName = mapName;
        }

        /**
         * @return the name of the source in a map file
         */
        public @NotNull String getMapName() {
            return this.mapName;
        }
    }

    private final @NotNull PlayerSelector player;
    private final @NotNull MapText title;
    private final @NotNull Source source;

    private final @Nullable TriggerVariable variable;
    private final @Nullable ResourceKind resourceKind;
    private final @Nullable UnitType unitType;
    private final int goal;

    /**
     * Creates a {@link LeaderboardAction} instance.
     *
     * @param player       the players who have a row
     * @param title        the title
     * @param source       where the values come from
     * @param variable     the variable of {@link Source#VARIABLE}, or {@code null}
     * @param resourceKind the resource of {@link Source#RESOURCE}, or {@code null}
     * @param unitType     the unit type of {@link Source#KILLS} and {@link Source#DEATHS}, or {@code null} for every type
     * @param goal         the value the players race to, or {@link #NO_GOAL}
     */
    public LeaderboardAction(@NotNull PlayerSelector player, @NotNull MapText title, @NotNull Source source,
                             @Nullable TriggerVariable variable, @Nullable ResourceKind resourceKind, @Nullable UnitType unitType, int goal) {
        this.player = player;
        this.title  = title;
        this.source = source;

        this.variable     = variable;
        this.resourceKind = resourceKind;
        this.unitType     = unitType;
        this.goal         = goal;
    }

    /**
     * Returns the players who have a row. {@link PlayerSelector#CURRENT}, {@link PlayerSelector#ALLIES} and {@link PlayerSelector#ENEMIES} are
     * read for the player who looks at the leaderboard.
     *
     * @return the players who have a row
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the title
     */
    public @NotNull MapText getTitle() {
        return this.title;
    }

    /**
     * @return where the values come from
     */
    public @NotNull Source getSource() {
        return this.source;
    }

    /**
     * @return the variable of {@link Source#VARIABLE}, or {@code null}
     */
    public @Nullable TriggerVariable getVariable() {
        return this.variable;
    }

    /**
     * @return the resource of {@link Source#RESOURCE}, or {@code null}
     */
    public @Nullable ResourceKind getResourceKind() {
        return this.resourceKind;
    }

    /**
     * @return the unit type of {@link Source#KILLS} and {@link Source#DEATHS}, or {@code null} for every type
     */
    public @Nullable UnitType getUnitType() {
        return this.unitType;
    }

    /**
     * @return the value the players race to, or {@link #NO_GOAL}
     */
    public int getGoal() {
        return this.goal;
    }

    /**
     * Returns the value of a player on the leaderboard.
     *
     * @param game   the game
     * @param player the player
     * @return the value
     */
    public int getValue(@NotNull Game game, @NotNull Player player) {
        return switch (this.source) {
            case VARIABLE -> this.variable != null ? TriggerVariableUtils.get(game, this.variable, player) : 0;
            case RESOURCE -> this.resourceKind != null ? game.getSystem(EconomySystem.KEY).getAmount(player, this.resourceKind) : 0;
            case KILLS -> game.getSystem(TriggerEventCounters.KEY).getKills(player, this.unitType);
            case DEATHS -> game.getSystem(TriggerEventCounters.KEY).getDeaths(player, this.unitType);
        };
    }


    /**
     * Runs the action for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @param trigger the running trigger
     * @return {@code true}: the action finishes at once
     */
    @Override
    public boolean execute(@NotNull TriggerContext context, @NotNull RunningTrigger trigger) {
        context.getGame().getSystem(TriggerPresentation.KEY).setLeaderboard(this);

        return true;
    }
}
