package org.fogofwarlabs.sc4j.smogfront.computer.kit;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.definition.FactionProperties;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.property.ReferenceProperty;
import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.content.value.CollisionShape;
import org.fogofwarlabs.sc4j.engine.content.value.Footprint;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.smogfront.caligo.CaligoProperties;
import org.fogofwarlabs.sc4j.smogfront.content.DeviceProperties;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontUnitProperties;
import org.fogofwarlabs.sc4j.smogfront.content.WorkProperties;
import org.fogofwarlabs.sc4j.smogfront.mode.ModuleSwaps;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds what a faction plays with, read from the properties of its unit types ({@link UnitCatalog}): its worker, the blueprints of its
 * structures, its army unit types with their roles, and the unit types that research. A faction whose town hall keeps a band of workers gets
 * its army from camps that keep bands of their own ({@link #isBanding()}) and its supply from its base capacity instead of from a structure
 * that provides it.
 */
public final class FactionKit {
    /**
     * The shortest weapon range of a support unit, in world units.
     */
    private static final int SUPPORT_RANGE = 200;
    /**
     * The share of the worker's top speed a raider has at least, in percent.
     */
    private static final int RAIDER_SPEED_PERCENT = 150;
    private static final int PERCENT = 100;
    /**
     * The room a unit keeps to the structures at the sides of a lane, in world units.
     */
    private static final int LANE_SLACK = 12;

    private static @NotNull UnitType requireType(@Nullable UnitType type, @NotNull Faction faction) {
        if (type == null) {
            throw Exceptions.newIllegalArgumentException("The faction {0} names no worker or town hall.", faction);
        }

        return type;
    }

    private final @NotNull UnitCatalog catalog;
    private final @NotNull Faction faction;

    private final @NotNull UnitType worker;
    private final @NotNull UnitType townHall;
    private final @Nullable UnitType supplyProvider;

    private final @NotNull List<@NotNull Blueprint> blueprints;
    private final @NotNull List<@NotNull UnitType> armyTypes;
    private final @NotNull List<@NotNull UnitType> researchers;

    private final @Nullable ArmyRole @NotNull [] roles;
    private final boolean @NotNull [] armyProducers;

    private final @Nullable Blueprint siteIncome;
    private final @Nullable Blueprint captureIncome;
    private final @Nullable Blueprint tower;
    private final @Nullable Blueprint cleaner;
    private final @Nullable Blueprint salvageDepot;
    private final @Nullable Blueprint smogIncome;
    private final @Nullable Blueprint smogMaker;

    private final @Nullable UnitType basicArmyType;
    private final @Nullable UnitType plainArmyType;
    private final @Nullable UnitType raiderType;
    private final @Nullable UnitType seer;

    private final @Nullable Blueprint station;

    private final int laneWidth;
    private final int hallLaneWidth;

    private final boolean hallBuilding;
    private final boolean banding;

    /**
     * Creates a {@link FactionKit} instance of a faction.
     *
     * @param catalog the catalog of the game's unit types
     * @param content the content of the mod
     * @param game    the game
     * @param faction the faction
     * @throws IllegalArgumentException if the faction names no worker or town hall
     */
    public FactionKit(@NotNull UnitCatalog catalog, @NotNull SmogfrontContent content, @NotNull Game game, @NotNull Faction faction) {
        TypeTable<Faction> factions = game.getContent().getTable(Faction.KIND);
        UnitType provider = factions.get(FactionProperties.CAPACITY_PROVIDER, faction);

        this.catalog = catalog;
        this.faction = faction;

        this.worker         = requireType(factions.get(FactionProperties.WORKER, faction), faction);
        this.townHall       = catalog.getMainType(requireType(factions.get(FactionProperties.TOWN_HALL, faction), faction));
        this.supplyProvider = provider != null ? catalog.getMainType(provider) : null;

        this.blueprints  = new ArrayList<>();
        this.armyTypes   = new ArrayList<>();
        this.researchers = new ArrayList<>();

        this.roles         = new ArmyRole[catalog.getTypes().size()];
        this.armyProducers = new boolean[catalog.getTypes().size()];

        this.readTypes(game);
        this.readArmyProducers(game);

        this.siteIncome    = this.findIncome(content, DeviceProperties.SITE);
        this.captureIncome = this.findIncome(content, DeviceProperties.CAPTURE);
        this.tower         = this.findTower();
        this.cleaner       = this.findCleaner();
        this.salvageDepot  = this.findSalvageDepot();
        this.smogIncome    = this.findSmogIncome();
        this.smogMaker     = this.findSmogMaker();

        this.basicArmyType = this.findPlainArmyType(false);
        this.plainArmyType = this.findPlainArmyType(true);
        this.raiderType    = this.findRole(ArmyRole.RAIDER);
        this.seer          = this.findSeer();

        this.station = this.findStation(game);

        this.laneWidth     = this.measureLane(false);
        this.hallLaneWidth = Math.max(this.laneWidth, this.measureLane(true));

        this.hallBuilding = this.findHallBuilding();
        this.banding      = catalog.findBand(this.townHall) != null;
    }

    /**
     * @return the catalog of the game's unit types
     */
    public @NotNull UnitCatalog getCatalog() {
        return this.catalog;
    }

    /**
     * @return the faction
     */
    public @NotNull Faction getFaction() {
        return this.faction;
    }

    /**
     * @return the unit type of the worker
     */
    public @NotNull UnitType getWorker() {
        return this.worker;
    }

    /**
     * @return the unit type of the town hall as it stands
     */
    public @NotNull UnitType getTownHall() {
        return this.townHall;
    }

    /**
     * Returns the unit type of the structure that provides supply, as it stands. The units of a faction without one take their supply from a
     * base capacity.
     *
     * @return the unit type, or {@code null} for a faction without such a structure
     */
    public @Nullable UnitType getSupplyProvider() {
        return this.supplyProvider;
    }

    /**
     * @return the blueprints of the faction's structures, in unit type order
     */
    public @NotNull List<@NotNull Blueprint> getBlueprints() {
        return this.blueprints;
    }

    /**
     * @return the unit types of the faction that research a tech or an upgrade
     */
    public @NotNull List<@NotNull UnitType> getResearchers() {
        return this.researchers;
    }

    /**
     * @return the blueprint of the income building that stands on a site of its own, or {@code null} without one
     */
    public @Nullable Blueprint getSiteIncome() {
        return this.siteIncome;
    }

    /**
     * @return the blueprint of the income building that captures a device, or {@code null} without one
     */
    public @Nullable Blueprint getCaptureIncome() {
        return this.captureIncome;
    }

    /**
     * @return the blueprint of the armed structure, or {@code null} without one
     */
    public @Nullable Blueprint getTower() {
        return this.tower;
    }

    /**
     * @return the blueprint of the structure that clears smog, or {@code null} without one
     */
    public @Nullable Blueprint getCleaner() {
        return this.cleaner;
    }

    /**
     * @return the blueprint of the structure that counts the alloy of wrecks for more, or {@code null} without one
     */
    public @Nullable Blueprint getSalvageDepot() {
        return this.salvageDepot;
    }

    /**
     * @return the blueprint of the structure that earns condensate from the smog under it, or {@code null} without one
     */
    public @Nullable Blueprint getSmogIncome() {
        return this.smogIncome;
    }

    /**
     * @return the blueprint of the structure an army unit builds to make smog, or {@code null} without one
     */
    public @Nullable Blueprint getSmogMaker() {
        return this.smogMaker;
    }

    /**
     * @return the blueprint of the structure at which units swap their modules, or {@code null} without one
     */
    public @Nullable Blueprint getStation() {
        return this.station;
    }

    /**
     * @return the army unit type, or the module of one, that lets the army find units in smog, or {@code null} without one
     */
    public @Nullable UnitType getSeer() {
        return this.seer;
    }

    /**
     * @return the cheapest armed unit type that needs neither condensate nor a tech, or {@code null} without one
     */
    public @Nullable UnitType getBasicArmyType() {
        return this.basicArmyType;
    }

    /**
     * @return the costliest armed unit type that needs neither condensate nor a tech, or {@code null} without one
     */
    public @Nullable UnitType getPlainArmyType() {
        return this.plainArmyType;
    }

    /**
     * @return the raider unit type, or {@code null} for a faction without one
     */
    public @Nullable UnitType getRaiderType() {
        return this.raiderType;
    }

    /**
     * @return the width of the lane the units of the faction need between two structures, in world units
     */
    public int getLaneWidth() {
        return this.laneWidth;
    }

    /**
     * @return the width of the lane the largest unit of the faction needs, the vehicle of the town hall included, in world units
     */
    public int getHallLaneWidth() {
        return this.hallLaneWidth;
    }

    /**
     * Checks whether the town hall makes the structures of the faction, so that a further town hall adds a producer of structures.
     *
     * @return {@code true} if the town hall makes the structures, {@code false} otherwise
     */
    public boolean isHallBuilding() {
        return this.hallBuilding;
    }

    /**
     * Checks whether the town hall of the faction keeps a band of workers, so that its army comes from camps that keep bands and train by
     * themselves.
     *
     * @return {@code true} if the town hall keeps a band, {@code false} otherwise
     */
    public boolean isBanding() {
        return this.banding;
    }


    /**
     * Finds the blueprint of a structure.
     *
     * @param structure the unit type of the structure as it stands
     * @return the blueprint, or {@code null} for a structure the faction cannot get
     */
    public @Nullable Blueprint findBlueprint(@NotNull UnitType structure) {
        for (int index = 0; index < this.blueprints.size(); index++) {
            if (this.blueprints.get(index).getStructure() == structure) {
                return this.blueprints.get(index);
            }
        }

        return null;
    }

    /**
     * Returns the role of an army unit type.
     *
     * @param type the unit type
     * @return the role, or {@code null} for a type that is no army unit type of the faction
     */
    public @Nullable ArmyRole getRole(@NotNull UnitType type) {
        return this.roles[this.catalog.indexOf(type)];
    }

    /**
     * Checks whether a unit type trains army units of the faction.
     *
     * @param type the unit type
     * @return {@code true} if the type trains an army unit type of the faction, {@code false} otherwise
     */
    public boolean isArmyProducer(@NotNull UnitType type) {
        return this.armyProducers[this.catalog.indexOf(type)];
    }


    private void readTypes(@NotNull Game game) {
        TypeTable<UnitType> table = this.catalog.getTable();
        List<UnitType> types = this.catalog.getTypes();

        for (int index = 0; index < types.size(); index++) {
            UnitType type = types.get(index);
            UnitType source = this.catalog.findSource(type);

            if (table.get(UnitProperties.FACTION, type) != this.faction) {
                continue;
            }

            if (this.isResearcher(game, type)) {
                this.researchers.add(type);
            }

            if (source == null) {
                continue;
            }

            UnitType main = this.catalog.getMainType(type);

            if (this.catalog.isStructure(main)) {
                if (this.findBlueprint(main) == null) {
                    this.blueprints.add(this.createBlueprint(main, type, source));
                }
            } else if (this.catalog.isMobile(type) && !this.catalog.isWorker(type)) {
                ArmyRole role = this.readRole(type);

                if (role != null) {
                    this.roles[index] = role;

                    this.armyTypes.add(type);
                }
            }
        }
    }

    private void readArmyProducers(@NotNull Game game) {
        List<UnitType> types = this.catalog.getTypes();

        for (int index = 0; index < types.size(); index++) {
            List<UnitType> offers = game.getContentDefinition().getDefinition(types.get(index)).get(UnitProperties.TRAINS);

            for (int offer = 0; offers != null && offer < offers.size(); offer++) {
                this.armyProducers[index] |= this.getRole(offers.get(offer)) != null;
            }
        }
    }

    private boolean isResearcher(@NotNull Game game, @NotNull UnitType type) {
        List<TechType> techs = game.getContentDefinition().getDefinition(type).get(UnitProperties.RESEARCHES);
        List<UpgradeType> upgrades = game.getContentDefinition().getDefinition(type).get(UnitProperties.UPGRADES);

        return techs != null && !techs.isEmpty() || upgrades != null && !upgrades.isEmpty();
    }

    private @NotNull Blueprint createBlueprint(@NotNull UnitType structure, @NotNull UnitType ordered, @NotNull UnitType source) {
        Footprint footprint = this.catalog.getTable().get(UnitProperties.FOOTPRINT, structure);

        return new Blueprint(structure, ordered, ordered != structure ? this.catalog.getMainType(source) : source,
                             footprint.getWidth() * this.catalog.getCellWidth(), footprint.getHeight() * this.catalog.getCellHeight(),
                             this.catalog.getAlloyCost(ordered), this.catalog.getCondensateCost(ordered));
    }

    private @Nullable ArmyRole readRole(@NotNull UnitType type) {
        StanceKind stance = this.catalog.findStanceKind(type);

        if (stance == StanceKind.SIEGE) {
            return ArmyRole.SIEGE;
        }

        if (stance == StanceKind.CLEANER) {
            return ArmyRole.CLEANER;
        }

        if (this.catalog.isCarrier(type)) {
            return ArmyRole.TRANSPORT;
        }

        if (!this.catalog.isArmed(type)) {
            return this.catalog.isCaster(type) ? ArmyRole.SPECIALIST : null;
        }

        if (!this.catalog.hitsGround(type)) {
            return ArmyRole.ANTI_AIR;
        }

        if (this.catalog.isContactFighter(type)) {
            return ArmyRole.TANK;
        }

        if (this.catalog.getRange(type) >= SUPPORT_RANGE) {
            return ArmyRole.SUPPORT;
        }

        return this.catalog.getSpeed(type) * PERCENT >= this.catalog.getSpeed(this.worker) * RAIDER_SPEED_PERCENT ? ArmyRole.RAIDER : ArmyRole.LINE;
    }

    private @Nullable Blueprint findIncome(@NotNull SmogfrontContent content, @NotNull ReferenceProperty<UnitTag> property) {
        for (int index = 0; index < this.blueprints.size(); index++) {
            Blueprint blueprint = this.blueprints.get(index);
            UnitType structure = blueprint.getStructure();

            if (this.catalog.getTable().get(property, structure) != null &&
                this.catalog.getTable().get(DeviceProperties.INCOME, structure, content.getCondensate()) > 0) {
                return blueprint;
            }
        }

        return null;
    }

    /**
     * Measures the lane the units of the faction need between two structures: the size of the largest unit that moves, with or without the
     * vehicle of the town hall, with some room.
     */
    private int measureLane(boolean hallVehicle) {
        TypeTable<UnitType> table = this.catalog.getTable();
        List<UnitType> types = this.catalog.getTypes();
        Blueprint hall = this.findBlueprint(this.townHall);
        int size = 0;

        for (int index = 0; index < types.size(); index++) {
            UnitType type = types.get(index);

            if (table.get(UnitProperties.FACTION, type) != this.faction || !this.catalog.isMobile(type) || this.catalog.findSource(type) == null ||
                !hallVehicle && hall != null && hall.getOrdered() == type) {
                continue;
            }

            CollisionShape shape = table.get(UnitProperties.COLLISION, type);

            size = Math.max(size, Math.max(shape.getLeft() + shape.getRight(), shape.getUp() + shape.getDown()));
        }

        return size + LANE_SLACK;
    }

    private boolean findHallBuilding() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            Blueprint blueprint = this.blueprints.get(index);

            if (blueprint.isVehicle() && blueprint.getStructure() != this.townHall && blueprint.getSource() == this.townHall) {
                return true;
            }
        }

        return false;
    }

    private @Nullable Blueprint findTower() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            if (this.catalog.isArmed(this.blueprints.get(index).getStructure())) {
                return this.blueprints.get(index);
            }
        }

        return null;
    }

    private @Nullable Blueprint findSalvageDepot() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            if (this.catalog.getTable().get(WorkProperties.WRECK_BONUS, this.blueprints.get(index).getStructure()) > 0) {
                return this.blueprints.get(index);
            }
        }

        return null;
    }

    private @Nullable Blueprint findCleaner() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            if (this.catalog.getTable().get(DeviceProperties.CLEAR_RADIUS, this.blueprints.get(index).getStructure()) > 0) {
                return this.blueprints.get(index);
            }
        }

        return null;
    }

    /**
     * Finds the blueprint of the structure that earns condensate from the smog under it.
     */
    private @Nullable Blueprint findSmogIncome() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            if (this.catalog.getTable().get(CaligoProperties.CONDENSE_RATE, this.blueprints.get(index).getStructure()) > 0) {
                return this.blueprints.get(index);
            }
        }

        return null;
    }

    /**
     * Finds the blueprint of the structure that makes smog and that an army unit builds.
     */
    private @Nullable Blueprint findSmogMaker() {
        for (int index = 0; index < this.blueprints.size(); index++) {
            Blueprint blueprint = this.blueprints.get(index);

            if (this.catalog.getTable().get(DeviceProperties.SMOG_RADIUS, blueprint.getStructure()) > 0 && !blueprint.isVehicle() &&
                !this.catalog.isWorker(blueprint.getSource())) {
                return blueprint;
            }
        }

        return null;
    }

    /**
     * Finds the blueprint of the structure at which units swap their modules: the first at which they swap to the unit type that lets the
     * army find units in smog, else the first at all.
     */
    private @Nullable Blueprint findStation(@NotNull Game game) {
        Blueprint found = null;

        for (int index = 0; index < this.blueprints.size(); index++) {
            Blueprint blueprint = this.blueprints.get(index);
            UnitType structure = blueprint.getStructure();

            if (this.seer != null && ModuleSwaps.isStationFor(game, structure, this.seer)) {
                return blueprint;
            }

            if (found == null && this.catalog.isSwapStation(structure)) {
                found = blueprint;
            }
        }

        return found;
    }

    /**
     * Finds the army unit type that lets the army find units in smog: the army unit type that cleans the smog, else the unarmed module of an
     * army unit type of the faction that sees farther than the type it is fitted to.
     */
    private @Nullable UnitType findSeer() {
        UnitType cleaner = this.findRole(ArmyRole.CLEANER);
        List<UnitType> types = this.catalog.getTypes();

        if (cleaner != null) {
            return cleaner;
        }

        for (int index = 0; index < types.size(); index++) {
            UnitType type = types.get(index);
            UnitType main = this.catalog.getMainType(type);

            if (this.catalog.isModule(type) && this.catalog.isMobile(type) && !this.catalog.isArmed(type) && !this.catalog.isRepairer(type) &&
                this.catalog.getSight(type) > this.catalog.getSight(main) && this.getRole(main) != null) {
                return type;
            }
        }

        return null;
    }

    private @Nullable UnitType findPlainArmyType(boolean costliest) {
        TypeTable<UnitType> table = this.catalog.getTable();
        UnitType found = null;

        for (int index = 0; index < this.armyTypes.size(); index++) {
            UnitType type = this.armyTypes.get(index);

            if (!this.catalog.isArmed(type) || this.catalog.getCondensateCost(type) > 0 ||
                table.get(SmogfrontUnitProperties.REQUIRED_TECH, type) != null) {
                continue;
            }

            if (found == null || costliest == this.catalog.getAlloyCost(type) > this.catalog.getAlloyCost(found)) {
                found = type;
            }
        }

        return found;
    }

    private @Nullable UnitType findRole(@NotNull ArmyRole role) {
        for (int index = 0; index < this.armyTypes.size(); index++) {
            if (this.getRole(this.armyTypes.get(index)) == role) {
                return this.armyTypes.get(index);
            }
        }

        return null;
    }
}
