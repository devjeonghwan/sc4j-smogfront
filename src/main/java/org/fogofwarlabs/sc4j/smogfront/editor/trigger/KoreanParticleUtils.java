package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Chooses the form of a Korean particle that fits the word before it: {@code 이} or {@code 가}, {@code 을} or {@code 를}, {@code 은} or
 * {@code 는}, {@code 과} or {@code 와}, {@code 으로} or {@code 로}, and the like, by whether the word ends in a final consonant.
 * <p>
 * The end of the word is its last letter or digit; marks after it, such as quotes and full stops, are skipped. A Hangul syllable ends in a final
 * consonant when it has one; a digit as it is read ({@code 1} as {@code 일}, {@code 2} as {@code 이}, ...); a Latin letter as a Korean reader
 * says the word: {@code l}, {@code m}, {@code n} and {@code ng} end in a final consonant, other letters do not. A particle without a second
 * form, such as {@code 에} or {@code 의}, stays as it is.
 */
public final class KoreanParticleUtils {
    private static final char FIRST_SYLLABLE = '\uAC00';
    private static final char LAST_SYLLABLE = '\uD7A3';
    private static final int FINALS = 28;
    private static final int FINAL_RIEUL = 8;

    private static final @NotNull String DIGITS_WITH_FINAL = "0136";
    private static final @NotNull String DIGITS_WITH_RIEUL = "178";
    private static final @NotNull String LETTERS_WITH_FINAL = "mn";
    private static final char LETTER_RIEUL = 'l';

    /**
     * The particles with two forms: the form after a final consonant, then the form after none.
     */
    private static final @NotNull List<@NotNull String @NotNull []> PAIRS = List.of(new String[]{"이", "가"}, new String[]{"을", "를"},
                                                                                    new String[]{"은", "는"}, new String[]{"과", "와"},
                                                                                    new String[]{"이나", "나"}, new String[]{"이라는", "라는"},
                                                                                    new String[]{"이에요", "예요"}, new String[]{"아", "야"},
                                                                                    new String[]{"이랑", "랑"});
    private static final @NotNull String WITH_DIRECTION = "으로";
    private static final @NotNull String DIRECTION = "로";

    /**
     * Joins a word and a particle in the form that fits the word.
     *
     * @param word     the word, such as {@code 기지}
     * @param particle the particle in either form, such as {@code 을} or {@code 를}
     * @return the word and the fitting particle, such as {@code 기지를}
     */
    public static @NotNull String attach(@NotNull String word, @NotNull String particle) {
        return word + choose(word, particle);
    }

    /**
     * Chooses the form of a particle that fits a word.
     *
     * @param word     the word
     * @param particle the particle in either form
     * @return the fitting form, or the particle itself if it has one form only
     */
    public static @NotNull String choose(@NotNull String word, @NotNull String particle) {
        int end = findEnd(word);

        if (particle.equals(WITH_DIRECTION) || particle.equals(DIRECTION)) {
            return end == FINAL_RIEUL || end == 0 ? DIRECTION : WITH_DIRECTION;
        }

        for (String[] pair : PAIRS) {
            if (particle.equals(pair[0]) || particle.equals(pair[1])) {
                return end != 0 ? pair[0] : pair[1];
            }
        }

        return particle;
    }

    /**
     * Finds the final consonant at the end of a word.
     *
     * @return {@code 0} for none, {@link #FINAL_RIEUL} for {@code ㄹ}, another positive number for another final consonant
     */
    private static int findEnd(@NotNull String word) {
        String lower = word.toLowerCase(Locale.ROOT);

        for (int index = lower.length() - 1; index >= 0; index--) {
            char character = lower.charAt(index);

            if (character >= FIRST_SYLLABLE && character <= LAST_SYLLABLE) {
                return (character - FIRST_SYLLABLE) % FINALS;
            }

            if (character >= '0' && character <= '9') {
                return DIGITS_WITH_RIEUL.indexOf(character) >= 0 ? FINAL_RIEUL : DIGITS_WITH_FINAL.indexOf(character) >= 0 ? 1 : 0;
            }

            if (character >= 'a' && character <= 'z') {
                boolean endsInNg = character == 'g' && index > 0 && lower.charAt(index - 1) == 'n';

                return character == LETTER_RIEUL ? FINAL_RIEUL : LETTERS_WITH_FINAL.indexOf(character) >= 0 || endsInNg ? 1 : 0;
            }

            if (Character.isLetter(character)) {
                return 0;
            }
        }

        return 0;
    }


    private KoreanParticleUtils() {
    }
}
