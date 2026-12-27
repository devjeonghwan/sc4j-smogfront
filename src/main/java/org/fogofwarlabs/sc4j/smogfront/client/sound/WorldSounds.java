package org.fogofwarlabs.sc4j.smogfront.client.sound;

import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.engine.client.audio.PlayingSound;
import org.fogofwarlabs.sc4j.engine.client.audio.SoundPositioning;
import org.fogofwarlabs.sc4j.engine.client.camera.Camera;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Plays the sounds of the world of one game by where they are on the map: a sound is loudest at the centre of the part of the screen the HUD
 * leaves free, {@value SoundMix#EDGE_GAIN} times as loud at its edge and silent {@value SoundMix#FALLOFF_DISTANCE} world units outside it; it
 * plays to the left or the right by its horizontal place on the screen. A place the viewed player does not see plays nothing, and a sound
 * of a kind that is heard only on the screen ({@link WorldSoundKind#isScreenOnly()}) plays nothing outside that part.
 * <p>
 * The sounds asked for since the last update start together at the update ({@link #update}): of the same sound only the loudest starts, not
 * sooner after its last start than its kind allows ({@link WorldSoundKind#getInterval()}) and not while as many of it play as its kind
 * allows ({@link WorldSoundKind#getVoices()}), so a sound many units make plays once and does not pile up.
 * <p>
 * A loop plays while a place on the screen feeds it ({@link #feedLoop}), as loud as the loudest of the places that fed it since the last
 * update, fading over {@value SoundMix#LOOP_FADE_MILLISECONDS} milliseconds.
 * <p>
 * The gains and the limits are those of the game's mix ({@link SoundMix}).
 */
public final class WorldSounds implements AutoCloseable {
    /**
     * The loop of a building of the Seren under construction.
     */
    public static final @NotNull String SEREN_CONSTRUCTION_LOOP = "mechanisms/construct-loop-1";
    /**
     * The loop of a building of the Faber that unfolds.
     */
    public static final @NotNull String FABER_CONSTRUCTION_LOOP = "mechanisms/construct-loop-2";
    /**
     * The loop of a working extractor.
     */
    public static final @NotNull String EXTRACTOR_LOOP = "mechanisms/extractor-loop";

    /**
     * The sound of a worker that cuts into a husk.
     */
    public static final @NotNull String GATHER = "mechanisms/gather-husk";
    /**
     * The sound of a worker that sets its load down.
     */
    public static final @NotNull String DROP_OFF = "mechanisms/drop-off";
    /**
     * The sound of a tap that starts to draw.
     */
    public static final @NotNull String TAP_ON = "mechanisms/tap-on";
    /**
     * The sound of a stack that stops.
     */
    public static final @NotNull String STACK_STOP = "mechanisms/stack-stop";
    /**
     * The sound of a stack that starts.
     */
    public static final @NotNull String STACK_START = "mechanisms/stack-start";
    /**
     * The sound of a scrubber that starts to clean.
     */
    public static final @NotNull String SCRUBBER_ON = "mechanisms/scrubber-on";
    /**
     * The sound of a repair step.
     */
    public static final @NotNull String REPAIR = "mechanisms/repair";
    /**
     * The sound of a salvage step.
     */
    public static final @NotNull String SALVAGE = "mechanisms/salvage";

    private static final float HALF = 0.5f;

    private static final int SEED_TIME_FACTOR = 31;
    private static final int SEED_POSITION_FACTOR = 7;

    /**
     * Holds the loudest request of one sound since the last update.
     */
    private static final class Request {
        private final @NotNull WorldSoundKind kind;
        private final int seed;

        private final float gain;
        private final float pan;

        private Request(@NotNull WorldSoundKind kind, int seed, float gain, float pan) {
            this.kind = kind;
            this.seed = seed;

            this.gain = gain;
            this.pan  = pan;
        }
    }

    /**
     * Holds one loop of the world with the loudest place that fed it since the last update.
     */
    private static final class FedLoop {
        private final @NotNull SoundLoop loop;

        private float fed;
        private float gain;

        private FedLoop(@NotNull SoundLoop loop) {
            this.loop = loop;

            this.fed  = 0;
            this.gain = 0;
        }
    }

    /**
     * Returns the seed that chooses the variant of a sound at a time and a place ({@link SmogfrontSounds#playWorld}).
     *
     * @param time the game time in ticks
     * @param x    the horizontal map position
     * @param y    the vertical map position
     * @return the seed
     */
    public static int getSeed(int time, int x, int y) {
        return time * SEED_TIME_FACTOR + x * SEED_POSITION_FACTOR + y;
    }


    private final @NotNull SmogfrontSounds sounds;

    private final @NotNull GameView view;
    private final @NotNull Camera camera;
    private final @NotNull SoundPositioning positioning;

    private final @NotNull Map<@NotNull String, @NotNull Request> requests;
    private final @NotNull Map<@NotNull String, @NotNull Long> lastStarts;
    private final @NotNull Map<@NotNull String, @NotNull List<@NotNull PlayingSound>> voices;
    private final @NotNull Map<@NotNull String, @NotNull FedLoop> loops;

    private long time;

    /**
     * Creates a {@link WorldSounds} instance without sounds.
     *
     * @param sounds the sounds of the game
     * @param view   the view of the game the sounds belong to
     * @param camera the camera of the game's screen
     */
    public WorldSounds(@NotNull SmogfrontSounds sounds, @NotNull GameView view, @NotNull Camera camera) {
        this.sounds = sounds;

        this.view        = view;
        this.camera      = camera;
        this.positioning = new SoundPositioning(SoundPositioning.FULL_VOLUME, SoundMix.FALLOFF_DISTANCE, SoundMix.STEREO_WIDTH);

        this.requests   = new LinkedHashMap<>();
        this.lastStarts = new HashMap<>();
        this.voices     = new HashMap<>();
        this.loops      = new LinkedHashMap<>();

        this.time = 0;
    }

    /**
     * Returns how loud a sound at a map position is that fades with the distance from the free part of the screen
     * ({@link #findGain(int, int, boolean)}).
     *
     * @param x the horizontal map position
     * @param y the vertical map position
     * @return the gain from {@code 0} to {@code 1}; {@code 0} at a position the viewed player does not see
     */
    public float findGain(int x, int y) {
        return this.findGain(x, y, false);
    }

    /**
     * Returns how loud a sound at a map position is on the screen.
     *
     * @param x          the horizontal map position
     * @param y          the vertical map position
     * @param screenOnly whether the sound is silent outside the free part of the screen; otherwise it fades with the distance from it
     * @return the gain from {@code 0} to {@code 1}; {@code 0} at a position the viewed player does not see
     */
    public float findGain(int x, int y, boolean screenOnly) {
        Player person = this.view.findViewedPlayer();

        if (person != null && !this.view.isVisible(person, x, y)) {
            return 0;
        }

        return this.findScreenGain(x, y, screenOnly);
    }

    /**
     * Returns how loud a sound at a map position is on the screen, whether the viewed player sees the position or not.
     */
    private float findScreenGain(int x, int y, boolean screenOnly) {
        float width = this.camera.getShownWidth();
        float height = this.camera.getShownHeight();

        if (width <= 0 || height <= 0) {
            return 0;
        }

        float left = this.camera.getShownX();
        float top = this.camera.getShownY();
        float halfWidth = width * HALF;
        float halfHeight = height * HALF;
        int volume = this.positioning.getVolume(0, x, y, (int) left, (int) top, (int) (left + width), (int) (top + height));
        float offCenter = Math.max(Math.abs(x - left - halfWidth) / halfWidth, Math.abs(y - top - halfHeight) / halfHeight);

        if (screenOnly && offCenter > 1) {
            return 0;
        }

        return volume * (1 - (1 - SoundMix.EDGE_GAIN) * Math.min(offCenter, 1)) / SoundPositioning.FULL_VOLUME;
    }

    /**
     * Returns where a sound at a horizontal map position plays between the left and the right.
     *
     * @param x the horizontal map position
     * @return the stereo position from {@code -1} (left) to {@code 1} (right)
     */
    public float findPan(int x) {
        float left = this.camera.getShownX();

        return this.positioning.getPan(x, (int) left, (int) (left + this.camera.getShownWidth()));
    }


    /**
     * Asks for a sound at a map position; it starts at the next update unless the same sound is asked for at a louder place, started too
     * short a time ago, plays with all its voices or is silent there. A heard sound plays out of sight too, such as the one of the death of
     * a unit of the player, whose sight ends with it.
     *
     * @param name  the name of the sound
     * @param kind  what the sound is the sound of
     * @param x     the horizontal map position
     * @param y     the vertical map position
     * @param seed  chooses the variant of the sound ({@link #getSeed})
     * @param heard whether the sound also plays at a position the viewed player does not see
     */
    public void request(@NotNull String name, @NotNull WorldSoundKind kind, int x, int y, int seed, boolean heard) {
        float placeGain = heard ? this.findScreenGain(x, y, kind.isScreenOnly()) : this.findGain(x, y, kind.isScreenOnly());
        float gain = placeGain * kind.getGain();
        Request loudest = this.requests.get(name);

        if (gain > SoundMix.SILENT_GAIN && (loudest == null || gain > loudest.gain)) {
            this.requests.put(name, new Request(kind, seed, gain, this.findPan(x)));
        }
    }

    /**
     * Feeds a loop from a map position until the next update: the loop plays as loud as the loudest of the positions that feed it. A
     * position outside the free part of the screen feeds nothing.
     *
     * @param name the id of the pack sound of the loop, such as {@link #SEREN_CONSTRUCTION_LOOP}
     * @param x    the horizontal map position
     * @param y    the vertical map position
     * @throws IllegalArgumentException if the pack has no loop of the id
     */
    public void feedLoop(@NotNull String name, int x, int y) {
        float gain = this.findGain(x, y, true) * SoundMix.LOOP_GAIN;

        if (gain <= SoundMix.SILENT_GAIN) {
            return;
        }

        FedLoop fed = this.loops.get(name);

        if (fed == null) {
            fed = new FedLoop(this.sounds.createLoop(name));

            this.loops.put(name, fed);
        }

        fed.fed = Math.max(fed.fed, gain);
    }

    /**
     * Starts the sounds asked for since the last update and moves each loop towards the gain its places fed.
     *
     * @param milliseconds the time since the last update
     * @param audible      whether the world is heard; while it is not, the sounds asked for are dropped and the loops fade out
     * @throws IllegalStateException if a device operation fails
     */
    public void update(long milliseconds, boolean audible) {
        this.time += milliseconds;

        for (Map.Entry<String, Request> entry : this.requests.entrySet()) {
            String name = entry.getKey();
            Request request = entry.getValue();
            Long lastStart = this.lastStarts.get(name);
            List<PlayingSound> playing = this.voices.computeIfAbsent(name, key -> new ArrayList<>());

            playing.removeIf(voice -> !voice.isPlaying());

            if (!audible || playing.size() >= request.kind.getVoices() ||
                lastStart != null && this.time - lastStart < request.kind.getInterval()) {
                continue;
            }

            PlayingSound started = this.sounds.playWorld(name, request.seed, request.kind.getPriority(), request.gain, request.pan);

            if (started != null) {
                this.lastStarts.put(name, this.time);
                playing.add(started);
            }
        }

        this.requests.clear();

        float step = (float) milliseconds / SoundMix.LOOP_FADE_MILLISECONDS;

        for (FedLoop fed : this.loops.values()) {
            float target = audible ? fed.fed : 0;

            fed.gain = fed.gain < target ? Math.min(target, fed.gain + step) : Math.max(target, fed.gain - step);
            fed.fed  = 0;

            fed.loop.setGain(fed.gain);
        }
    }

    /**
     * Disposes resources: stops and releases the loops and drops the sounds asked for.
     */
    @Override
    public void close() {
        for (FedLoop fed : this.loops.values()) {
            IgnoreException.execute(
                    fed.loop::close
            );
        }

        this.loops.clear();
        this.voices.clear();
        this.requests.clear();
    }
}
