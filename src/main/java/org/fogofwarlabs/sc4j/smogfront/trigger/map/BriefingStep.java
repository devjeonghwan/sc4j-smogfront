package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Holds one step of the briefing of a map ({@link MapBriefing}): who speaks, what is said, the sound that plays, and the lines the step adds to
 * the objectives.
 */
public final class BriefingStep {
    private final @Nullable ResourceKey portrait;
    private final @Nullable MapText speaker;
    private final @NotNull MapText text;
    private final @Nullable SoundType sound;

    private final @NotNull List<@NotNull MapText> objectives;

    /**
     * Creates a {@link BriefingStep} instance.
     *
     * @param portrait   the picture of who speaks, or {@code null} for none
     * @param speaker    the name of who speaks, or {@code null} for none
     * @param text       what is said
     * @param sound      the sound that plays when the step starts, or {@code null} for none
     * @param objectives the lines the step adds to the objectives, in order
     */
    public BriefingStep(@Nullable ResourceKey portrait, @Nullable MapText speaker, @NotNull MapText text, @Nullable SoundType sound,
                        @NotNull List<@NotNull MapText> objectives) {
        this.portrait = portrait;
        this.speaker  = speaker;
        this.text     = text;
        this.sound    = sound;

        this.objectives = List.copyOf(objectives);
    }

    /**
     * @return the picture of who speaks, or {@code null} for none
     */
    public @Nullable ResourceKey getPortrait() {
        return this.portrait;
    }

    /**
     * @return the name of who speaks, or {@code null} for none
     */
    public @Nullable MapText getSpeaker() {
        return this.speaker;
    }

    /**
     * @return what is said
     */
    public @NotNull MapText getText() {
        return this.text;
    }

    /**
     * @return the sound that plays when the step starts, or {@code null} for none
     */
    public @Nullable SoundType getSound() {
        return this.sound;
    }

    /**
     * @return the lines the step adds to the objectives, in order
     */
    public @NotNull List<@NotNull MapText> getObjectives() {
        return this.objectives;
    }
}
