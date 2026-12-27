package org.fogofwarlabs.sc4j.smogfront.client.run;

import org.fogofwarlabs.sc4j.engine.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds one line a running game shows among its messages: a chat line with the name of its sender and, if the sender plays, the sender's
 * player, or a notice of the game without a sender.
 */
public final class RunMessage {
    private final @Nullable String sender;
    private final @Nullable Player player;
    private final @NotNull String text;

    /**
     * Creates a {@link RunMessage} instance.
     *
     * @param sender the name of the sender of a chat line, or {@code null} for a notice
     * @param player the player of a sender who plays, or {@code null} for an observer or a notice
     * @param text   the text of the line
     */
    public RunMessage(@Nullable String sender, @Nullable Player player, @NotNull String text) {
        this.sender = sender;
        this.player = player;
        this.text   = text;
    }

    /**
     * @return the name of the sender of a chat line, or {@code null} for a notice
     */
    public @Nullable String getSender() {
        return this.sender;
    }

    /**
     * @return the player of a sender who plays, or {@code null} for an observer or a notice
     */
    public @Nullable Player getPlayer() {
        return this.player;
    }

    /**
     * @return the text of the line
     */
    public @NotNull String getText() {
        return this.text;
    }
}
