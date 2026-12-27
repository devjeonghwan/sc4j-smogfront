package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.action.ActionVerdict;
import org.fogofwarlabs.sc4j.engine.client.view.ContentNames;
import org.fogofwarlabs.sc4j.engine.content.type.ContentType;
import org.fogofwarlabs.sc4j.smogfront.caligo.CondenserSystem;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.device.DeviceSystem;
import org.fogofwarlabs.sc4j.smogfront.mode.ModuleSwaps;
import org.fogofwarlabs.sc4j.smogfront.rules.SmogfrontPlacementRules;
import org.fogofwarlabs.sc4j.smogfront.work.RepairSystem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Names the game's content on the HUD: the shown names of the content ({@link GameTexts#getName}) and the texts of the refusals of the
 * devices ({@link DeviceSystem}): a unit that needs a free device, and a device an enemy holds; of the repairs ({@link RepairSystem}): a
 * unit that has all its hit points; of the module swaps ({@link ModuleSwaps}): a unit without swap station near it, and a module
 * that is not researched; of a drop-off site too near the resources ({@link SmogfrontPlacementRules#NEAR_RESOURCES}); and of a condenser
 * site without smog or too near another condenser ({@link CondenserSystem#NEEDS_SMOG}, {@link CondenserSystem#TOO_CLOSE}).
 */
public final class SmogfrontNames implements ContentNames {
    private final @NotNull GameTexts texts;

    /**
     * Creates a {@link SmogfrontNames} instance.
     *
     * @param texts the game's texts
     */
    public SmogfrontNames(@NotNull GameTexts texts) {
        this.texts = texts;
    }

    /**
     * Returns the shown name of a content type.
     *
     * @param type the content type
     * @return the name
     */
    @Override
    public @NotNull String getName(@NotNull ContentType type) {
        return this.texts.getName(type);
    }

    /**
     * Finds the shown text of a site refusal ({@link ActionVerdict.Reason#INVALID_SITE}), such as one a mod defines
     * ({@link ActionVerdict#ofSiteRefusal}).
     * <p>
     * Gives the texts of the device refusals: the device a unit needs ({@link DeviceSystem#getNeedsRefusal}) by the name of its unit tag, and
     * {@link DeviceSystem#HELD_BY_ENEMY}; and the texts of {@link RepairSystem#NOT_DAMAGED}, {@link ModuleSwaps#NO_STATION},
     * {@link ModuleSwaps#NOT_RESEARCHED}, {@link SmogfrontPlacementRules#NEAR_RESOURCES}, {@link CondenserSystem#NEEDS_SMOG} and
     * {@link CondenserSystem#TOO_CLOSE}.
     *
     * @param refusal the verdict of the refused site
     * @return the short line without a final period, or {@code null} to use the HUD's own text
     */
    @Override
    public @Nullable String findSiteRefusalText(@NotNull ActionVerdict refusal) {
        String name = refusal.findSiteRefusalName();

        if (refusal == DeviceSystem.HELD_BY_ENEMY) {
            return this.texts.get(GameText.REFUSAL_HELD);
        }

        if (refusal == RepairSystem.NOT_DAMAGED) {
            return this.texts.get(GameText.REFUSAL_NOT_DAMAGED);
        }

        if (refusal == ModuleSwaps.NO_STATION) {
            return this.texts.get(GameText.REFUSAL_NO_STATION);
        }

        if (refusal == ModuleSwaps.NOT_RESEARCHED) {
            return this.texts.get(GameText.REFUSAL_NOT_RESEARCHED);
        }

        if (refusal == SmogfrontPlacementRules.NEAR_RESOURCES) {
            return this.texts.get(GameText.REFUSAL_NEAR_RESOURCES);
        }

        if (refusal == CondenserSystem.NEEDS_SMOG) {
            return this.texts.get(GameText.REFUSAL_NEEDS_SMOG);
        }

        if (refusal == CondenserSystem.TOO_CLOSE) {
            return this.texts.get(GameText.REFUSAL_CONDENSER_NEAR);
        }

        if (!name.startsWith(DeviceSystem.NEEDS_PREFIX) || name.length() == DeviceSystem.NEEDS_PREFIX.length()) {
            return null;
        }

        String device = name.substring(DeviceSystem.NEEDS_PREFIX.length());

        return this.texts.format(GameText.REFUSAL_NEEDS_FREE, this.texts.getTagName(device));
    }
}
