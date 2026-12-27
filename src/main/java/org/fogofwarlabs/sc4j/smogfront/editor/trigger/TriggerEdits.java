package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Changes the trigger list of an edited map: adds, duplicates, removes, moves and switches triggers on and off, and changes the players, the
 * conditions and the actions of one trigger. Each change runs through the change recorder of the editor, so that it is one step of the
 * map's history and can be taken back.
 */
public final class TriggerEdits {
    private final @NotNull EditorMap map;
    private final @NotNull Consumer<@NotNull Runnable> change;

    /**
     * Creates a {@link TriggerEdits} instance.
     *
     * @param map    the edited map
     * @param change records a change of the map: runs the change and keeps it in the history of the edits
     */
    public TriggerEdits(@NotNull EditorMap map, @NotNull Consumer<@NotNull Runnable> change) {
        this.map    = map;
        this.change = change;
    }


    /**
     * @return the edited map
     */
    public @NotNull EditorMap getMap() {
        return this.map;
    }

    /**
     * @return the triggers of the map in order
     */
    public @NotNull List<@NotNull EditorTrigger> getTriggers() {
        List<EditorTrigger> triggers = new ArrayList<>();

        for (Map<String, Object> object : this.map.getTriggers()) {
            triggers.add(EditorTrigger.of(object));
        }

        return triggers;
    }

    /**
     * @return the number of triggers
     */
    public int getCount() {
        return this.map.getTriggers().size();
    }

    /**
     * Switches a trigger on or off; the game never runs a trigger that is off.
     *
     * @param index the position of the trigger
     * @param off   {@code true} to switch it off, {@code false} to switch it on
     */
    public void setOff(int index, boolean off) {
        this.replace(index, this.getTrigger(index).withOff(off));
    }

    /**
     * Puts a trigger in a group, or in none.
     *
     * @param index the position of the trigger
     * @param group the name of the group, or {@code null} or blank for none
     */
    public void setGroup(int index, @Nullable String group) {
        this.replace(index, this.getTrigger(index).withGroup(group));
    }

    /**
     * Replaces a condition or an action of a trigger.
     *
     * @param index     the position of the trigger
     * @param actions   {@code true} for an action, {@code false} for a condition
     * @param partIndex the position of the part
     * @param part      the new part
     */
    public void setPart(int index, boolean actions, int partIndex, @NotNull TriggerPart part) {
        EditorTrigger trigger = this.getTrigger(index);
        List<TriggerPart> parts = new ArrayList<>(trigger.getParts(actions));

        parts.set(partIndex, part);
        this.replace(index, trigger.withParts(actions, parts));
    }

    /**
     * Changes one field value of a condition or an action of a trigger.
     *
     * @param index     the position of the trigger
     * @param actions   {@code true} for an action, {@code false} for a condition
     * @param partIndex the position of the part
     * @param field     the name of the field
     * @param value     the value in map file form, or {@code null} to take it away
     */
    public void setValue(int index, boolean actions, int partIndex, @NotNull String field, @Nullable Object value) {
        this.setPart(index, actions, partIndex, this.getTrigger(index).getParts(actions).get(partIndex).withValue(field, value));
    }

    /**
     * Changes the players a trigger runs for.
     *
     * @param index the position of the trigger
     * @param slots the slots of the players, or {@code null} for every player
     */
    public void setSlots(int index, @Nullable List<@NotNull Integer> slots) {
        this.replace(index, this.getTrigger(index).withSlots(slots));
    }

    /**
     * Makes a trigger run once or each time its conditions hold; running once also drops the actions that run it again.
     *
     * @param index    the position of the trigger
     * @param eachTime {@code true} to run each time, {@code false} to run once
     */
    public void setRunsEachTime(int index, boolean eachTime) {
        this.replace(index, this.getTrigger(index).withRunsEachTime(eachTime));
    }


    /**
     * Returns a trigger.
     *
     * @param index the position of the trigger
     * @return the trigger
     * @throws IndexOutOfBoundsException if there is no trigger at the position
     */
    public @NotNull EditorTrigger getTrigger(int index) {
        return EditorTrigger.of(this.map.getTriggers().get(index));
    }

    /**
     * Adds a trigger.
     *
     * @param index   the position of the new trigger, from {@code 0} to the count
     * @param trigger the trigger
     * @return the position of the new trigger
     */
    public int add(int index, @NotNull EditorTrigger trigger) {
        int position = Math.clamp(index, 0, this.getCount());

        this.changeList(triggers -> triggers.add(position, trigger.toJson()));

        return position;
    }

    /**
     * Adds a copy of a trigger after it.
     *
     * @param index the position of the trigger
     * @return the position of the copy
     */
    public int duplicate(int index) {
        return this.add(index + 1, this.getTrigger(index));
    }

    /**
     * Removes a trigger.
     *
     * @param index the position of the trigger
     */
    public void remove(int index) {
        this.changeList(triggers -> triggers.remove(index));
    }

    /**
     * Moves a trigger up or down the list.
     *
     * @param index  the position of the trigger
     * @param offset the positions to move, negative to move up
     * @return the new position of the trigger
     */
    public int move(int index, int offset) {
        int position = Math.clamp(index + offset, 0, this.getCount() - 1);

        if (position != index) {
            this.changeList(triggers -> triggers.add(position, triggers.remove(index)));
        }

        return position;
    }

    /**
     * Replaces a trigger.
     *
     * @param index   the position of the trigger
     * @param trigger the new trigger
     */
    public void replace(int index, @NotNull EditorTrigger trigger) {
        if (!trigger.equals(this.getTrigger(index))) {
            this.changeList(triggers -> triggers.set(index, trigger.toJson()));
        }
    }

    /**
     * Adds a condition or an action to a trigger.
     *
     * @param index    the position of the trigger
     * @param actions  {@code true} for an action, {@code false} for a condition
     * @param position the position of the new part, from {@code 0} to the count of parts
     * @param part     the part
     * @return the position of the new part
     */
    public int addPart(int index, boolean actions, int position, @NotNull TriggerPart part) {
        EditorTrigger trigger = this.getTrigger(index);
        List<TriggerPart> parts = new ArrayList<>(trigger.getParts(actions));
        int partIndex = Math.clamp(position, 0, parts.size());

        parts.add(partIndex, part);
        this.replace(index, trigger.withParts(actions, parts));

        return partIndex;
    }

    /**
     * Removes a condition or an action of a trigger.
     *
     * @param index     the position of the trigger
     * @param actions   {@code true} for an action, {@code false} for a condition
     * @param partIndex the position of the part
     */
    public void removePart(int index, boolean actions, int partIndex) {
        EditorTrigger trigger = this.getTrigger(index);
        List<TriggerPart> parts = new ArrayList<>(trigger.getParts(actions));

        parts.remove(partIndex);
        this.replace(index, trigger.withParts(actions, parts));
    }

    /**
     * Adds a copy of a condition or an action after it.
     *
     * @param index     the position of the trigger
     * @param actions   {@code true} for an action, {@code false} for a condition
     * @param partIndex the position of the part
     * @return the position of the copy
     */
    public int duplicatePart(int index, boolean actions, int partIndex) {
        return this.addPart(index, actions, partIndex + 1, this.getTrigger(index).getParts(actions).get(partIndex));
    }

    /**
     * Moves a condition or an action up or down in its trigger.
     *
     * @param index     the position of the trigger
     * @param actions   {@code true} for an action, {@code false} for a condition
     * @param partIndex the position of the part
     * @param offset    the positions to move, negative to move up
     * @return the new position of the part
     */
    public int movePart(int index, boolean actions, int partIndex, int offset) {
        EditorTrigger trigger = this.getTrigger(index);
        List<TriggerPart> parts = new ArrayList<>(trigger.getParts(actions));
        int position = Math.clamp(partIndex + offset, 0, parts.size() - 1);

        if (position != partIndex) {
            parts.add(position, parts.remove(partIndex));
            this.replace(index, trigger.withParts(actions, parts));
        }

        return position;
    }

    private void changeList(@NotNull Consumer<@NotNull List<@NotNull Map<@NotNull String, @Nullable Object>>> edit) {
        this.change.accept(() -> {
            List<Map<String, Object>> triggers = new ArrayList<>(this.map.getTriggers());

            edit.accept(triggers);
            this.map.setTriggers(triggers);
        });
    }
}
