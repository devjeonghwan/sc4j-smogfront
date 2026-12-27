package org.fogofwarlabs.sc4j.smogfront.work;

/**
 * How far a worker is on its way to the place it takes at the object it works at ({@link WorkPlaces#walk}).
 */
public enum ApproachState {
    /**
     * The worker is on its way to its place.
     */
    WALKING,
    /**
     * The worker stands at the object and may work.
     */
    ARRIVED,
    /**
     * The worker has no way to the object.
     */
    NO_WAY
}
