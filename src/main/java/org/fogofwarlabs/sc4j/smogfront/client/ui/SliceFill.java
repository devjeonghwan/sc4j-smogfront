package org.fogofwarlabs.sc4j.smogfront.client.ui;


/**
 * Determines how the edges and the centre of a picture sliced by its borders ({@link SlicedBox}) fill a box larger than the picture.
 */
public enum SliceFill {
    /**
     * The pieces stretch to the size of the box, for pictures whose edges and centre have no pattern along their length.
     */
    STRETCH,
    /**
     * The pieces keep their scaled size and repeat, the last one cut off where the box ends, for pictures whose edges and centre join their
     * own start.
     */
    REPEAT
}
