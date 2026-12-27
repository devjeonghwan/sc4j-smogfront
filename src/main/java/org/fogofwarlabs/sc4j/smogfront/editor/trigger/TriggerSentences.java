package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerField;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerTypeDescriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Builds the sentences that show conditions, actions and the run of a trigger ({@link TriggerSentence}) from the sentence templates of the
 * window's texts ({@link TriggerTexts#findSentence}) and the names of the values ({@link TriggerValues}).
 * <p>
 * A template is text with marks:
 * <ul>
 *     <li>{@code {field}} shows the value of a field, its set value or else its default, as a link.</li>
 *     <li>{@code {field|particle}} adds a Korean particle in the form that fits the shown value ({@link KoreanParticleUtils}).</li>
 *     <li>{@code {field:value=text;value=text}} names some values of the field in this sentence, such as {@code {amount:-1=all}}.</li>
 *     <li>{@code [text|other]} shows the text when the first field in it is set. Otherwise it shows the other text: one with fields is shown as
 *     a template and the first field comes after the sentence as an extra link; a plain one is the link of the first field; an empty one shows
 *     nothing, and the first field comes after the sentence as an extra link.</li>
 * </ul>
 * A type whose template differs by the choice of a choice field has a template for that choice; the type's own template serves the other
 * choices. A type without template shows its name and its fields.
 */
public final class TriggerSentences {
    /**
     * The name of the run of a whole trigger, whose template is {@code sentence_trigger}.
     */
    public static final @NotNull String TRIGGER_TYPE = "trigger";
    /**
     * The field of the run of a trigger that tells whether it runs once or each time its conditions hold.
     */
    public static final @NotNull TriggerField REPEATING = TriggerField.choice("repeating", "once", "once", "each-time");
    /**
     * The field of the players a trigger runs for: a list of slots or {@code "all"}.
     */
    public static final @NotNull TriggerField TRIGGER_PLAYERS = TriggerField.required(EditorTrigger.PLAYERS_FIELD, TriggerField.Kind.PLAYER);
    /**
     * The fields of the run of a trigger, as the type of its sentence.
     */
    public static final @NotNull TriggerTypeDescriptor TRIGGER = new TriggerTypeDescriptor(TRIGGER_TYPE, TriggerTypeDescriptor.Category.ACTION,
                                                                                           List.of(TRIGGER_PLAYERS, REPEATING));
    /**
     * The value of {@link #REPEATING} for a trigger that runs each time its conditions hold.
     */
    public static final @NotNull String EACH_TIME = "each-time";

    private static final char SLOT_START = '{';
    private static final char SLOT_END = '}';

    private static final char OPTION_START = '[';
    private static final char OPTION_SEPARATOR = '|';
    private static final char OPTION_END = ']';

    private static final char NAMES_START = ':';
    private static final char NAMES_SEPARATOR = ';';
    private static final char NAME_SEPARATOR = '=';

    private static final @NotNull String FIELD_SEPARATOR = ", ";
    private static final @NotNull String NAME_VALUE_SEPARATOR = ": ";

    private static final @NotNull Set<TriggerField.@NotNull Kind> OWN_NAMES = EnumSet.of(TriggerField.Kind.LOCATION, TriggerField.Kind.VARIABLE,
                                                                                         TriggerField.Kind.NAMED_UNIT, TriggerField.Kind.TEXT);

    /**
     * Marks one element of a parsed template.
     */
    private sealed interface Element permits Text, Slot, Option {
    }

    /**
     * Holds plain text of a template.
     */
    private static final class Text implements Element {
        private final @NotNull String text;

        private Text(@NotNull String text) {
            this.text = text;
        }
    }

    /**
     * Holds the mark of a field's value: the field, own names of some values, and a particle.
     */
    private static final class Slot implements Element {
        private final @NotNull String field;
        private final @NotNull Map<@NotNull String, @NotNull String> names;
        private final @Nullable String particle;

        private Slot(@NotNull String field, @NotNull Map<@NotNull String, @NotNull String> names, @Nullable String particle) {
            this.field    = field;
            this.names    = Map.copyOf(names);
            this.particle = particle;
        }
    }

    /**
     * Holds a part shown when its first field is set, and the other part.
     */
    private static final class Option implements Element {
        private final @NotNull List<@NotNull Element> shown;
        private final @NotNull List<@NotNull Element> other;

        private Option(@NotNull List<@NotNull Element> shown, @NotNull List<@NotNull Element> other) {
            this.shown = List.copyOf(shown);
            this.other = List.copyOf(other);
        }
    }

    /**
     * Creates the part that holds the run of a trigger: its players and whether it runs each time, by its own switch or by an action that runs
     * it again, as the fields of {@link #TRIGGER}.
     *
     * @param trigger the trigger
     * @return the part
     */
    public static @NotNull TriggerPart createRunPart(@NotNull EditorTrigger trigger) {
        Map<String, Object> object = new LinkedHashMap<>();
        List<Integer> slots = trigger.getSlots();

        object.put(TriggerPart.TYPE_FIELD, TRIGGER_TYPE);
        object.put(TRIGGER_PLAYERS.getName(), slots != null ? slots.stream().map(Integer::longValue).toList() : EditorTrigger.ALL_PLAYERS);
        object.put(REPEATING.getName(), trigger.runsEachTime() ? EACH_TIME : REPEATING.getDefaultValue());

        return TriggerPart.of(object);
    }

    /**
     * Returns the fields a template names.
     *
     * @param template the template
     * @return the names of the fields in order of their marks
     */
    public static @NotNull List<@NotNull String> getFieldNames(@NotNull String template) {
        List<String> names = new ArrayList<>();

        collectNames(parse(template), names);

        return names;
    }

    private static void collectNames(@NotNull List<@NotNull Element> elements, @NotNull List<@NotNull String> names) {
        for (Element element : elements) {
            if (element instanceof Slot slot) {
                names.add(slot.field);
            } else if (element instanceof Option option) {
                collectNames(option.shown, names);
                collectNames(option.other, names);
            }
        }
    }

    private static @Nullable Slot findFirstSlot(@NotNull List<@NotNull Element> elements) {
        for (Element element : elements) {
            if (element instanceof Slot slot) {
                return slot;
            }

            if (element instanceof Option option) {
                Slot first = findFirstSlot(option.shown);

                if (first != null) {
                    return first;
                }
            }
        }

        return null;
    }

    /**
     * Puts the first letter of a sentence in upper case, unless it starts with a name the map gives.
     */
    private static void capitalize(@NotNull List<TriggerSentence.@NotNull Piece> pieces) {
        if (pieces.isEmpty() || pieces.getFirst().getText().isEmpty()) {
            return;
        }

        TriggerSentence.Piece first = pieces.getFirst();
        String text = first.getText();
        TriggerField field = first.findField();

        if (field != null && OWN_NAMES.contains(field.getKind())) {
            return;
        }

        if (Character.isLowerCase(text.charAt(0))) {
            String capitalized = text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);

            pieces.set(0, new TriggerSentence.Piece(capitalized, first.findField(), first.isExtra()));
        }
    }

    private static @NotNull String toKey(@NotNull Object value) {
        return value instanceof Number number ? Long.toString(number.longValue()) : String.valueOf(value);
    }

    private static @NotNull List<@NotNull Element> parse(@NotNull String template) {
        int[] position = {0};
        List<Element> elements = parse(template, position, false);

        if (position[0] < template.length()) {
            elements.add(new Text(template.substring(position[0])));
        }

        return elements;
    }

    /**
     * Reads elements up to the end of the template, or inside an option up to its separator or end.
     */
    private static @NotNull List<@NotNull Element> parse(@NotNull String template, int @NotNull [] position, boolean inOption) {
        List<Element> elements = new ArrayList<>();
        StringBuilder text = new StringBuilder();

        while (position[0] < template.length()) {
            char character = template.charAt(position[0]);

            if (inOption && (character == OPTION_SEPARATOR || character == OPTION_END)) {
                break;
            }

            if (character == SLOT_START || character == OPTION_START) {
                if (!text.isEmpty()) {
                    elements.add(new Text(text.toString()));
                    text.setLength(0);
                }

                elements.add(character == SLOT_START ? parseSlot(template, position) : parseOption(template, position));
            } else {
                text.append(character);
                position[0]++;
            }
        }

        if (!text.isEmpty()) {
            elements.add(new Text(text.toString()));
        }

        return elements;
    }

    private static @NotNull Element parseSlot(@NotNull String template, int @NotNull [] position) {
        int end = template.indexOf(SLOT_END, position[0]);

        if (end < 0) {
            String rest = template.substring(position[0]);

            position[0] = template.length();

            return new Text(rest);
        }

        String mark = template.substring(position[0] + 1, end);
        int particleStart = mark.indexOf(OPTION_SEPARATOR);
        String particle = particleStart >= 0 ? mark.substring(particleStart + 1) : null;
        String name = particleStart >= 0 ? mark.substring(0, particleStart) : mark;
        int namesStart = name.indexOf(NAMES_START);
        Map<String, String> names = new HashMap<>();

        if (namesStart >= 0) {
            for (String entry : name.substring(namesStart + 1).split(String.valueOf(NAMES_SEPARATOR))) {
                int separator = entry.indexOf(NAME_SEPARATOR);

                if (separator > 0) {
                    names.put(entry.substring(0, separator), entry.substring(separator + 1));
                }
            }

            name = name.substring(0, namesStart);
        }

        position[0] = end + 1;

        return new Slot(name, names, particle);
    }

    private static @NotNull Element parseOption(@NotNull String template, int @NotNull [] position) {
        position[0]++;

        List<Element> shown = parse(template, position, true);
        List<Element> other = List.of();

        if (position[0] < template.length() && template.charAt(position[0]) == OPTION_SEPARATOR) {
            position[0]++;
            other = parse(template, position, true);
        }

        if (position[0] < template.length() && template.charAt(position[0]) == OPTION_END) {
            position[0]++;
        }

        return new Option(shown, other);
    }


    private final @NotNull TriggerValues values;
    private final @NotNull Map<@NotNull String, @NotNull List<@NotNull Element>> templates;

    /**
     * Creates a {@link TriggerSentences} instance.
     *
     * @param values the names of the values, and the texts of the window
     */
    public TriggerSentences(@NotNull TriggerValues values) {
        this.values    = values;
        this.templates = new HashMap<>();
    }


    /**
     * Returns the template a part uses.
     *
     * @param descriptor the type of the part
     * @param part       the part
     * @return the template, or {@code null} if the texts have none for the type
     */
    public @Nullable String findTemplate(@NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part) {
        TriggerTexts texts = this.values.getTexts();

        for (TriggerField field : descriptor.getFields()) {
            if (field.getKind() == TriggerField.Kind.CHOICE && part.getValue(field) instanceof String choice) {
                String template = texts.findSentence(descriptor.getName(), field.getName(), choice);

                if (template != null) {
                    return template;
                }
            }
        }

        return texts.findSentence(descriptor.getName(), null, null);
    }

    /**
     * Returns the sentence of a condition or an action.
     *
     * @param descriptor the type of the part
     * @param part       the part
     * @return the sentence
     */
    public @NotNull TriggerSentence describe(@NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part) {
        String template = this.findTemplate(descriptor, part);

        if (template == null) {
            return this.describeFields(descriptor, part);
        }

        List<TriggerSentence.Piece> pieces = new ArrayList<>();
        List<TriggerField> extras = new ArrayList<>();

        this.render(this.templates.computeIfAbsent(template, TriggerSentences::parse), descriptor, part, pieces, extras);
        capitalize(pieces);

        for (TriggerField extra : extras) {
            pieces.add(new TriggerSentence.Piece(this.values.getTexts().getFieldName(extra.getName()), extra, true));
        }

        return new TriggerSentence(pieces);
    }

    /**
     * Returns the sentence of the run of a trigger: the players it runs for and whether it repeats.
     *
     * @param trigger the trigger
     * @return the sentence, whose links are the fields of {@link #TRIGGER}
     */
    public @NotNull TriggerSentence describeRun(@NotNull EditorTrigger trigger) {
        return this.describe(TRIGGER, createRunPart(trigger));
    }

    private @NotNull TriggerSentence describeFields(@NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part) {
        TriggerTexts texts = this.values.getTexts();
        List<TriggerSentence.Piece> pieces = new ArrayList<>();

        pieces.add(new TriggerSentence.Piece(texts.getTypeName(descriptor.getName()), null, false));

        for (TriggerField field : descriptor.getFields()) {
            if (!this.values.takesField(descriptor, part, field)) {
                continue;
            }

            String separator = pieces.size() == 1 ? NAME_VALUE_SEPARATOR : FIELD_SEPARATOR;

            pieces.add(new TriggerSentence.Piece(separator + texts.getFieldName(field.getName()) + ' ', null, false));
            pieces.add(new TriggerSentence.Piece(this.getName(descriptor, field, part.getValue(field)), field, false));
        }

        return new TriggerSentence(pieces);
    }

    private void render(@NotNull List<@NotNull Element> elements, @NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part,
                        @NotNull List<TriggerSentence.@NotNull Piece> pieces, @NotNull List<@NotNull TriggerField> extras) {
        for (Element element : elements) {
            switch (element) {
                case Text text -> pieces.add(new TriggerSentence.Piece(text.text, null, false));
                case Slot slot -> this.renderSlot(slot, descriptor, part, pieces);
                case Option option -> this.renderOption(option, descriptor, part, pieces, extras);
            }
        }
    }

    private void renderSlot(@NotNull Slot slot, @NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part,
                            @NotNull List<TriggerSentence.@NotNull Piece> pieces) {
        TriggerField field = TriggerPart.findField(descriptor, slot.field);

        if (field == null) {
            pieces.add(new TriggerSentence.Piece(SLOT_START + slot.field + SLOT_END, null, false));

            return;
        }

        Object value = part.getValue(field);
        String own = value != null ? slot.names.get(toKey(value)) : null;
        String shown = own != null ? own : this.getName(descriptor, field, value);

        pieces.add(new TriggerSentence.Piece(shown, field, false));

        if (slot.particle != null) {
            pieces.add(new TriggerSentence.Piece(KoreanParticleUtils.choose(shown, slot.particle), null, false));
        }
    }

    /**
     * Returns the shown name of a value, a time in seconds for a field that holds game ticks.
     */
    private @NotNull String getName(@NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerField field, @Nullable Object value) {
        if (value instanceof Number ticks && TriggerDurationUtils.isDuration(descriptor.getName(), field.getName())) {
            return TriggerDurationUtils.format(ticks.longValue());
        }

        return this.values.getName(field, value);
    }

    private void renderOption(@NotNull Option option, @NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part,
                              @NotNull List<TriggerSentence.@NotNull Piece> pieces, @NotNull List<@NotNull TriggerField> extras) {
        Slot first = findFirstSlot(option.shown);
        TriggerField field = first != null ? TriggerPart.findField(descriptor, first.field) : null;

        if (field == null || part.findValue(field.getName()) != null) {
            this.render(option.shown, descriptor, part, pieces, extras);

            return;
        }

        if (!this.values.takesField(descriptor, part, field)) {
            return;
        }

        if (findFirstSlot(option.other) != null) {
            this.render(option.other, descriptor, part, pieces, extras);
            extras.add(field);

            return;
        }

        StringBuilder other = new StringBuilder();

        for (Element element : option.other) {
            other.append(((Text) element).text);
        }

        String link = other.toString().strip();

        if (link.isEmpty()) {
            extras.add(field);

            return;
        }

        int start = other.indexOf(link);

        if (start > 0) {
            pieces.add(new TriggerSentence.Piece(other.substring(0, start), null, false));
        }

        pieces.add(new TriggerSentence.Piece(link, field, false));

        if (start + link.length() < other.length()) {
            pieces.add(new TriggerSentence.Piece(other.substring(start + link.length()), null, false));
        }
    }
}
