package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.jetbrains.annotations.NotNull;

/**
 * The effects the triggers of a map show at a location ({@link TriggerPresentation#showEffect}).
 */
public enum TriggerEffect {
    /**
     * A small explosion.
     */
    EXPLOSION_SMALL("explosion-small", "fx-explosion-small"),
    /**
     * The explosion of a shell.
     */
    EXPLOSION_LARGE("explosion-large", "fx-explosion-large"),
    /**
     * A puff of dust.
     */
    DUST("dust", "fx-dust-puff"),
    /**
     * A puff of smoke.
     */
    SMOKE("smoke", "fx-smoke-puff"),
    /**
     * A burst of sparks.
     */
    SPARKS("sparks", "fx-impact-sparks");

    private final @NotNull String mapName;
    private final @NotNull String sheet;

    TriggerEffect(@NotNull String mapName, @NotNull String sheet) {
        this.mapName = mapName;
        this.sheet   = sheet;
    }

    /**
     * @return the name of the effect in a map file
     */
    public @NotNull String getMapName() {
        return this.mapName;
    }

    /**
     * @return the resource id of the block sheet of the effect
     */
    public @NotNull String getSheet() {
        return this.sheet;
    }
}
