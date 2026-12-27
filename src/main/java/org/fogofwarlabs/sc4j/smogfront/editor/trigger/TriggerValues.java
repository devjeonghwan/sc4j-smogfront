package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Names the values of the fields of conditions and actions in the language of the window, and lists the values a field can take on an edited
 * map: its players, forces, locations, variables, named units and texts, and the content types of the game.
 * <p>
 * Values are in their map file form: a player is {@code "current"}, a slot number, {@code "all"}, {@code "allies"}, {@code "enemies"},
 * {@code "neutral"} or an object that names a force ({@link #createForceValue}); a content type is its content id; a text is
 * {@code "@key"}, a text in place or an object of one text per language. The players of a whole trigger are a list of slots or {@code "all"}.
 */
public final class TriggerValues {
    /**
     * The player value of the player whose triggers run.
     */
    public static final @NotNull String CURRENT_PLAYER = "current";
    /**
     * The players value of every player.
     */
    public static final @NotNull String ALL_PLAYERS = "all";
    /**
     * The players value of the allies of the current player.
     */
    public static final @NotNull String ALLIES = "allies";
    /**
     * The players value of the enemies of the current player.
     */
    public static final @NotNull String ENEMIES = "enemies";
    /**
     * The players value of the neutral player.
     */
    public static final @NotNull String NEUTRAL = "neutral";
    /**
     * The comparisons, in map files.
     */
    public static final @NotNull List<@NotNull String> COMPARISONS = List.of("at-least", "at-most", "exactly");

    private static final int TEXT_LENGTH = 160;
    private static final @NotNull String ELLIPSIS = "...";
    private static final @NotNull String OPENING_QUOTE = "\"";
    private static final @NotNull String CLOSING_QUOTE = "\"";
    private static final @NotNull String LIST_SEPARATOR = ", ";
    private static final char FOLDER_SEPARATOR = '/';
    private static final char WORD_SEPARATOR = '-';

    /**
     * Checks whether two values in map file form are the same: numbers by their value, other values by equality.
     *
     * @param first  the first value
     * @param second the second value
     * @return {@code true} if they are the same, {@code false} otherwise
     */
    public static boolean isSame(@Nullable Object first, @Nullable Object second) {
        if (first instanceof Number one && second instanceof Number other) {
            return one.longValue() == other.longValue();
        }

        Integer force = findForceNumber(first);

        return force != null ? force.equals(findForceNumber(second)) : Objects.equals(first, second);
    }

    /**
     * Creates the player value of a force.
     *
     * @param number the number of the force
     * @return the value in map file form
     */
    public static @NotNull Map<@NotNull String, @NotNull Object> createForceValue(int number) {
        Map<String, Object> value = new LinkedHashMap<>();

        value.put(TriggerPart.TYPE_FIELD, TriggerTypeRegistry.FORCE);
        value.put(TriggerTypeRegistry.FORCE, (long) number);

        return value;
    }

    /**
     * Finds the force a player value names.
     *
     * @param value the value in map file form, or {@code null} for none
     * @return the number of the force, or {@code null} if the value names no force
     */
    public static @Nullable Integer findForceNumber(@Nullable Object value) {
        return value instanceof Map<?, ?> fields && TriggerTypeRegistry.FORCE.equals(fields.get(TriggerPart.TYPE_FIELD)) &&
               fields.get(TriggerTypeRegistry.FORCE) instanceof Number number ? number.intValue() : null;
    }


    private final @NotNull SmogfrontContent content;
    private final @NotNull GameTexts gameTexts;
    private final @NotNull TriggerTexts texts;
    private final @NotNull EditorMap map;

    /**
     * Creates a {@link TriggerValues} instance.
     *
     * @param content   the game's content
     * @param gameTexts the texts of the game, which name the content types
     * @param texts     the texts of the trigger window
     * @param map       the edited map
     */
    public TriggerValues(@NotNull SmogfrontContent content, @NotNull GameTexts gameTexts, @NotNull TriggerTexts texts, @NotNull EditorMap map) {
        this.content   = content;
        this.gameTexts = gameTexts;
        this.texts     = texts;
        this.map       = map;
    }


    /**
     * @return the texts of the trigger window
     */
    public @NotNull TriggerTexts getTexts() {
        return this.texts;
    }

    /**
     * @return the edited map
     */
    public @NotNull EditorMap getMap() {
        return this.map;
    }

    /**
     * @return the game's content
     */
    public @NotNull SmogfrontContent getContent() {
        return this.content;
    }

    /**
     * @return the tag of the language of the window, such as {@code en}
     */
    public @NotNull String getLanguageTag() {
        return this.texts.getLanguage().getTag();
    }


    /**
     * Returns the shown name of a value of a field.
     *
     * @param field the field
     * @param value the value in map file form, or {@code null} for none
     * @return the name
     */
    public @NotNull String getName(@NotNull TriggerField field, @Nullable Object value) {
        return switch (field.getKind()) {
            case PLAYER, VARIABLE_PLAYER -> this.getPlayersName(value);
            case UNIT_TYPE -> value != null ? this.getContentName(UnitType.KIND, value) : this.texts.get(TriggerText.VALUE_ANY_UNIT);
            case UNIT_TAG -> value != null ? this.getContentName(UnitTag.KIND, value) : this.texts.get(TriggerText.VALUE_NONE);
            case RESOURCE_KIND -> value != null ? this.getContentName(ResourceKind.KIND, value) : this.texts.get(TriggerText.VALUE_NONE);
            case SOUND -> value != null ? this.getContentName(SoundType.KIND, value) : this.texts.get(TriggerText.VALUE_NONE);
            case ORDER -> value != null ? this.getContentName(OrderType.KIND, value) : this.texts.get(TriggerText.VALUE_NONE);
            case LOCATION, VARIABLE, NAMED_UNIT -> value != null ? String.valueOf(value) : this.texts.get(TriggerText.VALUE_NONE);
            case TEXT -> value != null ? this.getQuotedText(value) : this.texts.get(TriggerText.VALUE_NONE);
            case COMPARISON, CHOICE -> value != null ? this.texts.getChoiceName(field.getName(), String.valueOf(value))
                                                     : this.texts.get(TriggerText.VALUE_NONE);
            case BOOLEAN -> this.texts.get(Boolean.TRUE.equals(value) ? TriggerText.VALUE_TRUE : TriggerText.VALUE_FALSE);
            case NUMBER, TIMER -> value instanceof Number number ? Long.toString(number.longValue()) : value != null ? String.valueOf(value) : "0";
        };
    }

    /**
     * Returns the shown name of a player or a group of players, or of the players of a whole trigger.
     *
     * @param value the value in map file form: a player or group value, a list of slots, or {@code null} for the current player
     * @return the name
     */
    public @NotNull String getPlayersName(@Nullable Object value) {
        if (value instanceof List<?> slots) {
            List<String> names = new ArrayList<>(slots.size());

            for (Object slot : slots) {
                names.add(this.getPlayersName(slot));
            }

            return names.isEmpty() ? this.texts.get(TriggerText.VALUE_NONE) : String.join(LIST_SEPARATOR, names);
        }

        if (value instanceof Number slot) {
            return this.getSlotName(slot.intValue());
        }

        Integer force = findForceNumber(value);

        if (force != null) {
            return this.getForceName(force);
        }

        String name = value != null ? String.valueOf(value) : CURRENT_PLAYER;

        return switch (name) {
            case CURRENT_PLAYER -> this.texts.get(TriggerText.VALUE_CURRENT);
            case ALL_PLAYERS -> this.texts.get(TriggerText.VALUE_ALL);
            case ALLIES -> this.texts.get(TriggerText.VALUE_ALLIES);
            case ENEMIES -> this.texts.get(TriggerText.VALUE_ENEMIES);
            case NEUTRAL -> this.texts.get(TriggerText.VALUE_NEUTRAL);
            default -> name;
        };
    }

    /**
     * Returns the shown name of a player slot: the name the map gives the player, else its number from {@code 1}, or the neutral name for the
     * neutral slot.
     *
     * @param slot the slot
     * @return the name
     */
    public @NotNull String getSlotName(int slot) {
        if (slot == this.map.getNeutralSlot()) {
            return this.texts.get(TriggerText.VALUE_NEUTRAL);
        }

        CustomMapData customMap = this.map.getCustomMap();
        MapPlayer player = customMap != null ? customMap.findPlayer(slot) : null;
        MapText name = player != null ? player.getName() : null;

        return name != null ? name.get(this.getLanguageTag()) : this.texts.format(TriggerText.VALUE_PLAYER, slot + 1);
    }

    private @NotNull String getForceName(int number) {
        CustomMapData customMap = this.map.getCustomMap();
        MapForce force = customMap != null ? customMap.findForce(number) : null;

        return force != null ? force.getName().get(this.getLanguageTag()) : this.texts.format(TriggerText.VALUE_FORCE, number);
    }

    /**
     * Returns the shown name of a content type by its content id: the name of a unit type, an order or a resource kind as the game shows it, the
     * name of a unit tag, or the last part of the name of a sound in words.
     *
     * @param kind  the kind of the type
     * @param value the content id
     * @return the name, or the id if the content has no such type
     */
    public @NotNull String getContentName(@NotNull ContentKind<?> kind, @NotNull Object value) {
        ContentType type = this.findType(kind, value);

        if (type == null) {
            return String.valueOf(value);
        }

        if (kind == UnitTag.KIND) {
            return this.gameTexts.getTagName(type.getId().getName());
        }

        if (kind == SoundType.KIND) {
            String name = type.getId().getName();
            String last = name.substring(name.lastIndexOf(FOLDER_SEPARATOR) + 1).replace(WORD_SEPARATOR, ' ');

            return last.isEmpty() ? name : last.substring(0, 1).toUpperCase(Locale.ROOT) + last.substring(1);
        }

        return this.gameTexts.getName(type);
    }

    /**
     * Finds a content type by its content id.
     *
     * @param kind  the kind of the type
     * @param value the content id in map file form
     * @return the type, or {@code null} if the value is no content id of a type of the kind
     */
    public @Nullable ContentType findType(@NotNull ContentKind<?> kind, @Nullable Object value) {
        if (!(value instanceof String text)) {
            return null;
        }

        try {
            return this.content.getSchema().getTypes(kind).find(ContentId.parse(text));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Returns a text value as it shows in a sentence: its text in the language in quotes, shortened when it is long.
     *
     * @param value the value: {@code "@key"}, a text in place or an object of one text per language
     * @return the shown text
     */
    public @NotNull String getQuotedText(@NotNull Object value) {
        String text = this.getText(value);
        String line = text.replace('\n', ' ').strip();

        if (line.isEmpty()) {
            return this.texts.get(TriggerText.VALUE_EMPTY);
        }

        return OPENING_QUOTE + (line.length() > TEXT_LENGTH ? line.substring(0, TEXT_LENGTH).strip() + ELLIPSIS : line) + CLOSING_QUOTE;
    }

    /**
     * Returns a text value in the language of the window.
     *
     * @param value the value: {@code "@key"}, a text in place or an object of one text per language
     * @return the text, or the value itself for a key the map does not declare
     */
    public @NotNull String getText(@NotNull Object value) {
        if (value instanceof Map<?, ?> translations) {
            String language = translations.containsKey(this.getLanguageTag()) ? this.getLanguageTag() : MapText.DEFAULT_LANGUAGE;
            Object text = translations.get(language);

            return text != null ? String.valueOf(text) : "";
        }

        String text = String.valueOf(value);
        CustomMapData customMap = this.map.getCustomMap();

        if (text.startsWith(MapText.KEY_PREFIX) && customMap != null) {
            MapText declared = customMap.findText(text.substring(MapText.KEY_PREFIX.length()));

            return declared != null ? declared.get(this.getLanguageTag()) : text;
        }

        return text;
    }

    /**
     * Lists the values a field can take, with their names, for a field whose values are chosen from a list.
     *
     * @param field the field
     * @return the values and names, empty for a field whose value is typed (a number, a timer or a text)
     */
    public @NotNull List<@NotNull TriggerChoice> getChoices(@NotNull TriggerField field) {
        List<TriggerChoice> choices = new ArrayList<>();

        switch (field.getKind()) {
            case PLAYER, VARIABLE_PLAYER -> this.addPlayers(choices);
            case UNIT_TYPE -> this.addTypes(choices, UnitType.KIND);
            case UNIT_TAG -> this.addTypes(choices, UnitTag.KIND);
            case RESOURCE_KIND -> this.addTypes(choices, ResourceKind.KIND);
            case SOUND -> this.addTypes(choices, SoundType.KIND);
            case ORDER -> this.addTypes(choices, OrderType.KIND);
            case LOCATION -> {
                for (RectangleRegion location : this.map.getLocations()) {
                    choices.add(new TriggerChoice(location.getName(), location.getName()));
                }
            }
            case VARIABLE -> {
                for (TriggerVariable variable : this.getCustomMapVariables()) {
                    choices.add(new TriggerChoice(variable.getName(), variable.getName()));
                }
            }
            case NAMED_UNIT -> {
                CustomMapData customMap = this.map.getCustomMap();

                for (NamedUnit unit : customMap != null ? customMap.getNamedUnits() : List.<NamedUnit>of()) {
                    choices.add(new TriggerChoice(unit.getName(), unit.getName()));
                }
            }
            case COMPARISON -> {
                for (String comparison : COMPARISONS) {
                    choices.add(new TriggerChoice(comparison, this.texts.getChoiceName(field.getName(), comparison)));
                }
            }
            case CHOICE -> {
                for (String choice : field.getChoices()) {
                    choices.add(new TriggerChoice(choice, this.texts.getChoiceName(field.getName(), choice)));
                }
            }
            case BOOLEAN -> {
                choices.add(new TriggerChoice(true, this.texts.get(TriggerText.VALUE_TRUE)));
                choices.add(new TriggerChoice(false, this.texts.get(TriggerText.VALUE_FALSE)));
            }
            case NUMBER, TIMER, TEXT -> {
            }
        }

        return choices;
    }

    private @NotNull List<@NotNull TriggerVariable> getCustomMapVariables() {
        CustomMapData customMap = this.map.getCustomMap();

        return customMap != null ? customMap.getVariables() : List.of();
    }

    /**
     * Checks whether a condition or an action takes a field on the edited map: the players of a variable stand only with a variable held for each
     * player.
     *
     * @param descriptor the type of the part
     * @param part       the condition or the action
     * @param field      the field
     * @return {@code true} if the part takes the field, {@code false} otherwise
     */
    public boolean takesField(@NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part, @NotNull TriggerField field) {
        return field.getKind() != TriggerField.Kind.VARIABLE_PLAYER || !TriggerReferences.namesGameVariable(this.map, descriptor, part);
    }

    private void addPlayers(@NotNull List<@NotNull TriggerChoice> choices) {
        choices.add(new TriggerChoice(CURRENT_PLAYER, this.texts.get(TriggerText.VALUE_CURRENT)));

        for (String group : List.of(ALL_PLAYERS, ALLIES, ENEMIES, NEUTRAL)) {
            choices.add(new TriggerChoice(group, this.getPlayersName(group)));
        }

        for (int slot = 0; slot < this.map.getNeutralSlot(); slot++) {
            choices.add(new TriggerChoice((long) slot, this.getSlotName(slot)));
        }

        CustomMapData customMap = this.map.getCustomMap();

        if (customMap != null) {
            for (MapForce force : customMap.getForces()) {
                Object value = createForceValue(force.getNumber());

                choices.add(new TriggerChoice(value, this.getPlayersName(value)));
            }
        }
    }

    private void addTypes(@NotNull List<@NotNull TriggerChoice> choices, @NotNull ContentKind<?> kind) {
        for (ContentType type : this.content.getSchema().getTypes(kind).getTypes()) {
            String id = type.getId().toString();

            choices.add(new TriggerChoice(id, this.getContentName(kind, id)));
        }
    }
}
