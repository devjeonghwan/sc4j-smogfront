package org.fogofwarlabs.sc4j.smogfront.computer.kit;

import org.fogofwarlabs.sc4j.engine.content.definition.MotionProperties;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.definition.WeaponProperties;
import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.production.Transformation;
import org.fogofwarlabs.sc4j.engine.rules.combat.TargetFilter;
import org.fogofwarlabs.sc4j.engine.rules.combat.WeaponMount;
import org.fogofwarlabs.sc4j.smogfront.air.AirProperties;
import org.fogofwarlabs.sc4j.smogfront.caligo.CaligoProperties;
import org.fogofwarlabs.sc4j.smogfront.content.DeviceProperties;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.fogofwarlabs.sc4j.smogfront.content.WorkProperties;
import org.fogofwarlabs.sc4j.smogfront.mode.ModeKind;
import org.fogofwarlabs.sc4j.smogfront.mode.ModeProperties;
import org.fogofwarlabs.sc4j.smogfront.mode.ModeUtils;
import org.fogofwarlabs.sc4j.smogfront.transport.TransportProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Reads what the unit types of a game are from their properties: which types are modes of one unit, which are structures, mobile, airborne or
 * armed and against which layer, what they cost, which orders switch them into which kind of mode or raise them, which keep a band, carry
 * units or use abilities. No unit type is known by name.
 * <p>
 * The types that transformations join form a family. The main type of a family is the form a player counts: the structure of a vehicle that
 * turns into one, else the type a worker builds or a producer trains.
 */
public final class UnitCatalog {
    /**
     * The longest weapon range of a unit that fights in contact, in world units.
     */
    private static final int CONTACT_RANGE = 64;

    private final @NotNull TypeRegistry<UnitType> registry;
    private final @NotNull TypeTable<UnitType> table;
    private final @NotNull List<@NotNull UnitType> types;

    private final @Nullable UnitType @NotNull [] mainTypes;
    private final @Nullable UnitType @NotNull [] sources;
    private final @Nullable UnitType @NotNull [] deployTargets;

    private final boolean @NotNull [] structures;
    private final boolean @NotNull [] mobiles;
    private final boolean @NotNull [] armed;
    private final boolean @NotNull [] fighters;

    private final boolean @NotNull [] airborne;
    private final boolean @NotNull [] groundHitters;
    private final boolean @NotNull [] airHitters;
    private final boolean @NotNull [] carriers;
    private final boolean @NotNull [] casters;
    private final boolean @NotNull [] raiseTargets;
    private final boolean @NotNull [] modules;

    private final int @NotNull [] alloyCosts;
    private final int @NotNull [] condensateCosts;
    private final int @NotNull [] ranges;
    private final int @NotNull [] speeds;
    private final int @NotNull [] familyRanges;

    private final @Nullable OrderType @NotNull [] fortifyOrders;
    private final @Nullable OrderType @NotNull [] releaseOrders;
    private final @Nullable OrderType @NotNull [] standOrders;
    private final @Nullable OrderType @NotNull [] leaveOrders;
    private final @Nullable OrderType @NotNull [] deployOrders;
    private final @Nullable OrderType @NotNull [] packOrders;
    private final @Nullable OrderType @NotNull [] raiseOrders;

    private final @Nullable StanceKind @NotNull [] stanceKinds;

    private final int cellWidth;
    private final int cellHeight;

    /**
     * Creates a {@link UnitCatalog} instance of the unit types of a game.
     *
     * @param content the content of the mod
     * @param game    the game
     */
    public UnitCatalog(@NotNull SmogfrontContent content, @NotNull Game game) {
        this.registry = game.getContentDefinition().getTypes(UnitType.KIND);
        this.table    = game.getContent().getTable(UnitType.KIND);
        this.types    = this.registry.getTypes();

        int count = this.types.size();

        this.mainTypes     = new UnitType[count];
        this.sources       = new UnitType[count];
        this.deployTargets = new UnitType[count];

        this.structures = new boolean[count];
        this.mobiles    = new boolean[count];
        this.armed      = new boolean[count];
        this.fighters   = new boolean[count];

        this.airborne      = new boolean[count];
        this.groundHitters = new boolean[count];
        this.airHitters    = new boolean[count];
        this.carriers      = new boolean[count];
        this.casters       = new boolean[count];
        this.raiseTargets  = new boolean[count];
        this.modules       = new boolean[count];

        this.alloyCosts      = new int[count];
        this.condensateCosts = new int[count];
        this.ranges          = new int[count];
        this.speeds          = new int[count];
        this.familyRanges    = new int[count];

        this.fortifyOrders = new OrderType[count];
        this.releaseOrders = new OrderType[count];
        this.standOrders   = new OrderType[count];
        this.leaveOrders   = new OrderType[count];
        this.deployOrders  = new OrderType[count];
        this.packOrders    = new OrderType[count];
        this.raiseOrders   = new OrderType[count];

        this.stanceKinds = new StanceKind[count];

        this.cellWidth  = game.getTerrain().getTileGrid().getCellWidth();
        this.cellHeight = game.getTerrain().getTileGrid().getCellHeight();

        this.readProperties(content, game);
        this.readSources(game);
        this.readTransformations();
        this.readFamilies();
    }

    /**
     * @return the unit types of the game, in index order
     */
    public @NotNull List<@NotNull UnitType> getTypes() {
        return this.types;
    }

    /**
     * @return the property table of the unit types
     */
    public @NotNull TypeTable<UnitType> getTable() {
        return this.table;
    }

    /**
     * @return the width of a cell of the site grid in world units
     */
    public int getCellWidth() {
        return this.cellWidth;
    }

    /**
     * @return the height of a cell of the site grid in world units
     */
    public int getCellHeight() {
        return this.cellHeight;
    }


    /**
     * Returns the index of a unit type.
     *
     * @param type the unit type
     * @return the index
     */
    public int indexOf(@NotNull UnitType type) {
        return this.registry.indexOf(type);
    }

    /**
     * Returns the main type of the family of a unit type.
     *
     * @param type the unit type
     * @return the main type, the type itself for a type without modes
     */
    public @NotNull UnitType getMainType(@NotNull UnitType type) {
        UnitType main = this.mainTypes[this.registry.indexOf(type)];

        return main != null ? main : type;
    }

    /**
     * Finds the unit type that builds or trains a unit type.
     *
     * @param type the unit type
     * @return the first unit type that offers it, or {@code null} if none does
     */
    public @Nullable UnitType findSource(@NotNull UnitType type) {
        return this.sources[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type is a structure, {@code false} otherwise
     */
    public boolean isStructure(@NotNull UnitType type) {
        return this.structures[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type moves, {@code false} otherwise
     */
    public boolean isMobile(@NotNull UnitType type) {
        return this.mobiles[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type has a weapon, {@code false} otherwise
     */
    public boolean isArmed(@NotNull UnitType type) {
        return this.armed[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return {@code true} if a type of the family has a weapon, {@code false} otherwise
     */
    public boolean isFighter(@NotNull UnitType type) {
        return this.fighters[this.registry.indexOf(this.getMainType(type))];
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type repairs, {@code false} otherwise
     */
    public boolean isRepairer(@NotNull UnitType type) {
        return this.table.get(WorkProperties.REPAIR_RATE, type) > 0;
    }

    /**
     * @param type the unit type
     * @return {@code true} if units swap their modules at a unit of the type, {@code false} otherwise
     */
    public boolean isSwapStation(@NotNull UnitType type) {
        return this.table.get(WorkProperties.SWAP_STATION, type);
    }

    /**
     * @param type the unit type
     * @return {@code true} if a unit of the type is another module of a unit and no mode a unit trains in, {@code false} otherwise
     */
    public boolean isModule(@NotNull UnitType type) {
        return this.modules[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the sight range of the type, in world units
     */
    public int getSight(@NotNull UnitType type) {
        return this.table.get(UnitProperties.SIGHT_RANGE, type);
    }

    /**
     * @param type the unit type
     * @return the armor of the type
     */
    public int getArmor(@NotNull UnitType type) {
        return this.table.get(UnitProperties.ARMOR, type);
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type is a worker, {@code false} otherwise
     */
    public boolean isWorker(@NotNull UnitType type) {
        return this.table.has(UnitProperties.TAGS, type, UnitTag.WORKER);
    }

    /**
     * @param type the unit type
     * @return {@code true} if the type fights in contact, {@code false} otherwise
     */
    public boolean isContactFighter(@NotNull UnitType type) {
        int index = this.registry.indexOf(type);

        return this.armed[index] && this.ranges[index] <= CONTACT_RANGE;
    }

    /**
     * @param type the unit type
     * @return the alloy the type costs
     */
    public int getAlloyCost(@NotNull UnitType type) {
        return this.alloyCosts[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the condensate the type costs
     */
    public int getCondensateCost(@NotNull UnitType type) {
        return this.condensateCosts[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the value of a unit of the type: the resources it costs
     */
    public int getValue(@NotNull UnitType type) {
        int index = this.registry.indexOf(type);

        return this.alloyCosts[index] + this.condensateCosts[index];
    }

    /**
     * @param type the unit type
     * @return the longest range of the type's weapons in world units, {@code 0} without weapon
     */
    public int getRange(@NotNull UnitType type) {
        return this.ranges[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the longest range of the weapons of the types of the family in world units, {@code 0} without weapon
     */
    public int getFamilyRange(@NotNull UnitType type) {
        return this.familyRanges[this.registry.indexOf(this.getMainType(type))];
    }

    /**
     * @param type the unit type
     * @return the top speed of the type, {@code 0} for a type that does not move
     */
    public int getSpeed(@NotNull UnitType type) {
        return this.speeds[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that switches the structure into its armored mode, or {@code null} without one
     */
    public @Nullable OrderType findFortifyOrder(@NotNull UnitType type) {
        return this.fortifyOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that switches the structure back from its armored mode, or {@code null} without one
     */
    public @Nullable OrderType findReleaseOrder(@NotNull UnitType type) {
        return this.releaseOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that switches the mobile unit into the mode in which it stands, or {@code null} without one
     */
    public @Nullable OrderType findStandOrder(@NotNull UnitType type) {
        return this.standOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that switches the standing unit back into its mobile mode, or {@code null} without one
     */
    public @Nullable OrderType findLeaveOrder(@NotNull UnitType type) {
        return this.leaveOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that turns the vehicle into its structure, or {@code null} without one
     */
    public @Nullable OrderType findDeployOrder(@NotNull UnitType type) {
        return this.deployOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return the order that turns the structure into its vehicle, or {@code null} without one
     */
    public @Nullable OrderType findPackOrder(@NotNull UnitType type) {
        return this.packOrders[this.registry.indexOf(type)];
    }

    /**
     * @param type the unit type
     * @return what the unit gains from the mode in which it stands, or {@code null} for a type without such a mode
     */
    public @Nullable StanceKind findStanceKind(@NotNull UnitType type) {
        return this.stanceKinds[this.registry.indexOf(type)];
    }

    /**
     * Checks whether a unit type flies.
     *
     * @param type the unit type
     * @return {@code true} if the type moves on the air layer, {@code false} otherwise
     */
    public boolean isAirborne(@NotNull UnitType type) {
        return this.airborne[this.registry.indexOf(type)];
    }

    /**
     * Checks whether a unit type has a weapon that hits ground units.
     *
     * @param type the unit type
     * @return {@code true} if a weapon of the type hits the ground layer, {@code false} otherwise
     */
    public boolean hitsGround(@NotNull UnitType type) {
        return this.groundHitters[this.registry.indexOf(type)];
    }

    /**
     * Checks whether a unit type has a weapon that hits air units.
     *
     * @param type the unit type
     * @return {@code true} if a weapon of the type hits the air layer, {@code false} otherwise
     */
    public boolean hitsAir(@NotNull UnitType type) {
        return this.airHitters[this.registry.indexOf(type)];
    }

    /**
     * Checks whether a unit type carries units or lifts wrecks.
     *
     * @param type the unit type
     * @return {@code true} if the type has a cargo capacity or lifts wrecks, {@code false} otherwise
     */
    public boolean isCarrier(@NotNull UnitType type) {
        return this.carriers[this.registry.indexOf(type)];
    }

    /**
     * Checks whether a unit type has abilities.
     *
     * @param type the unit type
     * @return {@code true} if the type lists an ability, {@code false} otherwise
     */
    public boolean isCaster(@NotNull UnitType type) {
        return this.casters[this.registry.indexOf(type)];
    }

    /**
     * Finds the order that raises a structure to its next level.
     *
     * @param type the unit type of the structure
     * @return the order, or {@code null} for a type that cannot be raised
     */
    public @Nullable OrderType findRaiseOrder(@NotNull UnitType type) {
        return this.raiseOrders[this.registry.indexOf(type)];
    }

    /**
     * Finds the unit type of the band a camp keeps.
     *
     * @param type the unit type of the camp
     * @return the unit type of the members, or {@code null} for a type that keeps no band
     */
    public @Nullable UnitType findBand(@NotNull UnitType type) {
        return this.table.get(CaligoProperties.BAND, type);
    }

    /**
     * Returns the number of members a camp keeps.
     *
     * @param type the unit type of the camp
     * @return the band size, {@code 0} for a type that keeps no band
     */
    public int getBandSize(@NotNull UnitType type) {
        return this.table.get(CaligoProperties.BAND_SIZE, type);
    }


    private void readProperties(@NotNull SmogfrontContent content, @NotNull Game game) {
        TypeTable<WeaponType> weapons = game.getContent().getTable(WeaponType.KIND);
        TypeTable<MotionProfile> motions = game.getContent().getTable(MotionProfile.KIND);

        for (int index = 0; index < this.types.size(); index++) {
            UnitType type = this.types.get(index);
            MotionProfile motion = this.table.get(UnitProperties.MOTION_PROFILE, type);
            List<WeaponMount> mounts = this.table.get(UnitProperties.WEAPONS, type);
            List<OrderType> abilities = game.getContentDefinition().getDefinition(type).get(UnitProperties.ABILITIES);
            OrderType modeOrder = this.table.get(ModeProperties.MODE_ORDER, type);
            ModeKind kind = modeOrder != null ? ModeUtils.getKind(game, modeOrder) : ModeKind.NONE;

            this.structures[index] = this.table.has(UnitProperties.TAGS, type, UnitTag.STRUCTURE);
            this.mobiles[index]    = motion != null;
            this.armed[index]      = !mounts.isEmpty();

            this.airborne[index]     = AirProperties.isAirborne(this.table, type);
            this.carriers[index]     = this.table.get(UnitProperties.CARGO_CAPACITY, type) > 0 ||
                                       this.table.get(TransportProperties.LIFTS_WRECKS, type);
            this.casters[index]      = abilities != null && !abilities.isEmpty();
            this.raiseTargets[index] = kind == ModeKind.RAISE;
            this.modules[index]      = kind == ModeKind.MODULE;

            this.alloyCosts[index]      = this.table.get(UnitProperties.COST, type, content.getAlloy());
            this.condensateCosts[index] = this.table.get(UnitProperties.COST, type, content.getCondensate());
            this.speeds[index]          = motion != null ? motions.get(MotionProperties.TOP_SPEED, motion) : 0;

            for (int mount = 0; mount < mounts.size(); mount++) {
                WeaponType weapon = mounts.get(mount).getWeapon();
                TargetFilter targets = weapons.get(WeaponProperties.TARGETS, weapon);

                this.ranges[index] = Math.max(this.ranges[index], weapons.get(WeaponProperties.MAXIMUM_RANGE, weapon));

                this.groundHitters[index] |= targets.getLayers().isEmpty() || targets.getLayers().contains(MovementLayer.GROUND);
                this.airHitters[index] |= targets.getLayers().contains(MovementLayer.AIR);
            }
        }
    }

    private void readSources(@NotNull Game game) {
        for (int index = 0; index < this.types.size(); index++) {
            UnitType type = this.types.get(index);

            this.readSources(type, game.getContentDefinition().getDefinition(type).get(UnitProperties.BUILDS));
            this.readSources(type, game.getContentDefinition().getDefinition(type).get(UnitProperties.TRAINS));
        }
    }

    private void readSources(@NotNull UnitType source, @Nullable List<@NotNull UnitType> offers) {
        if (offers == null) {
            return;
        }

        for (int offer = 0; offer < offers.size(); offer++) {
            int index = this.registry.indexOf(offers.get(offer));

            if (this.sources[index] == null) {
                this.sources[index] = source;
            }
        }
    }

    private void readTransformations() {
        for (int index = 0; index < this.types.size(); index++) {
            UnitType type = this.types.get(index);
            List<Transformation> transformations = this.table.get(UnitProperties.TRANSFORMATIONS, type);

            for (int entry = 0; entry < transformations.size(); entry++) {
                this.readTransformation(index, transformations.get(entry).getTarget());
            }
        }
    }

    private void readTransformation(int index, @NotNull UnitType target) {
        UnitType type = this.types.get(index);
        OrderType order = this.table.get(ModeProperties.MODE_ORDER, target);
        int targetIndex = this.registry.indexOf(target);

        if (this.structures[index] && this.structures[targetIndex] && this.raiseTargets[targetIndex]) {
            this.raiseOrders[index] = order;
        } else if (this.structures[index] && this.structures[targetIndex]) {
            if (this.table.get(UnitProperties.ARMOR, target) > this.table.get(UnitProperties.ARMOR, type)) {
                this.fortifyOrders[index] = order;
            } else {
                this.releaseOrders[index] = order;
            }
        } else if (this.mobiles[index] && this.structures[targetIndex]) {
            this.deployOrders[index]  = order;
            this.deployTargets[index] = target;
        } else if (this.structures[index] && this.mobiles[targetIndex]) {
            this.packOrders[index] = order;
        } else if (this.mobiles[index] && !this.mobiles[targetIndex]) {
            StanceKind kind = this.table.get(DeviceProperties.CLEAR_RADIUS, target) > 0 ? StanceKind.CLEANER
                                                                                        : this.armed[index] ? StanceKind.BRACE : StanceKind.SIEGE;

            this.standOrders[index]       = order;
            this.stanceKinds[index]       = kind;
            this.stanceKinds[targetIndex] = kind;
        } else if (!this.mobiles[index] && this.mobiles[targetIndex]) {
            this.leaveOrders[index] = order;
        }
    }

    private void readFamilies() {
        for (int index = 0; index < this.types.size(); index++) {
            if (this.sources[index] == null || this.mainTypes[index] != null) {
                continue;
            }

            UnitType deployed = this.deployTargets[index];
            UnitType main = deployed != null ? deployed : this.types.get(index);

            this.joinFamily(index, main);
        }

        for (int index = 0; index < this.types.size(); index++) {
            if (this.mainTypes[index] == null) {
                this.joinFamily(index, this.types.get(index));
            }
        }

        for (int index = 0; index < this.types.size(); index++) {
            int main = this.registry.indexOf(this.getMainType(this.types.get(index)));

            this.fighters[main] |= this.armed[index];
            this.familyRanges[main] = Math.max(this.familyRanges[main], this.ranges[index]);
        }
    }

    private void joinFamily(int index, @NotNull UnitType main) {
        if (this.mainTypes[index] != null) {
            return;
        }

        this.mainTypes[index] = main;

        List<Transformation> transformations = this.table.get(UnitProperties.TRANSFORMATIONS, this.types.get(index));

        for (int entry = 0; entry < transformations.size(); entry++) {
            this.joinFamily(this.registry.indexOf(transformations.get(entry).getTarget()), main);
        }
    }
}
