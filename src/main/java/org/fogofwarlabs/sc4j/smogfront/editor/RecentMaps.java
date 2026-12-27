package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the maps the editor opened or saved last, the newest first, as one key a line in a file of the editor's folder.
 */
final class RecentMaps {
    private static final @NotNull String FILE = "recent.txt";
    private static final int LIMIT = 8;

    private final @NotNull Path file;

    /**
     * Creates a {@link RecentMaps} instance of a folder.
     *
     * @param folder the editor's folder
     */
    RecentMaps(@NotNull Path folder) {
        this.file = folder.resolve(FILE);
    }


    /**
     * @return the keys of the recent maps, the newest first, empty if the list cannot be read
     */
    @NotNull List<@NotNull String> read() {
        List<String> keys = new ArrayList<>();

        try {
            if (Files.isRegularFile(this.file)) {
                for (String line : Files.readAllLines(this.file, StandardCharsets.UTF_8)) {
                    if (!line.isBlank() && !keys.contains(line.strip())) {
                        keys.add(line.strip());
                    }
                }
            }
        } catch (IOException exception) {
            return keys;
        }

        return keys;
    }

    /**
     * Puts a map at the top of the list; the oldest falls off past the limit. A list that cannot be written stays as it was.
     *
     * @param key the key of the map
     */
    void add(@NotNull String key) {
        List<String> keys = this.read();

        keys.remove(key);
        keys.addFirst(key);

        try {
            Files.createDirectories(this.file.toAbsolutePath().getParent());
            Files.write(this.file, keys.subList(0, Math.min(LIMIT, keys.size())), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return;
        }
    }
}
