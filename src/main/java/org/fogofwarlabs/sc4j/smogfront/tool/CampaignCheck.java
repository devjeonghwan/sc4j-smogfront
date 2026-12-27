package org.fogofwarlabs.sc4j.smogfront.tool;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapData;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.pack.PackAssets;
import org.fogofwarlabs.sc4j.engine.trigger.Trigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerRecords;
import org.fogofwarlabs.sc4j.smogfront.campaign.Campaign;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignAct;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignMission;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameLanguage;
import org.fogofwarlabs.sc4j.smogfront.game.SmogfrontGames;
import org.fogofwarlabs.sc4j.smogfront.map.SmogfrontMaps;
import org.fogofwarlabs.sc4j.smogfront.trigger.CustomMapUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.NextMissionAction;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.BriefingStep;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks what a campaign file and the briefings of maps name beyond what reading them checks: the pictures and sounds of the pack, a text in
 * every language of the game, the person's slot of a mission, and the missions that triggers choose.
 */
public final class CampaignCheck {
    private static void checkText(@NotNull MapText text, @NotNull String place, @NotNull List<@NotNull String> problems) {
        for (GameLanguage language : GameLanguage.values()) {
            if (!text.getTranslations().containsKey(language.getTag())) {
                problems.add(Exceptions.format("{0}: the text \"{1}\" has no {2} text", place, text, language.getTag()));
            }
        }
    }

    private static @NotNull List<@NotNull String> findChosenMissions(@NotNull MapModel map) {
        List<String> chosen = new ArrayList<>();
        StandardMapData data = map.find(StandardMapData.KEY);

        for (Trigger trigger : data != null ? data.getTriggers() : List.<Trigger>of()) {
            TriggerRecords actions = trigger.getRecords();

            for (int index = 0; index < actions.getActionCount(); index++) {
                if (actions.getAction(index) instanceof NextMissionAction next) {
                    chosen.add(next.getMission());
                }
            }
        }

        return chosen;
    }


    private final @NotNull SmogfrontMaps maps;
    private final @NotNull PackAssets pack;

    /**
     * Creates a {@link CampaignCheck} instance.
     *
     * @param maps the game's maps
     * @param pack the game's pack
     */
    public CampaignCheck(@NotNull SmogfrontMaps maps, @NotNull PackAssets pack) {
        this.maps = maps;
        this.pack = pack;
    }


    /**
     * Checks a campaign.
     *
     * @param campaign the campaign
     * @return the problems, one line each, empty for a campaign without problems
     */
    public @NotNull List<@NotNull String> check(@NotNull Campaign campaign) {
        List<String> problems = new ArrayList<>();
        Set<String> chosen = new HashSet<>();

        for (CampaignAct act : campaign.getActs()) {
            checkText(act.getName(), "act " + act.getId(), problems);

            for (CampaignMission mission : act.getMissions()) {
                String place = "mission " + mission.getId();
                MapModel map = this.maps.getCatalog().require(mission.getMap());

                checkText(mission.getName(), place, problems);
                checkText(mission.getSummary(), place, problems);

                if (!CustomMapUtils.isSeatable(map, SmogfrontGames.PERSON_SLOT)) {
                    problems.add(Exceptions.format("{0}: no person can take the slot {1} of the map", place, SmogfrontGames.PERSON_SLOT));
                }

                for (String next : findChosenMissions(map)) {
                    if (campaign.findMission(next) == null) {
                        problems.add(Exceptions.format("{0}: a trigger chooses the unknown mission {1}", place, next));
                    }

                    chosen.add(next);
                }

                problems.addAll(this.checkBriefing(mission.getMap()));
            }
        }

        for (CampaignMission mission : campaign.getMissions()) {
            if (mission.getUnlock().isChosenOnly() && !chosen.contains(mission.getId())) {
                problems.add(Exceptions.format("mission {0}: no trigger of another mission chooses it", mission.getId()));
            }
        }

        return problems;
    }

    /**
     * Checks the briefing of a map.
     *
     * @param reference the reference of the map
     * @return the problems, one line each, empty for a briefing without problems and for a map without a briefing
     */
    public @NotNull List<@NotNull String> checkBriefing(@NotNull MapReference reference) {
        List<String> problems = new ArrayList<>();
        CustomMapData data = CustomMapUtils.findData(this.maps.getCatalog().require(reference));

        if (data == null) {
            return problems;
        }

        String place = "briefing of " + reference.getName();

        for (BriefingStep step : data.getBriefing().getSteps()) {
            ResourceKey portrait = step.getPortrait();
            SoundType sound = step.getSound();

            if (portrait != null && !this.pack.contains(ResourceTypes.PICTURE, portrait)) {
                problems.add(Exceptions.format("{0}: the pack has no picture {1}", place, portrait.getName()));
            }

            if (sound != null && !this.hasSound(sound.getId().getName())) {
                problems.add(Exceptions.format("{0}: the pack has no sound {1}", place, sound.getId().getName()));
            }
        }

        for (MapText text : data.getBriefing().getTexts()) {
            checkText(text, place, problems);
        }

        return problems;
    }

    /**
     * Tests whether the pack has a sound of a name, as one sound or as numbered variants.
     */
    private boolean hasSound(@NotNull String name) {
        for (ResourceKey key : this.pack.getKeys(ResourceTypes.SOUND)) {
            if (key.getName().equals(name) || key.getName().matches("\\Q" + name + "\\E-\\d+")) {
                return true;
            }
        }

        return false;
    }
}
