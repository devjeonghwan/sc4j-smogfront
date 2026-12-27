package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Holds one trigger of a map while it is edited: the players it runs for, whether it repeats, whether it is switched off, and its conditions and
 * actions ({@link TriggerPart}). A trigger does not change; each change makes a new trigger.
 * <p>
 * Its map file form is the JSON object of the trigger list: {@code players} ({@code "all"} or a list of slots), {@code repeating},
 * {@code conditions} and {@code actions}, and {@code "off": true} for a trigger that is switched off ({@link CustomMapFormat#OFF}).
 * <p>
 * The first comment action of a trigger names it in the trigger list. A comment that starts with a name and a colon, such as
 * {@code Waves: second wave}, puts the trigger in the group of that name ({@link #findGroup()}).
 */
public final class EditorTrigger {
    /**
     * The field of the players of a trigger object.
     */
    public static final @NotNull String PLAYERS_FIELD = "players";
    /**
     * The field of whether a trigger repeats.
     */
    public static final @NotNull String REPEATING_FIELD = "repeating";
    /**
     * The type of the action that runs its trigger again the next time the conditions hold.
     */
    public static final @NotNull String REPEAT_ACTION = "repeat-trigger";
    /**
     * The field of the conditions of a trigger object.
     */
    public static final @NotNull String CONDITIONS_FIELD = "conditions";
    /**
     * The field of the actions of a trigger object.
     */
    public static final @NotNull String ACTIONS_FIELD = "actions";
    /**
     * The players value of a trigger that runs for every player.
     */
    public static final @NotNull String ALL_PLAYERS = "all";
    /**
     * The type of the action whose text names a trigger.
     */
    public static final @NotNull String COMMENT_TYPE = "comment";
    /**
     * The field of the text of a comment.
     */
    public static final @NotNull String COMMENT_TEXT = "text";

    private static final @NotNull String GROUP_SEPARATOR = ": ";

    /**
     * Creates an {@link EditorTrigger} instance from the JSON object of the map file.
     *
     * @param object the object
     * @return the created {@link EditorTrigger} instance
     * @throws IllegalArgumentException if a condition or an action has no type
     */
    public static @NotNull EditorTrigger of(@NotNull Map<@NotNull String, @Nullable Object> object) {
        List<Integer> slots = null;

        if (object.get(PLAYERS_FIELD) instanceof List<?> players) {
            slots = new ArrayList<>(players.size());

            for (Object player : players) {
                if (player instanceof Number slot) {
                    slots.add(slot.intValue());
                }
            }
        }

        return new EditorTrigger(slots, Boolean.TRUE.equals(object.get(REPEATING_FIELD)), Boolean.TRUE.equals(object.get(CustomMapFormat.OFF)),
                                 readParts(object.get(CONDITIONS_FIELD)), readParts(object.get(ACTIONS_FIELD)));
    }

    /**
     * Creates an {@link EditorTrigger} instance for the first player that runs once, without conditions and actions.
     *
     * @return the created {@link EditorTrigger} instance
     */
    public static @NotNull EditorTrigger create() {
        return new EditorTrigger(List.of(0), false, false, List.of(), List.of());
    }

    @SuppressWarnings("unchecked")
    private static @NotNull List<@NotNull TriggerPart> readParts(@Nullable Object parts) {
        List<TriggerPart> read = new ArrayList<>();

        if (parts instanceof List<?> elements) {
            for (Object element : elements) {
                if (element instanceof Map<?, ?> object) {
                    read.add(TriggerPart.of((Map<String, Object>) object));
                }
            }
        }

        return read;
    }

    private static @NotNull List<@NotNull Object> writeParts(@NotNull List<@NotNull TriggerPart> parts) {
        List<Object> written = new ArrayList<>(parts.size());

        for (TriggerPart part : parts) {
            written.add(part.toJson());
        }

        return written;
    }


    private final @Nullable List<@NotNull Integer> slots;
    private final boolean repeating;
    private final boolean off;

    private final @NotNull List<@NotNull TriggerPart> conditions;
    private final @NotNull List<@NotNull TriggerPart> actions;

    /**
     * Creates an {@link EditorTrigger} instance.
     *
     * @param slots      the slots of the players the trigger runs for, copied, or {@code null} for every player
     * @param repeating  {@code true} if the trigger runs each time its conditions hold, {@code false} if it runs once
     * @param off        {@code true} if the trigger is switched off, {@code false} otherwise
     * @param conditions the conditions, copied
     * @param actions    the actions, copied
     */
    public EditorTrigger(@Nullable List<@NotNull Integer> slots, boolean repeating, boolean off, @NotNull List<@NotNull TriggerPart> conditions,
                         @NotNull List<@NotNull TriggerPart> actions) {
        this.slots     = slots != null ? List.copyOf(slots) : null;
        this.repeating = repeating;
        this.off       = off;

        this.conditions = List.copyOf(conditions);
        this.actions    = List.copyOf(actions);
    }


    /**
     * @return the slots of the players the trigger runs for, rising as given, or {@code null} for every player
     */
    public @Nullable List<@NotNull Integer> getSlots() {
        return this.slots;
    }

    /**
     * @return {@code true} if the trigger is switched off, so that the game never runs it, {@code false} otherwise
     */
    public boolean isOff() {
        return this.off;
    }

    /**
     * @return the conditions
     */
    public @NotNull List<@NotNull TriggerPart> getConditions() {
        return this.conditions;
    }

    /**
     * @return the actions
     */
    public @NotNull List<@NotNull TriggerPart> getActions() {
        return this.actions;
    }


    /**
     * Tells whether the trigger runs each time its conditions hold: it repeats, or one of its actions runs it again.
     *
     * @return {@code true} if the trigger runs each time, {@code false} if it runs once
     */
    public boolean runsEachTime() {
        return this.repeating || this.actions.stream().anyMatch(action -> action.getType().equals(REPEAT_ACTION));
    }

    /**
     * Returns the trigger made to run once or each time its conditions hold: running once also drops the actions that run it again.
     *
     * @param eachTime {@code true} to run each time
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withRunsEachTime(boolean eachTime) {
        if (eachTime) {
            return this.withRepeating(true);
        }

        List<TriggerPart> kept = this.actions.stream().filter(action -> !action.getType().equals(REPEAT_ACTION)).toList();

        return new EditorTrigger(this.slots, false, this.off, this.conditions, kept);
    }

    /**
     * Returns the conditions or the actions.
     *
     * @param actions {@code true} for the actions, {@code false} for the conditions
     * @return the parts
     */
    public @NotNull List<@NotNull TriggerPart> getParts(boolean actions) {
        return actions ? this.actions : this.conditions;
    }

    /**
     * @return the text of the first comment action, or {@code null} if the trigger has none or it is empty
     */
    public @Nullable String findComment() {
        for (TriggerPart action : this.actions) {
            if (action.getType().equals(COMMENT_TYPE) && action.findValue(COMMENT_TEXT) instanceof String text && !text.isBlank()) {
                return text;
            }
        }

        return null;
    }

    /**
     * @return the group of the trigger: the start of its comment before a colon, or {@code null} if the comment has none
     */
    public @Nullable String findGroup() {
        String comment = this.findComment();
        int separator = comment != null ? comment.indexOf(GROUP_SEPARATOR) : -1;

        return separator > 0 ? comment.substring(0, separator).strip() : null;
    }

    /**
     * @return the title of the trigger: its comment after the group, or {@code null} if it has no comment
     */
    public @Nullable String findTitle() {
        String comment = this.findComment();
        int separator = comment != null ? comment.indexOf(GROUP_SEPARATOR) : -1;

        return separator > 0 ? comment.substring(separator + GROUP_SEPARATOR.length()).strip() : comment;
    }

    /**
     * Returns the trigger with other players.
     *
     * @param slots the slots of the players, or {@code null} for every player
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withSlots(@Nullable List<@NotNull Integer> slots) {
        return new EditorTrigger(slots, this.repeating, this.off, this.conditions, this.actions);
    }

    /**
     * Returns the trigger that runs once or each time.
     *
     * @param repeating {@code true} to run each time its conditions hold
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withRepeating(boolean repeating) {
        return new EditorTrigger(this.slots, repeating, this.off, this.conditions, this.actions);
    }

    /**
     * Returns the trigger switched on or off.
     *
     * @param off {@code true} to switch it off
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withOff(boolean off) {
        return new EditorTrigger(this.slots, this.repeating, off, this.conditions, this.actions);
    }

    /**
     * Returns the trigger with other conditions or actions.
     *
     * @param actions {@code true} to change the actions, {@code false} the conditions
     * @param parts   the parts
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withParts(boolean actions, @NotNull List<@NotNull TriggerPart> parts) {
        return actions ? new EditorTrigger(this.slots, this.repeating, this.off, this.conditions, parts)
                       : new EditorTrigger(this.slots, this.repeating, this.off, parts, this.actions);
    }

    /**
     * Returns the trigger with a group: the comment gets the group name before a colon, or a first comment action if it has none.
     *
     * @param group the name of the group, or {@code null} or blank for none
     * @return the changed trigger
     */
    public @NotNull EditorTrigger withGroup(@Nullable String group) {
        String title = Objects.requireNonNullElse(this.findTitle(), "");
        String comment = group == null || group.isBlank() ? title : group.strip() + GROUP_SEPARATOR + title;
        List<TriggerPart> changed = new ArrayList<>(this.actions);

        for (int index = 0; index < changed.size(); index++) {
            if (changed.get(index).getType().equals(COMMENT_TYPE)) {
                changed.set(index, changed.get(index).withValue(COMMENT_TEXT, comment));

                return this.withParts(true, changed);
            }
        }

        if (comment.isEmpty()) {
            return this;
        }

        Map<String, Object> created = new LinkedHashMap<>();

        created.put(TriggerPart.TYPE_FIELD, COMMENT_TYPE);
        created.put(COMMENT_TEXT, comment);
        changed.addFirst(TriggerPart.of(created));

        return this.withParts(true, changed);
    }

    /**
     * @return the JSON object of the map file
     */
    public @NotNull Map<@NotNull String, @Nullable Object> toJson() {
        Map<String, Object> object = new LinkedHashMap<>();
        List<Object> slotValues = new ArrayList<>();

        if (this.slots != null) {
            for (int slot : this.slots) {
                slotValues.add((long) slot);
            }
        }

        object.put(PLAYERS_FIELD, this.slots != null ? slotValues : ALL_PLAYERS);
        object.put(REPEATING_FIELD, this.repeating);
        object.put(CONDITIONS_FIELD, writeParts(this.conditions));
        object.put(ACTIONS_FIELD, writeParts(this.actions));

        if (this.off) {
            object.put(CustomMapFormat.OFF, true);
        }

        return object;
    }

    /**
     * Checks whether an object is a trigger with the same players, flags and parts.
     *
     * @param other the object
     * @return {@code true} if it is an equal trigger, {@code false} otherwise
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof EditorTrigger trigger && Objects.equals(this.slots, trigger.slots) && this.repeating == trigger.repeating &&
               this.off == trigger.off && this.conditions.equals(trigger.conditions) && this.actions.equals(trigger.actions);
    }

    /**
     * @return a hash of the players, flags and parts
     */
    @Override
    public int hashCode() {
        return Objects.hash(this.slots, this.repeating, this.off, this.conditions, this.actions);
    }

    /**
     * @return the JSON object, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.toJson().toString();
    }
}
