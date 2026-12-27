package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Reads and writes the texts of a custom map file ({@link MapText}): {@code "@key"} for a declared text, a text in place in the
 * {@value MapText#DEFAULT_LANGUAGE} language, or an object of one text per language.
 */
public final class MapTextUtils {
    /**
     * Reads a text field value.
     *
     * @param value    the value of the field
     * @param location the location of the value, for diagnostics
     * @param declared finds the declared text of a key, {@code null} for none
     * @return the text
     * @throws IOException if the value holds no text or names a text the map does not declare
     */
    public static @NotNull MapText read(@Nullable Object value, @NotNull String location,
                                        @NotNull Function<@NotNull String, @Nullable MapText> declared) throws IOException {
        if (value instanceof String text && text.startsWith(MapText.KEY_PREFIX)) {
            MapText found = declared.apply(text.substring(MapText.KEY_PREFIX.length()));

            if (found == null) {
                throw Exceptions.newIOException("{0}: unknown text {1}.", location, text);
            }

            return found;
        }

        return readTranslations(null, value, location);
    }

    /**
     * Reads the value of a declared text or a text in place.
     *
     * @param key      the key of a declared text, or {@code null} for a text in place
     * @param value    the value: a text in the {@value MapText#DEFAULT_LANGUAGE} language or an object of one text per language
     * @param location the location of the value, for diagnostics
     * @return the text
     * @throws IOException if the value holds no text or no {@value MapText#DEFAULT_LANGUAGE} text
     */
    public static @NotNull MapText readTranslations(@Nullable String key, @Nullable Object value, @NotNull String location) throws IOException {
        if (value instanceof String text) {
            return new MapText(key, Map.of(MapText.DEFAULT_LANGUAGE, text));
        }

        JsonObjectReader object = JsonObjectReader.of(value, location);
        Map<String, String> translations = new LinkedHashMap<>();

        for (Object language : object.getNames()) {
            translations.put(String.valueOf(language), object.getText(String.valueOf(language)));
        }

        if (!translations.containsKey(MapText.DEFAULT_LANGUAGE)) {
            throw Exceptions.newIOException("{0}: the text has no {1} text.", location, MapText.DEFAULT_LANGUAGE);
        }

        return new MapText(key, translations);
    }

    /**
     * Writes a text field value.
     *
     * @param text the text
     * @return {@code "@key"} for a declared text, the text for a text in place in one language, or an object of one text per language
     */
    public static @NotNull Object write(@NotNull MapText text) {
        String key = text.getKey();

        return key != null ? MapText.KEY_PREFIX + key : writeTranslations(text);
    }

    /**
     * Writes the value of a declared text or a text in place.
     *
     * @param text the text
     * @return the text for a text in one language, or an object of one text per language
     */
    public static @NotNull Object writeTranslations(@NotNull MapText text) {
        if (text.getTranslations().size() == 1) {
            return text.getText();
        }

        return new LinkedHashMap<String, Object>(text.getTranslations());
    }

    private MapTextUtils() {
    }
}
