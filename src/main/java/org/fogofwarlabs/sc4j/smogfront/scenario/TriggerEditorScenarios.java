package org.fogofwarlabs.sc4j.smogfront.scenario;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapData;
import org.fogofwarlabs.sc4j.engine.mod.ModContext;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariableScope;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.fogofwarlabs.sc4j.smogfront.editor.*;
import org.fogofwarlabs.sc4j.smogfront.editor.trigger.*;
import org.fogofwarlabs.sc4j.smogfront.map.SmogfrontMaps;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * The situation of the scenario task that shows the trigger window's data ({@code editor-triggers}): every condition and action type has a
 * sentence in English and Korean that names only its own fields and together with the type's other sentences all of them, the triggers of
 * Last Vent read as sentences, Korean particles fit the word before them, the trigger list takes its edits and gives them back with the
 * history, a switched off trigger is kept by saving and opening and is not run by the game, renames reach every reference, a removal finds the
 * uses, and a wrong value shows a problem at its field.
 */
final class TriggerEditorScenarios {
    /**
     * The names of the situations, in the order they run.
     */
    static final @NotNull List<@NotNull String> NAMES = List.of("editor-triggers");

    private static final @NotNull String MAP_NAME = "Last Vent";
    private static final @NotNull String RUNNER_MAP = "Pall Runner";
    private static final @NotNull String SEAL_MAP = "The Long Seal";
    private static final @NotNull String BARONS_MAP = "Stack Barons";
    private static final @NotNull String HUNT_MAP = "Smog Hunt";

    private static final int SHOWN_TRIGGERS = 3;
    private static final int PIT_CELLS = 6;
    private static final int CELL = 32;

    private static final @NotNull String PASS = "OK";
    private static final @NotNull String FAIL = "FAIL";

    private static @NotNull String createVerdict(boolean passed, @NotNull String detail) {
        return (passed ? PASS : FAIL) + " " + detail;
    }

    private static @NotNull String describe(@Nullable TriggerProblem problem) {
        return problem != null ? problem.findField() + " " + problem.getMessage() : "none";
    }

    private static void record(@NotNull EditorMap map, @NotNull EditHistory history, @NotNull Runnable change) {
        MapStateEdit edit = MapStateEdit.start(map);

        change.run();

        if (edit.finish(map)) {
            history.add(edit);
        }
    }


    private final @NotNull SmogfrontContent content;
    private final @NotNull SmogfrontMaps maps;
    private final @NotNull EditorMapCodec codec;
    private final @NotNull TriggerTypeRegistry registry;

    /**
     * Creates a {@link TriggerEditorScenarios} instance.
     *
     * @param content the game's content
     * @param maps    the game's maps
     */
    TriggerEditorScenarios(@NotNull SmogfrontContent content, @NotNull SmogfrontMaps maps) {
        this.content  = content;
        this.maps     = maps;
        this.codec    = new EditorMapCodec(content.getSchema(), maps.getFormat());
        this.registry = maps.getFormat().getTriggerTypes();
    }


    /**
     * Runs a situation.
     *
     * @param name    the name of the situation, one of {@link #NAMES}
     * @param context the context of the run, whose locale the situation changes and gives back
     * @param lines   receives the lines of the report
     * @throws IllegalArgumentException if no situation has the name
     * @throws IllegalStateException    if a map cannot be read or written
     */
    void run(@NotNull String name, @NotNull ModContext context, @NotNull List<@NotNull String> lines) {
        if (!NAMES.contains(name)) {
            throw Exceptions.newIllegalArgumentException("No trigger editor situation is named {0}.", name);
        }

        Locale locale = context.getLocale();

        try {
            this.runTriggers(context, lines);
        } catch (IOException exception) {
            throw Exceptions.newIllegalStateException(exception, "The trigger editor situation {0} failed: {1}", name, exception.getMessage());
        } finally {
            context.setLocale(locale);
        }
    }

    private void runTriggers(@NotNull ModContext context, @NotNull List<@NotNull String> lines) throws IOException {
        EditorMap map = this.open(MAP_NAME);

        context.setLocale(Locale.ENGLISH);

        GameTexts gameTexts = new GameTexts(this.content, context);
        TriggerValues english = new TriggerValues(this.content, gameTexts, TriggerTexts.of(Locale.ENGLISH), map);

        this.checkTemplates(english, lines);
        this.showVent(new TriggerSentences(english), map, lines);

        context.setLocale(Locale.KOREAN);

        TriggerValues korean = new TriggerValues(this.content, gameTexts, TriggerTexts.of(Locale.KOREAN), map);

        this.checkTemplates(korean, lines);
        this.showVent(new TriggerSentences(korean), map, lines);
        this.checkParticles(lines);

        context.setLocale(Locale.ENGLISH);
        this.checkEdits(lines);
        this.checkOff(lines);
        this.checkRenames(lines);
        this.checkProblems(new TriggerValues(this.content, gameTexts, TriggerTexts.of(Locale.ENGLISH), map), map, lines);
        this.checkMaps(gameTexts, lines);
        this.checkPlaceholders(lines);
    }

    private @NotNull EditorMap open(@NotNull String name) throws IOException {
        for (MapReference reference : this.maps.getReferences(true)) {
            if (reference.getName().equals(name)) {
                return this.codec.open(this.maps.getCatalog().require(reference));
            }
        }

        throw Exceptions.newIllegalStateException("The game has no map {0}.", name);
    }

    /**
     * Checks that each type has a sentence, that its sentences name only its fields, and that together they name all of them.
     */
    private void checkTemplates(@NotNull TriggerValues values, @NotNull List<@NotNull String> lines) {
        TriggerTexts texts = values.getTexts();
        List<String> problems = new ArrayList<>();
        int types = 0;

        for (boolean action : new boolean[]{false, true}) {
            for (TriggerTypeDescriptor descriptor : action ? this.registry.getActions() : this.registry.getConditions()) {
                Set<String> named = new HashSet<>();
                List<String> templates = new ArrayList<>();
                String own = texts.findSentence(descriptor.getName(), null, null);

                types++;

                if (own == null) {
                    problems.add(descriptor.getName() + " has no sentence");

                    continue;
                }

                templates.add(own);

                for (TriggerField field : descriptor.getFields()) {
                    for (String choice : field.getChoices()) {
                        String variant = texts.findSentence(descriptor.getName(), field.getName(), choice);

                        if (variant != null) {
                            templates.add(variant);
                        }
                    }
                }

                for (String template : templates) {
                    for (String field : TriggerSentences.getFieldNames(template)) {
                        named.add(field);

                        if (TriggerPart.findField(descriptor, field) == null) {
                            problems.add(descriptor.getName() + " names no field " + field);
                        }
                    }
                }

                for (TriggerField field : descriptor.getFields()) {
                    if (!named.contains(field.getName())) {
                        problems.add(descriptor.getName() + " leaves out " + field.getName());
                    }
                }

                TriggerSentences sentences = new TriggerSentences(values);
                String text = sentences.describe(descriptor, TriggerPart.create(descriptor)).getText();

                if (text.contains("{") || text.contains("[") || text.contains("|")) {
                    problems.add(descriptor.getName() + " shows marks: " + text);
                }
            }
        }

        lines.add(createVerdict(problems.isEmpty(), texts.getLanguage().getTag() + ": sentences of " + types + " types" +
                                                    (problems.isEmpty() ? "" : "; " + problems)));
    }

    private void showVent(@NotNull TriggerSentences sentences, @NotNull EditorMap map, @NotNull List<@NotNull String> lines) {
        List<EditorTrigger> triggers = new TriggerEdits(map, Runnable::run).getTriggers();

        for (int index = 0; index < Math.min(SHOWN_TRIGGERS, triggers.size()); index++) {
            EditorTrigger trigger = triggers.get(index);

            lines.add("trigger " + (index + 1) + ": " + sentences.describeRun(trigger).getMarkedText());

            for (boolean action : new boolean[]{false, true}) {
                for (TriggerPart part : trigger.getParts(action)) {
                    String type = part.getType();
                    TriggerTypeDescriptor descriptor = action ? this.registry.findAction(type) : this.registry.findCondition(type);

                    lines.add("  " + (action ? "action " : "condition ") + (descriptor != null ? sentences.describe(descriptor, part).getMarkedText()
                                                                                               : part.getType()));
                }
            }
        }
    }

    private void checkParticles(@NotNull List<@NotNull String> lines) {
        String[][] cases = {{"기지", "을", "기지를"}, {"코어", "이", "코어가"}, {"플레이어 1", "이", "플레이어 1이"}, {"플레이어 2", "을", "플레이어 2를"},
                            {"스폰", "으로", "스폰으로"}, {"hill", "으로", "hill로"}, {"spawn", "을", "spawn을"}, {"base", "이", "base가"},
                            {"600", "으로", "600으로"}, {"1", "으로", "1로"}, {"\u201C웨이브가 옵니다.\u201D", "를", "\u201C웨이브가 옵니다.\u201D를"},
                            {"모두", "을", "모두를"}, {"현재 플레이어", "에게", "현재 플레이어에게"}, {"동맹", "로", "동맹으로"}, {"적", "으로", "적으로"},
                            {"중립", "와", "중립과"}};
        List<String> wrong = new ArrayList<>();

        for (String[] particleCase : cases) {
            String joined = KoreanParticleUtils.attach(particleCase[0], particleCase[1]);

            if (!joined.equals(particleCase[2])) {
                wrong.add(joined + " instead of " + particleCase[2]);
            }
        }

        String listed = wrong.isEmpty() ? "" : " " + wrong;

        lines.add(createVerdict(wrong.isEmpty(), "Korean particles " + (cases.length - wrong.size()) + " of " + cases.length + listed));
    }

    /**
     * Adds, duplicates, moves, switches off, groups and removes triggers and parts, and takes every change back with the history.
     */
    private void checkEdits(@NotNull List<@NotNull String> lines) throws IOException {
        EditorMap map = this.open(MAP_NAME);
        EditHistory history = new EditHistory();
        TriggerEdits edits = new TriggerEdits(map, change -> record(map, history, change));

        byte[] before = this.codec.write(map);
        int count = edits.getCount();

        int added = edits.add(1, EditorTrigger.create());
        int copy = edits.duplicate(2);
        int moved = edits.move(copy, -2);

        edits.setOff(moved, true);
        edits.setGroup(moved, "Waves");
        edits.addPart(moved, false, 0, TriggerPart.create(this.registry.getConditions().getFirst()));

        int duplicatePart = edits.duplicatePart(moved, false, 0);

        edits.movePart(moved, false, duplicatePart, -1);
        edits.removePart(moved, false, 0);
        edits.setValue(moved + 2, true, 0, "amount", 5L);
        edits.remove(added + 1);

        EditorTrigger grouped = edits.getTrigger(moved);
        boolean listed = edits.getCount() == count + 1 && grouped.isOff() && "Waves".equals(grouped.findGroup()) &&
                         edits.getTrigger(moved).getConditions().size() == edits.getTrigger(moved + 1).getConditions().size() + 1;

        int steps = 0;

        while (history.undo(map)) {
            steps++;
        }

        boolean undone = Arrays.equals(before, this.codec.write(map));

        while (history.redo(map)) {
            steps--;
        }

        boolean redone = steps == 0 && edits.getTrigger(moved).equals(grouped);

        lines.add(createVerdict(listed && undone && redone,
                                "list edits: triggers " + count + " -> " + edits.getCount() + ", moved copy at " + (moved + 1) + " off " +
                                grouped.isOff() + " in group " + grouped.findGroup() + " titled " + grouped.findTitle() +
                                "; taken back to the opened map " + undone + ", made again " + redone));
    }

    /**
     * Switches a wave trigger off, saves and opens the map, and builds the game's map of it: the trigger stays off and in its place, and the
     * game has one trigger less.
     */
    private void checkOff(@NotNull List<@NotNull String> lines) throws IOException {
        EditorMap map = this.open(MAP_NAME);
        TriggerEdits edits = new TriggerEdits(map, Runnable::run);
        int count = edits.getCount();
        int running = this.codec.build(map).get(StandardMapData.KEY).getTriggers().size();

        edits.setOff(1, true);

        byte[] saved = this.codec.write(map);
        MapModel read = this.codec.read(saved, MAP_NAME);
        EditorMap reopened = this.codec.open(read);
        TriggerEdits again = new TriggerEdits(reopened, Runnable::run);

        OffTriggers off = read.find(OffTriggers.KEY);
        String file = new String(saved, StandardCharsets.UTF_8);
        boolean kept = again.getCount() == count && again.getTrigger(1).isOff() && !again.getTrigger(0).isOff() &&
                       again.getTrigger(1).withOff(false).equals(edits.getTrigger(1).withOff(false));
        int built = read.get(StandardMapData.KEY).getTriggers().size();

        again.setOff(1, false);

        boolean back = Arrays.equals(this.codec.write(reopened), this.codec.write(this.open(MAP_NAME)));

        lines.add(createVerdict(kept && built == running - 1 && off != null && off.getPositions().equals(List.of(1)) &&
                                file.contains("\"off\": true") && !file.contains("triggersOff") && back,
                                "off: kept by save and open " + kept + ", in the file inline " + file.contains("\"off\": true") + ", game triggers " +
                                running + " -> " + built + ", off positions " + (off != null ? off.getPositions() : "none") +
                                ", switched on again equal to the map " + back));
    }

    /**
     * Renames a location, a variable, a named unit and a text of Last Vent, and finds the uses of a location and a force.
     */
    private void checkRenames(@NotNull List<@NotNull String> lines) throws IOException {
        EditorMap map = this.open(MAP_NAME);
        TriggerReferences references = new TriggerReferences(this.registry);
        String[][] renames = {{"LOCATION", "breach", "core-gate"}, {"VARIABLE", "wave", "wave-number"}, {"NAMED_UNIT", "core", "heart"},
                              {"TEXT", "intro", "opening"}};

        List<String> results = new ArrayList<>();
        boolean passed = true;

        for (String[] rename : renames) {
            TriggerReferences.Target target = TriggerReferences.Target.valueOf(rename[0]);
            int uses = references.findUsages(map, target, rename[1]).size();

            references.rename(map, target, rename[1], rename[2]);

            int left = references.findUsages(map, target, rename[1]).size();
            int moved = references.findUsages(map, target, rename[2]).size();

            passed &= uses > 0 && left == 0 && moved == uses;
            results.add(rename[1] + " -> " + rename[2] + " " + uses + " uses, " + moved + " after");
        }

        byte[] saved = this.codec.write(map);
        MapModel read = this.codec.read(saved, MAP_NAME);
        int expected = this.codec.build(this.open(MAP_NAME)).get(StandardMapData.KEY).getTriggers().size();
        boolean readable = read.get(StandardMapData.KEY).getTriggers().size() == expected;

        List<TriggerUsage> spawn = references.findUsages(map, TriggerReferences.Target.LOCATION, "core-gate");
        List<TriggerUsage> force = references.findUsages(map, TriggerReferences.Target.FORCE, "2");

        references.removeForce(map, 2);

        boolean forceGone = map.getCustomMap() != null && map.getCustomMap().getForces().size() == 1 &&
                            references.findUsages(map, TriggerReferences.Target.FORCE, "2").isEmpty();

        TriggerTexts english = TriggerTexts.of(Locale.ENGLISH);

        lines.add(createVerdict(passed && readable && forceGone,
                                "renames " + results + "; saved map read by the game " + readable + "; uses of core-gate " +
                                TriggerUsage.describe(spawn, english) + "; uses of force 2 " + TriggerUsage.describe(force, english) +
                                ", removed " + forceGone));
    }

    /**
     * Gives fields wrong values and checks that the problem names the field.
     */
    private void checkProblems(@NotNull TriggerValues values, @NotNull EditorMap map, @NotNull List<@NotNull String> lines) {
        TriggerChecks checks = new TriggerChecks(values, this.registry);
        TriggerEdits edits = new TriggerEdits(map, Runnable::run);

        List<String> found = new ArrayList<>();
        int clean = 0;
        int parts = 0;

        for (EditorTrigger trigger : edits.getTriggers()) {
            for (boolean action : new boolean[]{false, true}) {
                for (TriggerPart part : trigger.getParts(action)) {
                    parts++;
                    clean += checks.checkPart(action, part) == null ? 1 : 0;
                }
            }
        }

        TriggerPart create = edits.getTrigger(1).getActions().getFirst();
        Object[][] cases = {{"location", "nowhere"}, {"unitType", "smogfront:nothing"}, {"player", 9L}, {"amount", "many"}, {"location", null}};

        for (Object[] problemCase : cases) {
            TriggerProblem problem = checks.checkValue(true, create, (String) problemCase[0], problemCase[1]);

            found.add(problemCase[0] + "=" + problemCase[1] + ": " + (problem != null ? problem.getMessage() : "none"));
        }

        TriggerPart switchCondition = edits.getTrigger(1).getConditions().getFirst();
        TriggerProblem variable = checks.checkValue(false, switchCondition, "variable", "no-such");

        TriggerPart message = edits.getTrigger(5).getActions().getFirst();
        TriggerProblem text = checks.checkValue(true, message, "text", "@no-such");
        TriggerProblem players = checks.checkValue(true, message, "player", TriggerValues.createForceValue(7));

        found.add("variable: " + describe(variable));
        found.add("text: " + describe(text));
        found.add("player: " + describe(players));

        boolean passed = clean == parts && found.stream().noneMatch(line -> line.endsWith(": none"));

        lines.add(createVerdict(passed, "problems: Last Vent parts without problem " + clean + " of " + parts + "; " + found));
    }

    /**
     * Checks the custom maps of the game, which have no problems, and a copy of Last Vent that creates units in a pit of sunken ground and
     * declares a variable nothing uses, which gives a problem at that trigger and a note.
     */
    private void checkMaps(@NotNull GameTexts gameTexts, @NotNull List<@NotNull String> lines) throws IOException {
        List<String> found = new ArrayList<>();
        boolean passed = true;

        for (String name : List.of(MAP_NAME, RUNNER_MAP, SEAL_MAP, BARONS_MAP, HUNT_MAP)) {
            EditorMap map = this.open(name);
            List<CustomMapChecks.Finding> findings = this.checkMap(gameTexts, map);
            long problems = findings.stream().filter(finding -> !finding.isNote()).count();

            CustomMapData customMap = map.getCustomMap();
            CustomMapData saved = this.codec.read(this.codec.write(map), name).find(CustomMapData.KEY);
            boolean economy = customMap != null && customMap.getInfo().isEconomyShown();
            boolean savedEconomy = saved != null && saved.getInfo().isEconomyShown();

            passed &= problems == 0 && economy == name.equals(MAP_NAME) && savedEconomy == economy;
            found.add(name + " problems " + problems + ", notes " + (findings.size() - problems) + " " +
                      findings.stream().map(CustomMapChecks.Finding::getText).toList() + ", economy shown " + economy + ", saved " + savedEconomy);
        }

        EditorMap broken = this.open(MAP_NAME);
        int column = broken.getTileGrid().getColumnCount() / 2;
        int row = broken.getTileGrid().getRowCount() / 2;

        for (int pitRow = row - PIT_CELLS; pitRow <= row + PIT_CELLS; pitRow++) {
            for (int pitColumn = column - PIT_CELLS; pitColumn <= column + PIT_CELLS; pitColumn++) {
                broken.setGround(pitColumn, pitRow, BlankMapUtils.SUNKEN_GROUND);
            }
        }

        List<RectangleRegion> locations = new ArrayList<>(broken.getLocations());
        List<Map<String, Object>> triggers = new ArrayList<>(broken.getTriggers());
        CustomMapData declarations = Objects.requireNonNull(broken.getCustomMap());
        TriggerVariable spare = new TriggerVariable("spare", TriggerVariableScope.GAME, 0);
        Map<String, Object> createUnits = Map.of(TriggerPart.TYPE_FIELD, "create-units", "player", 0L, "unitType", "smogfront:warden",
                                                 "location", "pit", "amount", 1L);

        locations.add(new RectangleRegion("pit", column * CELL, row * CELL, (column + 1) * CELL, (row + 1) * CELL));
        triggers.add(EditorTrigger.create().withParts(true, List.of(TriggerPart.of(createUnits))).toJson());

        broken.setLocations(locations);
        broken.setTriggers(triggers);
        broken.setCustomMap(CustomMapEdits.setVariable(declarations, null, spare));

        List<CustomMapChecks.Finding> findings = this.checkMap(gameTexts, broken);
        boolean room = findings.stream().anyMatch(finding -> !finding.isNote() && finding.getTrigger() == triggers.size() - 1 &&
                                                             finding.getPlace() != null);
        boolean unused = findings.stream().anyMatch(finding -> finding.isNote() && finding.getText().contains("spare"));

        passed &= room && unused;
        found.add("pit: no room found " + room + ", unused variable found " + unused + " " +
                  findings.stream().map(CustomMapChecks.Finding::getText).toList());

        lines.add(createVerdict(passed, "map checks: " + found));
    }

    private @NotNull List<CustomMapChecks.@NotNull Finding> checkMap(@NotNull GameTexts gameTexts, @NotNull EditorMap map) {
        return new CustomMapChecks(new TriggerValues(this.content, gameTexts, TriggerTexts.of(Locale.ENGLISH), map), this.registry).check();
    }

    /**
     * Renames a variable of Pall Runner that its texts show and checks that the texts show the new name.
     */
    private void checkPlaceholders(@NotNull List<@NotNull String> lines) throws IOException {
        EditorMap map = this.open(RUNNER_MAP);

        new TriggerReferences(this.registry).rename(map, TriggerReferences.Target.VARIABLE, "lives", "runs");

        String saved = new String(this.codec.write(map), StandardCharsets.UTF_8);
        boolean renamed = saved.contains("{runs}") && !saved.contains("{lives}");

        lines.add(createVerdict(renamed, "placeholders: {lives} renamed to {runs} in the texts " + renamed));
    }
}
