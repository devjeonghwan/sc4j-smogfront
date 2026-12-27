package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.content.property.PropertyReadContext;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapTextUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads campaign files, JSON objects of:
 * <ul>
 *     <li>{@code version}: {@value #VERSION};</li>
 *     <li>{@code id}: the id of the campaign, of lower case letters, digits and dashes, like every id of the file;</li>
 *     <li>{@code acts}: an array of the acts in order: {@code id}, {@code name} (text), {@code faction} (content id) and {@code missions}, an
 *     array of the missions in order: {@code id}, {@code name} (text), {@code summary} (text), {@code map} (the file name of the map) and
 *     {@code unlock}.</li>
 * </ul>
 * A text is one text or an object of one text per language ({@link MapTextUtils}). {@code unlock} says when the mission opens:
 * {@code "previous"}, the default, once the mission before it in the campaign is done, the first mission from the start; {@code "start"} from the
 * start; {@code "chosen"} only when another mission chooses it; an object {@code {"all": [ids]}} or {@code {"any": [ids]}} once all or one of
 * other missions are done.
 */
public final class CampaignReader {
    /**
     * The version of the files.
     */
    public static final int VERSION = 1;

    private static final @NotNull Pattern VALID_ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private static final @NotNull String VERSION_FIELD = "version";
    private static final @NotNull String ID = "id";
    private static final @NotNull String ACTS = "acts";
    private static final @NotNull String NAME = "name";
    private static final @NotNull String FACTION = "faction";
    private static final @NotNull String MISSIONS = "missions";
    private static final @NotNull String SUMMARY = "summary";
    private static final @NotNull String MAP = "map";
    private static final @NotNull String UNLOCK = "unlock";

    private static final @NotNull String UNLOCK_PREVIOUS = "previous";
    private static final @NotNull String UNLOCK_START = "start";
    private static final @NotNull String UNLOCK_CHOSEN = "chosen";
    private static final @NotNull String UNLOCK_ALL = "all";
    private static final @NotNull String UNLOCK_ANY = "any";

    /**
     * Finds the maps of missions while a campaign file is read.
     */
    @FunctionalInterface
    public interface MapFinder {
        /**
         * Returns the map of a file name.
         *
         * @param file the file name of the map
         * @return the reference of the map
         * @throws IOException if there is no such map or it cannot be read
         */
        @NotNull MapReference require(@NotNull String file) throws IOException;
    }

    private static @NotNull String readId(@NotNull JsonObjectReader object, @NotNull Set<@NotNull String> taken) throws IOException {
        String id = object.getText(ID);

        if (!VALID_ID.matcher(id).matches()) {
            throw Exceptions.newIOException("{0}: the id {1} is not of lower case letters, digits and dashes.", object.getLocation(ID), id);
        }

        if (!taken.add(id)) {
            throw Exceptions.newIOException("{0}: the id {1} is given twice.", object.getLocation(ID), id);
        }

        return id;
    }

    private static @NotNull MapText readText(@NotNull JsonObjectReader object, @NotNull String field) throws IOException {
        return MapTextUtils.readTranslations(null, object.get(field), object.getLocation(field));
    }

    private static @NotNull MissionUnlock readUnlock(@NotNull JsonObjectReader mission, @Nullable String previous) throws IOException {
        Object value = mission.get(UNLOCK);
        String location = mission.getLocation(UNLOCK);

        if (value == null || UNLOCK_PREVIOUS.equals(value)) {
            return previous != null ? MissionUnlock.ofAll(List.of(previous)) : MissionUnlock.START;
        }

        if (UNLOCK_START.equals(value)) {
            return MissionUnlock.START;
        }

        if (UNLOCK_CHOSEN.equals(value)) {
            return MissionUnlock.CHOSEN;
        }

        if (value instanceof String name) {
            throw Exceptions.newIOException("{0}: unknown rule {1}.", location, name);
        }

        JsonObjectReader rule = JsonObjectReader.of(value, location);
        List<String> all = rule.has(UNLOCK_ALL) ? rule.getTextList(UNLOCK_ALL) : List.of();
        List<String> any = rule.has(UNLOCK_ANY) ? rule.getTextList(UNLOCK_ANY) : List.of();

        if (all.isEmpty() == any.isEmpty()) {
            throw Exceptions.newIOException("{0}: expected the missions of either {1} or {2}.", location, UNLOCK_ALL, UNLOCK_ANY);
        }

        return any.isEmpty() ? MissionUnlock.ofAll(all) : MissionUnlock.ofAny(any);
    }

    /**
     * Checks that every mission an unlock rule names is in the campaign, and that every mission opens once the open ones are won; a mission that
     * opens only when it is chosen counts as open.
     */
    private static void checkUnlocks(@NotNull Campaign campaign, @NotNull String location) throws IOException {
        Set<String> opened = new HashSet<>();
        boolean changed = true;

        for (CampaignMission mission : campaign.getMissions()) {
            for (String needed : mission.getUnlock().getMissions()) {
                if (campaign.findMission(needed) == null) {
                    throw Exceptions.newIOException("{0}: the mission {1} opens after the unknown mission {2}.", location, mission, needed);
                }
            }
        }

        while (changed) {
            changed = false;

            for (CampaignMission mission : campaign.getMissions()) {
                if (mission.getUnlock().isChosenOnly() || mission.getUnlock().isOpen(opened::contains)) {
                    changed |= opened.add(mission.getId());
                }
            }
        }

        for (CampaignMission mission : campaign.getMissions()) {
            if (!opened.contains(mission.getId())) {
                throw Exceptions.newIOException("{0}: the mission {1} never opens.", location, mission);
            }
        }
    }


    private final @NotNull PropertyReadContext types;
    private final @NotNull MapFinder maps;

    /**
     * Creates a {@link CampaignReader} instance.
     *
     * @param types the content types the files name
     * @param maps  finds the maps the files name
     */
    public CampaignReader(@NotNull PropertyReadContext types, @NotNull MapFinder maps) {
        this.types = types;
        this.maps  = maps;
    }

    /**
     * Reads a campaign file. The message of a failure names the place in the file.
     *
     * @param contents the file
     * @param location the location of the file, for diagnostics
     * @return the campaign
     * @throws IOException if the file is no campaign file, an id is invalid or given twice, a map cannot be read, or a mission can never open
     */
    public @NotNull Campaign read(byte @NotNull [] contents, @NotNull String location) throws IOException {
        JsonObjectReader root = JsonObjectReader.parse(contents, location);
        List<?> elements = root.getArray(ACTS);
        List<CampaignAct> acts = new ArrayList<>();
        Set<String> actIds = new HashSet<>();
        Set<String> missionIds = new HashSet<>();
        String previous = null;

        if (root.getInt(VERSION_FIELD) != VERSION) {
            throw Exceptions.newIOException("{0}: unknown version {1}.", root.getLocation(VERSION_FIELD), root.getInt(VERSION_FIELD));
        }

        for (int index = 0; index < elements.size(); index++) {
            JsonObjectReader act = JsonObjectReader.of(elements.get(index), JsonObjectReader.getElementLocation(root.getLocation(ACTS), index));
            List<?> missionElements = act.getArray(MISSIONS);
            List<CampaignMission> missions = new ArrayList<>();
            String actId = readId(act, actIds);

            for (int missionIndex = 0; missionIndex < missionElements.size(); missionIndex++) {
                JsonObjectReader mission = JsonObjectReader.of(missionElements.get(missionIndex),
                                                               JsonObjectReader.getElementLocation(act.getLocation(MISSIONS), missionIndex));
                CampaignMission read = this.readMission(mission, previous, missionIds);

                previous = read.getId();

                missions.add(read);
            }

            acts.add(new CampaignAct(actId, readText(act, NAME), this.types.resolve(Faction.KIND, act.getText(FACTION), act.getLocation(FACTION)),
                                     missions));
        }

        Campaign campaign = new Campaign(readId(root, new HashSet<>()), acts);

        checkUnlocks(campaign, location);

        return campaign;
    }

    private @NotNull CampaignMission readMission(@NotNull JsonObjectReader mission, @Nullable String previous,
                                                 @NotNull Set<@NotNull String> missionIds) throws IOException {
        String id = readId(mission, missionIds);
        MapReference map;

        try {
            map = this.maps.require(mission.getText(MAP));
        } catch (IOException exception) {
            throw Exceptions.newIOException(exception, "{0}: {1}", mission.getLocation(MAP), exception.getMessage());
        }

        return new CampaignMission(id, readText(mission, NAME), readText(mission, SUMMARY), map, readUnlock(mission, previous));
    }
}
