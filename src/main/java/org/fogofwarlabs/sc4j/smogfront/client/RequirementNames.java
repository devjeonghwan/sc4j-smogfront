package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.action.ActionVerdict;
import org.fogofwarlabs.sc4j.engine.client.view.ContentNames;
import org.fogofwarlabs.sc4j.engine.content.type.ContentType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.smogfront.caligo.CaligoProperties;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Names content types in the lines of the command card, through other names, except that a camp above the first level
 * ({@link CaligoProperties#CAMP_LEVEL}) is named by its level only, for example "any level-2 camp": a requirement of a camp level is met
 * by any camp of that level, while the engine names the first camp of the requirement.
 */
public final class RequirementNames implements ContentNames {
    private final @NotNull ContentNames names;
    private final @NotNull SmogfrontContent content;
    private final @NotNull GameTexts texts;

    /**
     * Creates a {@link RequirementNames} instance.
     *
     * @param names   the names of every other content type
     * @param content the game's content, which gives the camp levels
     * @param texts   the game's texts
     */
    public RequirementNames(@NotNull ContentNames names, @NotNull SmogfrontContent content, @NotNull GameTexts texts) {
        this.names   = names;
        this.content = content;
        this.texts   = texts;
    }

    /**
     * Returns the shown name of a content type.
     *
     * @param type the content type
     * @return "any level-N camp" for a camp of level N above the first, else the other name
     */
    @Override
    public @NotNull String getName(@NotNull ContentType type) {
        Integer level = type instanceof UnitType ? this.content.findValue(type, CaligoProperties.CAMP_LEVEL) : null;

        if (level != null && level > 1) {
            return this.texts.format(GameText.REQUIREMENT_CAMP_LEVEL, level);
        }

        return this.names.getName(type);
    }

    /**
     * Finds the shown text of a site refusal ({@link ActionVerdict.Reason#INVALID_SITE}), such as one a mod defines
     * ({@link ActionVerdict#ofSiteRefusal}).
     *
     * @param refusal the verdict of the refused site
     * @return the text of the other names, or {@code null} to use the HUD's own text
     */
    @Override
    public @Nullable String findSiteRefusalText(@NotNull ActionVerdict refusal) {
        return this.names.findSiteRefusalText(refusal);
    }
}
