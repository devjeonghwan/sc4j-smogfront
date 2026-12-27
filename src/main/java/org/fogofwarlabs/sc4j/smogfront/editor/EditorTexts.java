package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameLanguage;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Reads the texts of the map editor in the language of a locale from the editor's translation table ({@link EditorText}): the names of the
 * tools and buttons, the messages, and the names of the tilesets, the grounds of each tileset and the decal pictures.
 * <p>
 * A tileset's name has the key {@code tileset_<tileset>}, a ground's {@code ground_<tileset>_<position>} with the position of its code among
 * {@value #GROUND_ORDER}, lowest first, and a decal picture's {@code decal_<name>} with the picture's name without its folder and number, the
 * number shown after it.
 */
public final class EditorTexts {
    /**
     * The ground codes of the tilesets, lowest first.
     */
    public static final @NotNull String GROUND_ORDER = ".prhm~";

    private static final @NotNull String TABLE_NAME = "smogfront.text.editor";
    private static final ResourceBundle.@NotNull Control NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(
            ResourceBundle.Control.FORMAT_PROPERTIES
    );

    private static final @NotNull String TILESET_PREFIX = "tileset_";
    private static final @NotNull String GROUND_PREFIX = "ground_";
    private static final @NotNull String DECAL_PREFIX = "decal_";
    private static final char KEY_SEPARATOR = '_';
    private static final char FOLDER_SEPARATOR = '/';
    private static final char WORD_SEPARATOR = '-';

    /**
     * Creates an {@link EditorTexts} instance with the texts of the language of a locale, English for a language the game has no texts in.
     *
     * @param locale the locale
     * @return the created {@link EditorTexts} instance
     */
    public static @NotNull EditorTexts of(@NotNull Locale locale) {
        GameLanguage language = GameLanguage.of(locale);

        return new EditorTexts(ResourceBundle.getBundle(TABLE_NAME, language.getLocale(), EditorTexts.class.getClassLoader(), NO_FALLBACK));
    }

    private final @NotNull ResourceBundle table;

    private EditorTexts(@NotNull ResourceBundle table) {
        this.table = table;
    }

    /**
     * Returns a text.
     *
     * @param text the text
     * @return the text in the language
     */
    public @NotNull String get(@NotNull EditorText text) {
        return this.table.getString(text.getTranslationKey());
    }

    /**
     * Returns a text with its placeholders filled.
     *
     * @param text   the text
     * @param values the values of the placeholders in order
     * @return the filled text in the language
     */
    public @NotNull String format(@NotNull EditorText text, @NotNull Object @NotNull ... values) {
        return Exceptions.format(this.get(text), values);
    }

    /**
     * Returns the name of a tileset.
     *
     * @param tileset the name of the tileset graphics
     * @return the shown name, or the tileset's own name if the table has none
     */
    public @NotNull String getTilesetName(@NotNull String tileset) {
        return this.find(TILESET_PREFIX + tileset, tileset);
    }

    /**
     * Returns the name of a ground of a tileset.
     *
     * @param tileset the name of the tileset graphics
     * @param ground  the ground code
     * @return the shown name, or the code if the table has none
     */
    public @NotNull String getGroundName(@NotNull String tileset, char ground) {
        return this.find(GROUND_PREFIX + tileset + KEY_SEPARATOR + GROUND_ORDER.indexOf(ground), String.valueOf(ground));
    }

    /**
     * Returns the name of a decal picture: the name of its kind and its number, such as {@code Crater 2} for {@code decals/crater-2}.
     *
     * @param picture the key name of the picture
     * @return the shown name, or the picture's name if the table has none
     */
    public @NotNull String getDecalName(@NotNull String picture) {
        String name = picture.substring(picture.lastIndexOf(FOLDER_SEPARATOR) + 1);
        int numberStart = name.lastIndexOf(WORD_SEPARATOR);
        boolean numbered = numberStart > 0 && name.substring(numberStart + 1).chars().allMatch(Character::isDigit);
        String kind = numbered ? name.substring(0, numberStart) : name;
        String shown = this.find(DECAL_PREFIX + kind.replace(WORD_SEPARATOR, KEY_SEPARATOR), name);

        return numbered ? shown + ' ' + name.substring(numberStart + 1) : shown;
    }

    private @NotNull String find(@NotNull String key, @NotNull String fallback) {
        try {
            return this.table.getString(key);
        } catch (MissingResourceException exception) {
            return fallback;
        }
    }
}
