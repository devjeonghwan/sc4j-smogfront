package org.fogofwarlabs.sc4j.smogfront.replay;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.app.GameFileEntry;
import org.fogofwarlabs.sc4j.engine.app.GameFileListUtils;
import org.fogofwarlabs.sc4j.engine.file.GameFileFormat;
import org.fogofwarlabs.sc4j.engine.file.GamePlayback;
import org.fogofwarlabs.sc4j.engine.file.GameRecording;
import org.fogofwarlabs.sc4j.engine.mod.ModRun;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Keeps the replays of the game's run: the files of the run's replay formats in the replay folder of the mod's storage. A recorded game is
 * saved under a name of the time it was saved at, {@value #NAME_PREFIX} and the local date and time to the second.
 */
public final class ReplayLibrary {
    /**
     * The start of the file name of a saved replay.
     */
    public static final @NotNull String NAME_PREFIX = "game-";

    private static final @NotNull DateTimeFormatter NAME_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * Finds the time a replay was recorded at: the time its header holds, else the time its file was last changed.
     */
    private static @NotNull Instant findRecordedTime(@NotNull GameFileEntry entry) {
        if (entry.getSummary() instanceof ReplaySummary summary) {
            return Instant.ofEpochMilli(summary.getRecordedTime());
        }

        return entry.getModifiedTime();
    }


    private final @NotNull ModRun run;

    /**
     * Creates a {@link ReplayLibrary} instance.
     *
     * @param run the mod's run, which holds the replay formats and the replay folder
     */
    public ReplayLibrary(@NotNull ModRun run) {
        this.run = run;
    }

    /**
     * Lists the replays of the replay folder that a replay format of the run reads.
     *
     * @return the replays, the newest first
     * @throws IOException if the folder cannot be read
     */
    public @NotNull List<@NotNull GameFileEntry> list() throws IOException {
        Path folder = this.run.getContext().getFiles().getReplaysDirectory();
        List<GameFileEntry> entries = new ArrayList<>();

        if (Files.isDirectory(folder)) {
            entries.addAll(GameFileListUtils.list(folder, this.run.getReplayFormats()));
        }

        entries.sort(Comparator.comparing(ReplayLibrary::findRecordedTime).reversed());

        return entries;
    }

    /**
     * Saves a recorded game to the replay folder.
     *
     * @param recording the recording of the game, created by the format the run records in
     * @return the file name of the saved replay
     * @throws IOException if the file cannot be written
     */
    public @NotNull String save(@NotNull GameRecording recording) throws IOException {
        return this.run.writeReplay(recording, NAME_PREFIX + NAME_TIME.format(Instant.now().atZone(ZoneId.systemDefault())));
    }

    /**
     * Reads a replay for playback through the replay format that recognizes it.
     *
     * @param file the replay file
     * @return the playback of the replay
     * @throws IOException if the file cannot be read or no replay format of the run plays it
     */
    public @NotNull GamePlayback read(@NotNull Path file) throws IOException {
        byte[] contents = Files.readAllBytes(file);

        for (GameFileFormat<?> format : this.run.getReplayFormats()) {
            if (format.matches(contents)) {
                return format.readPlayback(contents);
            }
        }

        throw Exceptions.newIOException("No replay format plays {0}.", file.getFileName());
    }

    /**
     * Deletes a replay of the replay folder.
     *
     * @param entry the replay
     * @throws IOException if the file cannot be deleted
     */
    public void delete(@NotNull GameFileEntry entry) throws IOException {
        Files.deleteIfExists(entry.getPath());
    }
}
