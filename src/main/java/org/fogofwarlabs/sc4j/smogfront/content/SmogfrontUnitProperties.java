package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.TechType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.type.VisualType;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.turret.TurretMount;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Declares the properties the game adds to the unit types ({@link UnitType#KIND}) beside the HUD properties ({@link HudProperties}), and lists
 * every property of the unit types the game registers, in the order of {@link #getProperties()}.
 */
public final class SmogfrontUnitProperties {
    /**
     * The tech a player needs before a unit of the type is trained or built; none by default.
     */
    public static final @NotNull ReferenceProperty<TechType> REQUIRED_TECH = new ReferenceProperty<>("requiresTech", TechType.KIND);

    /**
     * The animation kinds the unit type plays in place of engine animation kinds, a constant: an object from the name of an engine kind, such
     * as {@code idle}, to the name of the played kind in the namespace of the unit type; empty by default.
     */
    public static final @NotNull ConstantProperty<Map<String, String>> ANIMATIONS = new ConstantProperty<>("animations", Map.of(),
                                                                                                           SmogfrontUnitProperties::readAnimations);
    /**
     * The time after a shot during which a unit of the type plays its attack animation, in ticks; {@code 0} by default, a unit that plays it
     * for as long as it attacks.
     */
    public static final @NotNull IntProperty ATTACK_TIME = new IntProperty("attackTime");
    /**
     * The visual of the weapon module that is drawn over a unit of the type; none by default.
     */
    public static final @NotNull ReferenceProperty<VisualType> MODULE = new ReferenceProperty<>("module", VisualType.KIND);
    /**
     * The resource id of the sprite sheet of the effect that plays where a unit of the type dies, a constant; empty by default, a death
     * without effect.
     */
    public static final @NotNull ConstantProperty<String> DEATH_EFFECT = new ConstantProperty<>("deathEffect", "",
                                                                                                SmogfrontUnitProperties::readSheet);
    /**
     * Whether a unit of the type falls down as a building when it dies: it bursts over its collision box in the look of its faction, throws
     * debris and leaves smoke and a scorch mark; {@code false} by default.
     */
    public static final @NotNull BooleanProperty DEATH_BURST = new BooleanProperty("deathBurst", false);
    /**
     * The turret of the unit type ({@link TurretMount#read}), a constant; {@link TurretMount#NONE} by default, a unit that turns its hull to
     * its target.
     */
    public static final @NotNull ConstantProperty<TurretMount> TURRET = new ConstantProperty<>("turret", TurretMount.NONE, TurretMount::read);
    /**
     * The radius in world units of the ring that marks a selected unit of the type about its place, for a round body such as a round
     * building; {@code 0} by default: a structure is marked by the outline of its bounds, any other unit by a ring as wide as its bounds.
     */
    public static final @NotNull IntProperty RING = new IntProperty("ring");

    private static final @NotNull List<@NotNull TypeProperty<?>> PROPERTIES = List.of(
            HudProperties.UNIT.getName(), HudProperties.UNIT.getIcon(), HudProperties.UNIT.getHotkey(), HudProperties.UNIT.getSlot(),
            HudProperties.UNIT.getTip(), HudProperties.HELP, HudProperties.PAGE, HudProperties.PAGE_SLOT, HudProperties.ADVANCED,
            REQUIRED_TECH, ANIMATIONS, ATTACK_TIME, MODULE, DEATH_EFFECT, DEATH_BURST, TURRET, RING
    );

    /**
     * @return the properties the game adds to the unit types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getProperties() {
        return PROPERTIES;
    }

    /**
     * Reads the resource id of a sprite sheet from a data file.
     *
     * @param value    the parsed JSON value
     * @param location the location of the value, for diagnostics
     * @param context  resolves content ids; not used
     * @return the resource id
     * @throws IOException if the value is no resource id
     */
    public static @NotNull String readSheet(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        String name = JsonObjectReader.toText(value, location);

        try {
            ResourceKey.of(name);
        } catch (IllegalArgumentException exception) {
            throw Exceptions.newIOException(exception, "{0}: invalid sprite sheet id {1}.", location, name);
        }

        return name;
    }

    private static @NotNull Map<String, String> readAnimations(@NotNull Object value, @NotNull String location,
                                                               @NotNull PropertyReadContext context) throws IOException {
        JsonObjectReader object = JsonObjectReader.of(value, location);
        Map<String, String> kinds = new LinkedHashMap<>();

        for (Object name : object.getNames()) {
            kinds.put(name.toString(), object.getText(name.toString()));
        }

        return Map.copyOf(kinds);
    }

    private SmogfrontUnitProperties() {
    }
}
