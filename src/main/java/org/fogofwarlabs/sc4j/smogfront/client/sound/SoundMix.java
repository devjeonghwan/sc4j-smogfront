package org.fogofwarlabs.sc4j.smogfront.client.sound;

/**
 * Holds every gain and every rate limit of the game's sounds in one place. Gains are linear, {@code 1} for a sound at its full level; a limit
 * in milliseconds is client time, a limit in ticks is game time.
 * <p>
 * Each kind of sound of the world ({@link WorldSoundKind}) has a gain at the centre of the screen, the least time between two starts of the
 * same sound and the number of voices the same sound plays at once, so the sound many units make at a time neither restarts faster than its
 * limit nor piles up. The work of units is background: quiet, heard only on the screen, one voice per sound and at most one start per
 * second, however many units work.
 * <p>
 * The music has one gain for every track, and the times of its fades, of the silence between two tracks and of the change between the field
 * music and the battle music.
 */
public final class SoundMix {
    /**
     * The gain of a shot of a weapon.
     */
    public static final float FIRE_GAIN = 1.0f;
    /**
     * The least time between two starts of the same shot sound, in milliseconds.
     */
    public static final long FIRE_INTERVAL = 70;
    /**
     * The number of voices of the same shot sound.
     */
    public static final int FIRE_VOICES = 3;

    /**
     * The gain of a projectile that ends its flight.
     */
    public static final float IMPACT_GAIN = 1.0f;
    /**
     * The least time between two starts of the same impact sound, in milliseconds.
     */
    public static final long IMPACT_INTERVAL = 90;
    /**
     * The number of voices of the same impact sound.
     */
    public static final int IMPACT_VOICES = 2;

    /**
     * The gain of a unit that dies.
     */
    public static final float DEATH_GAIN = 1.0f;
    /**
     * The least time between two starts of the same death sound, in milliseconds.
     */
    public static final long DEATH_INTERVAL = 120;
    /**
     * The number of voices of the same death sound.
     */
    public static final int DEATH_VOICES = 2;

    /**
     * The gain of a unit that loses hit points.
     */
    public static final float HIT_GAIN = 0.3f;
    /**
     * The least time between two starts of the same hit sound, in milliseconds.
     */
    public static final long HIT_INTERVAL = 200;
    /**
     * The number of voices of the same hit sound.
     */
    public static final int HIT_VOICES = 2;

    /**
     * The gain of a mechanism of a unit or a building, such as a mode switch.
     */
    public static final float MECHANISM_GAIN = 0.8f;
    /**
     * The least time between two starts of the same mechanism sound, in milliseconds.
     */
    public static final long MECHANISM_INTERVAL = 120;
    /**
     * The number of voices of the same mechanism sound.
     */
    public static final int MECHANISM_VOICES = 2;

    /**
     * The gain of the work of a unit, such as gathering, a drop-off, a repair step or a salvage step.
     */
    public static final float WORK_GAIN = 0.25f;
    /**
     * The least time between two starts of the same work sound, in milliseconds, for all units together.
     */
    public static final long WORK_INTERVAL = 1000;
    /**
     * The number of voices of the same work sound.
     */
    public static final int WORK_VOICES = 1;

    /**
     * The gain of a loop of the world, such as a construction loop, at the centre of the screen.
     */
    public static final float LOOP_GAIN = 0.25f;
    /**
     * The time a loop of the world takes to fade in or out, in milliseconds.
     */
    public static final long LOOP_FADE_MILLISECONDS = 250;
    /**
     * The gain at and below which a loop does not play.
     */
    public static final float LOOP_SILENT_GAIN = 0.005f;

    /**
     * The gain of a sound of the world at the edge of the free part of the screen, as a part of its gain at the centre.
     */
    public static final float EDGE_GAIN = 0.6f;
    /**
     * The distance outside the free part of the screen at which a sound of the world is silent, in world units.
     */
    public static final int FALLOFF_DISTANCE = 320;
    /**
     * The part of the stereo width a sound at the left or the right edge of the screen is moved to.
     */
    public static final float STEREO_WIDTH = 0.8f;
    /**
     * The gain at and below which a sound of the world does not start.
     */
    public static final float SILENT_GAIN = 0.02f;

    /**
     * The gain of an interface sound.
     */
    public static final float INTERFACE_GAIN = 1.0f;
    /**
     * The gain of the interface sound of a hovered widget.
     */
    public static final float HOVER_GAIN = 0.4f;
    /**
     * The gain of an alert or a sting.
     */
    public static final float ALERT_GAIN = 1.0f;
    /**
     * The gain of the ambience under the ambience volume of the options.
     */
    public static final float AMBIENCE_GAIN = 1.0f;

    /**
     * The gain of the music under the music volume of the engine settings.
     */
    public static final float MUSIC_GAIN = 0.5f;
    /**
     * The part of its gain the music keeps while the menu of a game is open.
     */
    public static final float MUSIC_LOWERED_LEVEL = 0.5f;
    /**
     * The time a track takes to fade out when another track takes its place, and the other track to fade in, in milliseconds.
     */
    public static final long MUSIC_FADE_MILLISECONDS = 2000;
    /**
     * The silence between two field tracks, in milliseconds.
     */
    public static final long MUSIC_GAP_MILLISECONDS = 4000;

    /**
     * The number of channels of the sounds of the world.
     */
    public static final int WORLD_CHANNELS = 12;
    /**
     * The number of channels of the interface sounds.
     */
    public static final int INTERFACE_CHANNELS = 4;
    /**
     * The number of channels of the alerts.
     */
    public static final int ALERT_CHANNELS = 2;

    /**
     * The ticks between two gather sounds one worker asks for.
     */
    public static final int GATHER_TICKS = 18;
    /**
     * The least ticks between two alerts of an attack.
     */
    public static final int ATTACK_ALERT_TICKS = 240;

    /**
     * The ticks a unit counts as fighting after it fired a weapon or lost hit points.
     */
    public static final int FIGHT_TICKS = 100;
    /**
     * The number of units of the person that fight at a time from which the battle music plays.
     */
    public static final int BATTLE_UNITS = 3;
    /**
     * The number of units of all players that fight at a time from which the battle music plays in a game without a person.
     */
    public static final int VIEWED_BATTLE_UNITS = 6;
    /**
     * The least time the battle music plays, in milliseconds.
     */
    public static final long BATTLE_HOLD_MILLISECONDS = 30000;
    /**
     * The time without a fight after which the battle music gives way to the field music, in milliseconds.
     */
    public static final long BATTLE_CALM_MILLISECONDS = 15000;

    private SoundMix() {
    }
}
