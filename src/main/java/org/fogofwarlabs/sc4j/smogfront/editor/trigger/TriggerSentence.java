package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerField;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows a condition, an action or the run of a trigger as a sentence ({@link TriggerSentences}): plain text and the values of fields, each a
 * link that changes that value. A field the sentence leaves out while it has no value comes after the sentence as an extra link with the name
 * of the field.
 */
public final class TriggerSentence {
    /**
     * Holds one piece of a sentence: plain text, or the shown value of a field.
     */
    public static final class Piece {
        private final @NotNull String text;
        private final @Nullable TriggerField field;
        private final boolean extra;

        /**
         * Creates a {@link Piece} instance.
         *
         * @param text  the shown text
         * @param field the field whose value the piece shows, or {@code null} for plain text
         * @param extra {@code true} for a field the sentence leaves out, shown by its name after the sentence
         */
        public Piece(@NotNull String text, @Nullable TriggerField field, boolean extra) {
            this.text  = text;
            this.field = field;
            this.extra = extra;
        }


        /**
         * @return the shown text
         */
        public @NotNull String getText() {
            return this.text;
        }

        /**
         * @return {@code true} if the piece is a link that changes the value of a field, {@code false} for plain text
         */
        public boolean isLink() {
            return this.field != null;
        }

        /**
         * @return {@code true} if the piece is a field the sentence leaves out, shown by its name after the sentence, {@code false} otherwise
         */
        public boolean isExtra() {
            return this.extra;
        }


        /**
         * @return the field whose value the piece shows, or {@code null} for plain text
         */
        public @Nullable TriggerField findField() {
            return this.field;
        }

        /**
         * @return the shown text, for diagnostics
         */
        @Override
        public @NotNull String toString() {
            return this.text;
        }
    }


    private final @NotNull List<@NotNull Piece> pieces;

    /**
     * Creates a {@link TriggerSentence} instance.
     *
     * @param pieces the pieces in order, copied
     */
    public TriggerSentence(@NotNull List<@NotNull Piece> pieces) {
        this.pieces = List.copyOf(pieces);
    }


    /**
     * @return the pieces in order: the sentence, then the extra links
     */
    public @NotNull List<@NotNull Piece> getPieces() {
        return this.pieces;
    }

    /**
     * @return the text of the sentence without the extra links
     */
    public @NotNull String getText() {
        StringBuilder text = new StringBuilder();

        for (Piece piece : this.pieces) {
            if (!piece.isExtra()) {
                text.append(piece.getText());
            }
        }

        return text.toString();
    }

    /**
     * Returns the text of the sentence with each link in brackets, and the extra links after it.
     *
     * @return the marked text, such as {@code Wait [2.5] seconds}
     */
    public @NotNull String getMarkedText() {
        StringBuilder text = new StringBuilder();

        for (Piece piece : this.pieces) {
            if (piece.isExtra()) {
                text.append(" +");
            }

            text.append(piece.isLink() ? "[" + piece.getText() + "]" : piece.getText());
        }

        return text.toString();
    }


    /**
     * @return the text of the sentence, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.getText();
    }
}
