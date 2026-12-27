package org.fogofwarlabs.sc4j.smogfront.movement;

/**
 * Lists what the traffic system finds when it checks the trip of a unit ({@link TrafficSystem#checkProgress}).
 */
public enum TripProgress {
    /**
     * The unit comes nearer to its place, or it did so a short time ago.
     */
    MOVING,
    /**
     * The unit made no progress for a while and should take another place or another path.
     */
    BLOCKED,
    /**
     * The unit made no progress after it took other places and paths and should stop.
     */
    STUCK
}
