package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Keeps the progress of campaigns between runs of the game, one progress for each campaign.
 */
public interface CampaignProgressStore {
    /**
     * Reads the progress of a campaign.
     *
     * @param campaignId the id of the campaign
     * @return the progress, {@link CampaignProgress#EMPTY} if none is kept or it cannot be read
     */
    @NotNull CampaignProgress load(@NotNull String campaignId);

    /**
     * Keeps the progress of a campaign in place of the one kept before.
     *
     * @param campaignId the id of the campaign
     * @param progress   the progress
     * @throws IOException if the progress cannot be kept; the one kept before stays
     */
    void save(@NotNull String campaignId, @NotNull CampaignProgress progress) throws IOException;
}
