package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Breaks texts into lines.
 */
public final class TextWrapUtils {
    private static final @NotNull String LINE_BREAK = "\n";
    private static final @NotNull String WORD_BREAK = " ";

    /**
     * Breaks a text into lines: at its line breaks, and between words where a line would be wider than the width.
     *
     * @param font  the font of the text
     * @param text  the text
     * @param width the width of the lines
     * @return the lines, at least one
     */
    public static @NotNull List<@NotNull String> wrap(@NotNull Font font, @NotNull String text, float width) {
        List<String> lines = new ArrayList<>();

        for (String paragraph : text.split(LINE_BREAK, -1)) {
            StringBuilder line = new StringBuilder();

            for (String word : paragraph.split(WORD_BREAK)) {
                if (!line.isEmpty() && font.measure(line + WORD_BREAK + word) > width) {
                    lines.add(line.toString());
                    line.setLength(0);
                }

                if (!line.isEmpty()) {
                    line.append(WORD_BREAK);
                }

                line.append(word);
            }

            lines.add(line.toString());
        }

        return lines;
    }

    private TextWrapUtils() {
    }
}
