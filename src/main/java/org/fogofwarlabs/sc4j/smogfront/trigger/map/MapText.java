package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds a text of a custom map in one or more languages: a text the map declares under a key in its texts section, or a text written in
 * place in a trigger field.
 * <p>
 * Every text has the {@value #DEFAULT_LANGUAGE} language; a language the text does not have shows the {@value #DEFAULT_LANGUAGE} text.
 */
public final class MapText {
    /**
     * The language every text has, shown for a language a text does not have.
     */
    public static final @NotNull String DEFAULT_LANGUAGE = "en";
    /**
     * The prefix of a text field that names a declared text by its key.
     */
    public static final @NotNull String KEY_PREFIX = "@";

    /**
     * Creates a {@link MapText} instance written in place, in the {@value #DEFAULT_LANGUAGE} language only.
     *
     * @param text the text
     * @return the created {@link MapText} instance
     */
    public static @NotNull MapText of(@NotNull String text) {
        return new MapText(null, Map.of(DEFAULT_LANGUAGE, text));
    }


    private final @Nullable String key;
    private final @NotNull Map<@NotNull String, @NotNull String> translations;

    /**
     * Creates a {@link MapText} instance.
     *
     * @param key          the key the map declares the text under, or {@code null} for a text written in place
     * @param translations the text of each language, the {@value #DEFAULT_LANGUAGE} language among them
     * @throws IllegalArgumentException if the texts have no {@value #DEFAULT_LANGUAGE} text
     */
    public MapText(@Nullable String key, @NotNull Map<@NotNull String, @NotNull String> translations) {
        if (!translations.containsKey(DEFAULT_LANGUAGE)) {
            throw Exceptions.newIllegalArgumentException("The text {0} has no {1} text.", key, DEFAULT_LANGUAGE);
        }

        this.key          = key;
        this.translations = Collections.unmodifiableMap(new LinkedHashMap<>(translations));
    }

    /**
     * @return the key the map declares the text under, or {@code null} for a text written in place
     */
    public @Nullable String getKey() {
        return this.key;
    }

    /**
     * @return the text of each language in the order of the map file
     */
    public @NotNull Map<@NotNull String, @NotNull String> getTranslations() {
        return this.translations;
    }

    /**
     * @return the text in the {@value #DEFAULT_LANGUAGE} language
     */
    public @NotNull String getText() {
        return this.get(DEFAULT_LANGUAGE);
    }

    /**
     * Returns the text in a language, or in the {@value #DEFAULT_LANGUAGE} language if the text does not have it.
     *
     * @param language the language code, such as {@code ko}
     * @return the text
     */
    public @NotNull String get(@NotNull String language) {
        String text = this.translations.get(language);

        return text != null ? text : this.translations.get(DEFAULT_LANGUAGE);
    }

    /**
     * @return the key with its prefix, or the {@value #DEFAULT_LANGUAGE} text, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.key != null ? KEY_PREFIX + this.key : this.getText();
    }
}
