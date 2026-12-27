package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Holds the briefing of a map: the steps shown one after another before the game starts.
 */
public final class MapBriefing {
    /**
     * The briefing of a map that has none.
     */
    public static final @NotNull MapBriefing EMPTY = new MapBriefing(List.of());

    private static @Nullable MapText replace(@Nullable MapText current, @NotNull String key, @NotNull MapText text) {
        return current != null && key.equals(current.getKey()) ? text : current;
    }


    private final @NotNull List<@NotNull BriefingStep> steps;

    /**
     * Creates a {@link MapBriefing} instance.
     *
     * @param steps the steps in the order they show
     */
    public MapBriefing(@NotNull List<@NotNull BriefingStep> steps) {
        this.steps = List.copyOf(steps);
    }

    /**
     * @return the steps in the order they show, empty for a map without a briefing
     */
    public @NotNull List<@NotNull BriefingStep> getSteps() {
        return this.steps;
    }

    /**
     * @return the speakers, the texts and the objectives of the steps, in order; a text used twice is listed twice
     */
    public @NotNull List<@NotNull MapText> getTexts() {
        List<MapText> texts = new ArrayList<>();

        for (BriefingStep step : this.steps) {
            if (step.getSpeaker() != null) {
                texts.add(step.getSpeaker());
            }

            texts.add(step.getText());
            texts.addAll(step.getObjectives());
        }

        return texts;
    }


    /**
     * Returns the briefing with the texts of a key replaced.
     *
     * @param key  the key of the declared text
     * @param text the text that takes its place
     * @return the changed briefing, or this briefing if no step uses the text
     */
    public @NotNull MapBriefing withText(@NotNull String key, @NotNull MapText text) {
        if (this.getTexts().stream().noneMatch(used -> key.equals(used.getKey()))) {
            return this;
        }

        List<BriefingStep> changed = new ArrayList<>(this.steps.size());

        for (BriefingStep step : this.steps) {
            List<MapText> objectives = new ArrayList<>();

            for (MapText line : step.getObjectives()) {
                objectives.add(Objects.requireNonNull(replace(line, key, text)));
            }

            changed.add(new BriefingStep(step.getPortrait(), replace(step.getSpeaker(), key, text),
                                         Objects.requireNonNull(replace(step.getText(), key, text)), step.getSound(), objectives));
        }

        return new MapBriefing(changed);
    }
}
