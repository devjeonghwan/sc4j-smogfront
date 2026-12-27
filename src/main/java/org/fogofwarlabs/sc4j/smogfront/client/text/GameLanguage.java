package org.fogofwarlabs.sc4j.smogfront.client.text;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Names a language the game's texts are written in ({@link GameTexts}), with its language tag and its name in itself.
 */
public enum GameLanguage {
    /**
     * English, the language of the content and of the base table.
     */
    ENGLISH("en", "English"),
    /**
     * Korean.
     */
    KOREAN("ko", "한국어");

    /**
     * Finds the language of a locale.
     *
     * @param locale the locale
     * @return the language, English for a locale of another language
     */
    public static @NotNull GameLanguage of(@NotNull Locale locale) {
        for (GameLanguage language : values()) {
            if (language.tag.equals(locale.getLanguage())) {
                return language;
            }
        }

        return ENGLISH;
    }


    private final @NotNull String tag;
    private final @NotNull String name;

    private final @NotNull Locale locale;

    GameLanguage(@NotNull String tag, @NotNull String name) {
        this.tag  = tag;
        this.name = name;

        this.locale = Locale.forLanguageTag(tag);
    }

    /**
     * @return the language tag, such as {@code en}
     */
    public @NotNull String getTag() {
        return this.tag;
    }

    /**
     * @return the name of the language written in the language itself
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the locale of the language
     */
    public @NotNull Locale getLocale() {
        return this.locale;
    }
}
