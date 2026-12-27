package org.fogofwarlabs.sc4j.smogfront.client.sound;

/**
 * Names what a sound of the world is the sound of, which gives the sound its priority among the channels and, from the game's mix
 * ({@link SoundMix}), its gain, the least time between two starts of the same sound, the number of voices of the same sound and whether it
 * is heard only on the screen.
 */
public enum WorldSoundKind {
    /**
     * A shot of a weapon.
     */
    FIRE(3, SoundMix.FIRE_GAIN, SoundMix.FIRE_INTERVAL, SoundMix.FIRE_VOICES, false),
    /**
     * A projectile that ends its flight.
     */
    IMPACT(5, SoundMix.IMPACT_GAIN, SoundMix.IMPACT_INTERVAL, SoundMix.IMPACT_VOICES, false),
    /**
     * A unit that dies.
     */
    DEATH(6, SoundMix.DEATH_GAIN, SoundMix.DEATH_INTERVAL, SoundMix.DEATH_VOICES, false),
    /**
     * A unit that loses hit points, played quietly.
     */
    HIT(1, SoundMix.HIT_GAIN, SoundMix.HIT_INTERVAL, SoundMix.HIT_VOICES, false),
    /**
     * A mechanism of a unit or a building, such as a mode switch.
     */
    MECHANISM(4, SoundMix.MECHANISM_GAIN, SoundMix.MECHANISM_INTERVAL, SoundMix.MECHANISM_VOICES, false),
    /**
     * The work of a unit, such as gathering: background, played quietly and only on the screen.
     */
    WORK(0, SoundMix.WORK_GAIN, SoundMix.WORK_INTERVAL, SoundMix.WORK_VOICES, true);

    private final int priority;

    private final float gain;
    private final long interval;
    private final int voices;
    private final boolean screenOnly;

    WorldSoundKind(int priority, float gain, long interval, int voices, boolean screenOnly) {
        this.priority = priority;

        this.gain       = gain;
        this.interval   = interval;
        this.voices     = voices;
        this.screenOnly = screenOnly;
    }

    /**
     * @return the priority of the sound among the channels of the world; a sound takes the channel of a playing sound of lower priority
     */
    public int getPriority() {
        return this.priority;
    }

    /**
     * @return the linear gain of the sound at the centre of the screen
     */
    public float getGain() {
        return this.gain;
    }

    /**
     * @return the least time between two starts of the same sound, in milliseconds
     */
    public long getInterval() {
        return this.interval;
    }

    /**
     * @return the number of voices the same sound plays at once
     */
    public int getVoices() {
        return this.voices;
    }

    /**
     * @return {@code true} if the sound is silent outside the free part of the screen, {@code false} if it fades with the distance from it
     */
    public boolean isScreenOnly() {
        return this.screenOnly;
    }
}
