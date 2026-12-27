package org.fogofwarlabs.sc4j.smogfront.rules;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.GameOutcome;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.engine.game.PlayerRelations;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the outcome of a player's team from the outcomes of the players of a game.
 * <p>
 * A team won when one of its players won; a player that lost all its buildings while an ally played on is knocked out and still shares the
 * team's victory. A team plays while one of its players plays.
 */
public final class TeamOutcomeUtils {
    /**
     * Returns the outcome of a player's team: {@link PlayerOutcome#VICTORY} if the player or an ally won, else
     * {@link PlayerOutcome#PLAYING} if the player or an ally plays, else the player's own outcome.
     *
     * @param game   the game
     * @param player the player of the game
     * @return the outcome of the player's team
     */
    public static @NotNull PlayerOutcome findTeamOutcome(@NotNull Game game, @NotNull Player player) {
        GameOutcome outcomes = game.getOutcome();
        PlayerOutcome own = outcomes.getOutcome(player);
        boolean playing = own == PlayerOutcome.PLAYING;

        if (own == PlayerOutcome.VICTORY) {
            return PlayerOutcome.VICTORY;
        }

        for (Player ally : findAllies(game, player)) {
            PlayerOutcome outcome = outcomes.getOutcome(ally);

            if (outcome == PlayerOutcome.VICTORY) {
                return PlayerOutcome.VICTORY;
            }

            playing |= outcome == PlayerOutcome.PLAYING;
        }

        return playing ? PlayerOutcome.PLAYING : own;
    }

    /**
     * Checks whether a player is knocked out: it lost all its buildings, and its team won or plays on.
     *
     * @param game   the game
     * @param player the player of the game
     * @return {@code true} if the player lost and its team did not, {@code false} otherwise
     */
    public static boolean isKnockedOut(@NotNull Game game, @NotNull Player player) {
        return game.getOutcome().getOutcome(player) == PlayerOutcome.DEFEAT && findTeamOutcome(game, player) != PlayerOutcome.DEFEAT;
    }

    /**
     * Collects the other participants of the game that are allies of a player.
     */
    private static @NotNull List<@NotNull Player> findAllies(@NotNull Game game, @NotNull Player player) {
        PlayerRelations relations = game.getRelations();
        GameOutcome outcomes = game.getOutcome();
        List<Player> allies = new ArrayList<>();

        for (Player other : game.getPlayers()) {
            if (other != player && outcomes.getParticipants().contains(other) && relations.isAlly(player, other)) {
                allies.add(other);
            }
        }

        return allies;
    }

    private TeamOutcomeUtils() {
    }
}
