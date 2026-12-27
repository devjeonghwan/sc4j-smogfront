package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.event.EventType;
import org.fogofwarlabs.sc4j.engine.event.PostEvent;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Announces that the triggers of a custom map present something to a player ({@link TriggerPresentation}): a message, a sound, a minimap
 * ping, a camera move, a transmission, an effect, a mark on the ground, a selection of units, or a change of the objectives, the leaderboard
 * or the countdown, which the client reads from the presentation's state.
 */
public final class TriggerPresentedEvent extends PostEvent {
    /**
     * The event type.
     */
    public static final @NotNull EventType<TriggerPresentedEvent> TYPE = EventType.post("smogfront.trigger-presented", TriggerPresentedEvent.class,
                                                                                        TriggerPresentedEvent::new, TriggerPresentedEvent::copy);

    /**
     * Tells what is presented.
     */
    public enum Kind {
        /**
         * A text message in the message panel.
         */
        MESSAGE,
        /**
         * A sound.
         */
        SOUND,
        /**
         * A ping on the minimap at a position.
         */
        PING,
        /**
         * The camera centred on a position.
         */
        CAMERA,
        /**
         * A transmission: a picture and a name with a text and a sound for a time.
         */
        TRANSMISSION,
        /**
         * An effect at a position, with a sound.
         */
        EFFECT,
        /**
         * A mark on the ground of an area for a time.
         */
        MARK,
        /**
         * Units of the player that become the player's selection.
         */
        SELECTION,
        /**
         * The objectives changed.
         */
        OBJECTIVES,
        /**
         * The leaderboard changed.
         */
        LEADERBOARD,
        /**
         * The countdown changed.
         */
        COUNTDOWN
    }

    private static void copy(@NotNull TriggerPresentedEvent source, @NotNull TriggerPresentedEvent target) {
        target.set(source.getKind(), source.player, source.text, source.portrait, source.sound);
        target.setPosition(source.x, source.y);
        target.setDuration(source.duration);
        target.setSpeaker(source.speaker, source.picture);
        target.setEffect(source.effect);
        target.setMark(source.mark, source.markOwner);
        target.setSize(source.width, source.height);
        target.setUnits(source.units);
    }


    private @Nullable Kind kind;
    private @Nullable Player player;

    private @Nullable MapText text;
    private @Nullable UnitType portrait;
    private @Nullable ResourceKey picture;
    private @Nullable MapText speaker;
    private @Nullable SoundType sound;
    private @Nullable TriggerEffect effect;
    private @Nullable GroundMark mark;
    private @Nullable Player markOwner;
    private @NotNull List<@NotNull Unit> units;

    private int x;
    private int y;
    private int width;
    private int height;
    private int duration;

    private TriggerPresentedEvent() {
        this.kind   = null;
        this.player = null;

        this.text      = null;
        this.portrait  = null;
        this.picture   = null;
        this.speaker   = null;
        this.sound     = null;
        this.effect    = null;
        this.mark      = null;
        this.markOwner = null;
        this.units     = List.of();

        this.x        = 0;
        this.y        = 0;
        this.width    = 0;
        this.height   = 0;
        this.duration = 0;
    }

    /**
     * @return what is presented
     * @throws IllegalStateException if the event is not filled
     */
    public @NotNull Kind getKind() {
        Kind filled = this.kind;

        if (filled == null) {
            throw Exceptions.newIllegalStateException("The event {0} is not filled.", TYPE);
        }

        return filled;
    }

    /**
     * @return the player it is presented to, or {@code null} for every player
     */
    public @Nullable Player getPlayer() {
        return this.player;
    }

    /**
     * @return the text of a message or transmission, or {@code null} for none
     */
    public @Nullable MapText getText() {
        return this.text;
    }

    /**
     * @return the unit type whose picture a transmission shows, or {@code null} for none
     */
    public @Nullable UnitType getPortrait() {
        return this.portrait;
    }

    /**
     * @return the picture of the pack a transmission shows instead of a unit type, or {@code null} for none
     */
    public @Nullable ResourceKey getPicture() {
        return this.picture;
    }

    /**
     * @return the name of who speaks in a transmission, or {@code null} for none
     */
    public @Nullable MapText getSpeaker() {
        return this.speaker;
    }

    /**
     * @return the sound to play, or {@code null} for none
     */
    public @Nullable SoundType getSound() {
        return this.sound;
    }

    /**
     * @return the effect, or {@code null} for other kinds
     */
    public @Nullable TriggerEffect getEffect() {
        return this.effect;
    }

    /**
     * @return the mark on the ground, or {@code null} for other kinds
     */
    public @Nullable GroundMark getMark() {
        return this.mark;
    }

    /**
     * @return the player the marked area belongs to, or {@code null} for none
     */
    public @Nullable Player getMarkOwner() {
        return this.markOwner;
    }

    /**
     * @return the units of a selection, empty for other kinds
     */
    public @NotNull List<@NotNull Unit> getUnits() {
        return this.units;
    }

    /**
     * @return the x position of a ping, camera move or effect, or of the centre of a mark, in world units
     */
    public int getX() {
        return this.x;
    }

    /**
     * @return the y position of a ping, camera move or effect, or of the centre of a mark, in world units
     */
    public int getY() {
        return this.y;
    }

    /**
     * @return the width of the area of an effect or a mark in world units, {@code 0} for other kinds
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * @return the height of the area of an effect or a mark in world units, {@code 0} for other kinds
     */
    public int getHeight() {
        return this.height;
    }

    /**
     * @return the time a transmission or a mark shows in ticks, {@code 0} for other kinds
     */
    public int getDuration() {
        return this.duration;
    }

    /**
     * Fills the event, with no position, no duration, no speaker, no effect, no mark and no units.
     *
     * @param kind     what is presented
     * @param player   the player it is presented to, or {@code null} for every player
     * @param text     the text of a message or transmission, or {@code null} for none
     * @param portrait the unit type whose picture a transmission shows, or {@code null} for none
     * @param sound    the sound to play, or {@code null} for none
     */
    public void set(@NotNull Kind kind, @Nullable Player player, @Nullable MapText text, @Nullable UnitType portrait, @Nullable SoundType sound) {
        this.checkFilling();

        this.kind   = kind;
        this.player = player;

        this.text     = text;
        this.portrait = portrait;
        this.picture  = null;
        this.speaker  = null;
        this.sound    = sound;
        this.effect   = null;
        this.mark     = null;
        this.units    = List.of();

        this.x        = 0;
        this.y        = 0;
        this.width    = 0;
        this.height   = 0;
        this.duration = 0;
    }

    /**
     * Sets the position of a ping, a camera move or the centre of an effect or a mark.
     *
     * @param x the x position in world units
     * @param y the y position in world units
     */
    public void setPosition(int x, int y) {
        this.checkFilling();

        this.x = x;
        this.y = y;
    }

    /**
     * Sets the time a transmission or a mark shows.
     *
     * @param duration the time in ticks
     */
    public void setDuration(int duration) {
        this.checkFilling();

        this.duration = duration;
    }

    /**
     * Sets who speaks in a transmission.
     *
     * @param speaker the name, or {@code null} for none
     * @param picture the picture of the pack, or {@code null} for the picture of the unit type
     */
    public void setSpeaker(@Nullable MapText speaker, @Nullable ResourceKey picture) {
        this.checkFilling();

        this.speaker = speaker;
        this.picture = picture;
    }

    /**
     * Sets the effect.
     *
     * @param effect the effect, or {@code null} for none
     */
    public void setEffect(@Nullable TriggerEffect effect) {
        this.checkFilling();

        this.effect = effect;
    }

    /**
     * Sets the mark on the ground.
     *
     * @param mark  the mark, or {@code null} for none
     * @param owner the player the marked area belongs to, or {@code null} for none
     */
    public void setMark(@Nullable GroundMark mark, @Nullable Player owner) {
        this.checkFilling();

        this.mark      = mark;
        this.markOwner = owner;
    }

    /**
     * Sets the size of the area of an effect or a mark, whose centre is the position.
     *
     * @param width  the width in world units
     * @param height the height in world units
     */
    public void setSize(int width, int height) {
        this.checkFilling();

        this.width  = width;
        this.height = height;
    }

    /**
     * Sets the units of a selection.
     *
     * @param units the units
     */
    public void setUnits(@NotNull List<@NotNull Unit> units) {
        this.checkFilling();

        this.units = List.copyOf(units);
    }

    /**
     * @param other the object to compare with
     * @return {@code true} if the other object is an event of the same values, {@code false} otherwise
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof TriggerPresentedEvent event && event.kind == this.kind && event.player == this.player &&
               event.text == this.text && event.portrait == this.portrait && Objects.equals(event.picture, this.picture) &&
               event.speaker == this.speaker && event.sound == this.sound && event.effect == this.effect &&
               event.mark == this.mark && event.units.equals(this.units) && event.x == this.x && event.y == this.y &&
               event.width == this.width && event.height == this.height && event.duration == this.duration;
    }

    /**
     * @return the hash of the values of the event
     */
    @Override
    public int hashCode() {
        int hash = Objects.hashCode(this.kind);

        hash = combineHash(hash, this.player);
        hash = combineHash(hash, this.text);
        hash = combineHash(hash, this.portrait);
        hash = combineHash(hash, this.picture);
        hash = combineHash(hash, this.speaker);
        hash = combineHash(hash, this.sound);
        hash = combineHash(hash, this.effect);
        hash = combineHash(hash, this.mark);
        hash = combineHash(hash, this.units);
        hash = combineHash(hash, this.x);
        hash = combineHash(hash, this.y);
        hash = combineHash(hash, this.width);
        hash = combineHash(hash, this.height);
        hash = combineHash(hash, this.duration);

        return hash;
    }
}
