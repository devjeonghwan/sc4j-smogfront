package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;

/**
 * Holds one value per cell of an edited map beside its grounds, such as the level of a mod's map section that covers every cell, from
 * {@code 0} up to a maximum.
 */
public final class CellLayer {
    private final @NotNull String name;
    private final int maximumValue;

    private final int columnCount;
    private final byte @NotNull [] values;

    /**
     * Creates a {@link CellLayer} instance whose cells hold {@code 0}.
     *
     * @param name         the name of the layer
     * @param maximumValue the largest value of a cell, {@code 1} to {@code 255}
     * @param columnCount  the columns of the map
     * @param rowCount     the rows of the map
     * @throws IllegalArgumentException if the maximum is outside {@code 1} to {@code 255}
     */
    public CellLayer(@NotNull String name, int maximumValue, int columnCount, int rowCount) {
        if (maximumValue < 1 || maximumValue > Byte.toUnsignedInt((byte) -1)) {
            throw Exceptions.newIllegalArgumentException("The cell layer {0} has the maximum {1}, not 1 to 255.", name, maximumValue);
        }

        this.name         = name;
        this.maximumValue = maximumValue;

        this.columnCount = columnCount;
        this.values      = new byte[columnCount * rowCount];
    }

    /**
     * @return the name of the layer
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the columns of the map
     */
    public int getColumnCount() {
        return this.columnCount;
    }

    /**
     * @return the rows of the map
     */
    public int getRowCount() {
        return this.values.length / this.columnCount;
    }


    /**
     * Returns the value of a cell.
     *
     * @param column the column
     * @param row    the row
     * @return the value, {@code 0} up to the maximum
     */
    public int get(int column, int row) {
        return Byte.toUnsignedInt(this.values[row * this.columnCount + column]);
    }

    /**
     * Sets the value of a cell.
     *
     * @param column the column
     * @param row    the row
     * @param value  the value, {@code 0} up to the maximum
     * @throws IllegalArgumentException if the value is outside {@code 0} to the maximum
     */
    public void set(int column, int row, int value) {
        if (value < 0 || value > this.maximumValue) {
            throw Exceptions.newIllegalArgumentException("The value {0} of the cell layer {1} is outside 0 to {2}.",
                                                         value, this.name, this.maximumValue);
        }

        this.values[row * this.columnCount + column] = (byte) value;
    }

    /**
     * Tells whether any cell holds more than {@code 0}.
     *
     * @return {@code true} if a cell holds a value, {@code false} otherwise
     */
    public boolean hasValues() {
        for (byte value : this.values) {
            if (value != 0) {
                return true;
            }
        }

        return false;
    }
}
