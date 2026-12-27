package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Loads the campaign files of the game's resources by their names ({@link CampaignReader}).
 */
public final class CampaignLibrary {
    /**
     * The resource folder of the campaign files.
     */
    public static final @NotNull String CAMPAIGN_ROOT = "smogfront/campaigns/";

    /**
     * The name of the game's campaign.
     */
    public static final @NotNull String CAMPAIGN = "campaign";
    /**
     * The name of the campaign the tests play.
     */
    public static final @NotNull String TEST_CAMPAIGN = "test";

    /**
     * The names of the campaign files of the game.
     */
    public static final @NotNull List<@NotNull String> NAMES = List.of(CAMPAIGN, TEST_CAMPAIGN);

    private static final @NotNull String FILE_EXTENSION = ".json";

    private final @NotNull ClassLoader loader;
    private final @NotNull CampaignReader reader;

    /**
     * Creates a {@link CampaignLibrary} instance.
     *
     * @param loader the class loader of the game's resources
     * @param reader reads the files
     */
    public CampaignLibrary(@NotNull ClassLoader loader, @NotNull CampaignReader reader) {
        this.loader = loader;
        this.reader = reader;
    }

    /**
     * @return the reader of the files
     */
    public @NotNull CampaignReader getReader() {
        return this.reader;
    }


    /**
     * Loads a campaign with the maps of its missions.
     *
     * @param name the name of the campaign file without its extension
     * @return the campaign
     * @throws IOException if there is no such file or it cannot be read
     */
    public @NotNull Campaign load(@NotNull String name) throws IOException {
        String resource = CAMPAIGN_ROOT + name + FILE_EXTENSION;

        try (InputStream input = this.loader.getResourceAsStream(resource)) {
            if (input == null) {
                throw Exceptions.newIOException("The campaign {0} is missing.", resource);
            }

            return this.reader.read(input.readAllBytes(), resource);
        }
    }
}
