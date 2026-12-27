package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.List;

/**
 * Declares the properties the game's HUD reads of a kind of content types: the shown name, the picture, the key and the slot of the command
 * button and the line of its tooltip. The unit types ({@link #UNIT}), the order types ({@link #ORDER}), the techs ({@link #TECH}) and the
 * upgrades ({@link #UPGRADE}) each have their own properties of the same names; the order types also have the text of a running order
 * ({@link #TEXT}) and the order whose button lights while it runs ({@link #LIGHTS}), the unit types a help line ({@link #HELP}) and the
 * place of their button on the command card of what makes them ({@link #PAGE}, {@link #PAGE_SLOT}).
 */
public final class HudProperties {
    /**
     * The HUD properties of the unit types ({@link UnitType#KIND}).
     */
    public static final @NotNull HudProperties UNIT = new HudProperties();
    /**
     * The HUD properties of the order types ({@link OrderType#KIND}).
     */
    public static final @NotNull HudProperties ORDER = new HudProperties();
    /**
     * The HUD properties of the techs ({@link TechType#KIND}).
     */
    public static final @NotNull HudProperties TECH = new HudProperties();
    /**
     * The HUD properties of the upgrades ({@link UpgradeType#KIND}).
     */
    public static final @NotNull HudProperties UPGRADE = new HudProperties();

    /**
     * The slot value of a type whose button has no slot of its own.
     */
    public static final int NO_SLOT = 0;
    /**
     * The first slot of a command card, at its top left.
     */
    public static final int FIRST_SLOT = 1;
    /**
     * The last slot of a command card, at its bottom right.
     */
    public static final int LAST_SLOT = 9;

    /**
     * The text the selection panel shows while a unit runs the order, a constant of the order types; empty by default, an order without text.
     */
    public static final @NotNull ConstantProperty<String> TEXT = new ConstantProperty<>("text", "", HudProperties::readText);
    /**
     * The order whose command button lights on the card while a unit runs the order, a reference of the order types; {@code null} by
     * default, the button of the order itself.
     */
    public static final @NotNull ReferenceProperty<OrderType> LIGHTS = new ReferenceProperty<>("lights", OrderType.KIND);

    /**
     * The line the selection panel shows under a single selected unit of the type, a constant of the unit types; empty by default, a type
     * without help line.
     */
    public static final @NotNull ConstantProperty<String> HELP = new ConstantProperty<>("help", "", HudProperties::readText);
    /**
     * Whether the button that makes a unit type stands on the page of what makes it instead of its command card; {@code false} by default.
     * What a worker builds stands on its page either way.
     */
    public static final @NotNull BooleanProperty PAGE = new BooleanProperty("page", false);
    /**
     * The slot of the button that opens the page of a unit type that makes others, a constant of the unit types, {@value #FIRST_SLOT} to
     * {@value #LAST_SLOT}; {@value #NO_SLOT} by default, the slot the command card gives the page of a unit.
     */
    public static final @NotNull ConstantProperty<Integer> PAGE_SLOT = new ConstantProperty<>("pageSlot", NO_SLOT, HudProperties::readSlot);
    /**
     * Whether the button that makes a unit type stands on the second page of what a worker builds, the advanced page; {@code false} by
     * default.
     */
    public static final @NotNull BooleanProperty ADVANCED = new BooleanProperty("advanced", false);

    /**
     * Finds the HUD properties of the kind of a content type.
     *
     * @param type the content type
     * @return the properties, or {@code null} for a type of a kind without HUD properties
     */
    public static @Nullable HudProperties find(@NotNull ContentType type) {
        if (type instanceof UnitType) {
            return UNIT;
        }

        if (type instanceof OrderType) {
            return ORDER;
        }

        if (type instanceof TechType) {
            return TECH;
        }

        return type instanceof UpgradeType ? UPGRADE : null;
    }

    private static @NotNull String readText(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        return JsonObjectReader.toText(value, location);
    }

    private static @NotNull String readIcon(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        String name = JsonObjectReader.toText(value, location);

        try {
            ResourceKey.of(name);
        } catch (IllegalArgumentException exception) {
            throw Exceptions.newIOException(exception, "{0}: invalid picture id {1}.", location, name);
        }

        return name;
    }

    private static @NotNull String readHotkey(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        String key = JsonObjectReader.toText(value, location);

        if (key.codePointCount(0, key.length()) != 1 || !Character.isLetterOrDigit(key.codePointAt(0))) {
            throw Exceptions.newIOException("{0}: invalid hotkey {1}.", location, key);
        }

        return key;
    }

    private static @NotNull Integer readSlot(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        int slot = JsonObjectReader.toInt(value, location);

        if (slot < FIRST_SLOT || slot > LAST_SLOT) {
            throw Exceptions.newIOException("{0}: invalid command card slot {1}.", location, slot);
        }

        return slot;
    }


    private final @NotNull ConstantProperty<String> name;
    private final @NotNull ConstantProperty<String> icon;
    private final @NotNull ConstantProperty<String> hotkey;

    private final @NotNull ConstantProperty<Integer> slot;
    private final @NotNull ConstantProperty<String> tip;

    private HudProperties() {
        this.name   = new ConstantProperty<>("name", "", HudProperties::readText);
        this.icon   = new ConstantProperty<>("icon", "", HudProperties::readIcon);
        this.hotkey = new ConstantProperty<>("hotkey", "", HudProperties::readHotkey);

        this.slot = new ConstantProperty<>("slot", NO_SLOT, HudProperties::readSlot);
        this.tip  = new ConstantProperty<>("tip", "", HudProperties::readText);
    }

    /**
     * @return the shown name of a type, a constant; empty by default, a type shown by the name of its content id
     */
    public @NotNull ConstantProperty<String> getName() {
        return this.name;
    }

    /**
     * @return the resource id of the picture that shows a type on the HUD, a constant; empty by default, a type without picture
     */
    public @NotNull ConstantProperty<String> getIcon() {
        return this.icon;
    }

    /**
     * @return the character of the key of the command button of a type, a constant; empty by default, a button without key
     */
    public @NotNull ConstantProperty<String> getHotkey() {
        return this.hotkey;
    }

    /**
     * Returns the slot of the command button of a type on its command card or page, a constant, {@value #FIRST_SLOT} to {@value #LAST_SLOT};
     * {@value #NO_SLOT} by default, a button without slot of its own.
     *
     * @return the slot of the command button
     */
    public @NotNull ConstantProperty<Integer> getSlot() {
        return this.slot;
    }

    /**
     * @return the short line the tooltip of the command button of a type shows, a constant; empty by default, a tooltip without line
     */
    public @NotNull ConstantProperty<String> getTip() {
        return this.tip;
    }

    /**
     * @return the properties in registration order
     */
    public @NotNull List<@NotNull TypeProperty<?>> getProperties() {
        return List.of(this.name, this.icon, this.hotkey, this.slot, this.tip);
    }
}
