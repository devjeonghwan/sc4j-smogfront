package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Keeps a copy of the edited map with its unsaved changes in a folder of its own, so that the changes can be restored after the game ended
 * without saving them. The copy never takes the place of the map's file: it is a map file and a note of the map's own file beside it.
 */
public final class RecoveryCopy {
    private static final @NotNull String MAP_FILE = "recovery.json";
    private static final @NotNull String SOURCE_FILE = "recovery-source.txt";
    private static final @NotNull String PARTIAL_SUFFIX = ".partial";

    private final @NotNull Path mapFile;
    private final @NotNull Path sourceFile;

    /**
     * Creates a {@link RecoveryCopy} instance of a folder.
     *
     * @param folder the folder of the copy
     */
    public RecoveryCopy(@NotNull Path folder) {
        this.mapFile    = folder.resolve(MAP_FILE);
        this.sourceFile = folder.resolve(SOURCE_FILE);
    }


    /**
     * @return {@code true} if a copy is kept, {@code false} otherwise
     */
    public boolean exists() {
        return Files.isRegularFile(this.mapFile);
    }

    /**
     * @return the location of the copy, for messages about it
     */
    public @NotNull String getLocation() {
        return this.mapFile.getFileName().toString();
    }


    /**
     * Writes the copy: the bytes are written to a temporary file first, which then replaces the copy.
     *
     * @param contents the map file of the edited map
     * @param source   the map's own file, or {@code null} for a map without one
     * @throws IOException if the copy cannot be written
     */
    public void write(byte @NotNull [] contents, @Nullable Path source) throws IOException {
        Path partial = this.mapFile.resolveSibling(MAP_FILE + PARTIAL_SUFFIX);

        Files.createDirectories(this.mapFile.toAbsolutePath().getParent());
        Files.write(partial, contents);
        Files.move(partial, this.mapFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.writeString(this.sourceFile, source != null ? source.toAbsolutePath().toString() : "", StandardCharsets.UTF_8);
    }

    /**
     * @return the map file of the copy
     * @throws IOException if the copy cannot be read
     */
    public byte @NotNull [] read() throws IOException {
        return Files.readAllBytes(this.mapFile);
    }

    /**
     * @return the map's own file, or {@code null} for a map without one or if the note cannot be read
     */
    public @Nullable Path readSource() {
        try {
            String text = Files.isRegularFile(this.sourceFile) ? Files.readString(this.sourceFile, StandardCharsets.UTF_8).strip() : "";

            return text.isEmpty() ? null : Path.of(text);
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    /**
     * Removes the copy if one is kept.
     *
     * @throws IOException if the copy cannot be removed
     */
    public void delete() throws IOException {
        Files.deleteIfExists(this.mapFile);
        Files.deleteIfExists(this.sourceFile);
    }
}
