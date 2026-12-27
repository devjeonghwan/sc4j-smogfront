package org.fogofwarlabs.sc4j.smogfront.movement;

/**
 * Distance calculations in whole world units.
 */
public final class DistanceUtils {
    private static final int FIRST_BIT = 62;
    private static final int BIT_STEP = 2;

    /**
     * Returns the integer square root of a number.
     *
     * @param value the number, at least {@code 0}
     * @return the largest integer whose square is at most the number
     */
    public static long sqrt(long value) {
        long root = 0;
        long bit = 1L << FIRST_BIT;
        long rest = value;

        while (bit > rest) {
            bit >>= BIT_STEP;
        }

        while (bit != 0) {
            if (rest >= root + bit) {
                rest -= root + bit;
                root = (root >> 1) + bit;
            } else {
                root >>= 1;
            }

            bit >>= BIT_STEP;
        }

        return root;
    }

    private DistanceUtils() {
    }
}
