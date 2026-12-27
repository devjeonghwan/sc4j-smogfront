package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.collision.CollisionSystem;
import org.fogofwarlabs.sc4j.engine.combat.CombatSystem;
import org.fogofwarlabs.sc4j.engine.entity.EntityRef;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.StateHashContributor;
import org.fogofwarlabs.sc4j.engine.state.StateScope;
import org.fogofwarlabs.sc4j.engine.state.snapshot.SnapshotContributor;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.NamedUnit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Places the named units of a custom map complete, each on the nearest free position to its map position, and keeps a reference to each
 * placed unit in the order the map declares them.
 * <p>
 * A named unit of a slot the game does not have is not placed. In a game whose map is not a custom map the system places nothing and adds
 * nothing to the state hash or snapshot. The references are part of the game's state hash and snapshot.
 */
public final class StandardNamedUnits implements NamedUnits, StateHashContributor, SnapshotContributor {
    private @Nullable CustomMapData data;
    private @Nullable EntityPool<Unit> pool;

    private long @NotNull [] units;
    private long revision;

    /**
     * Creates a {@link StandardNamedUnits} instance without units until it is attached.
     */
    public StandardNamedUnits() {
        this.data = null;
        this.pool = null;

        this.units    = new long[0];
        this.revision = 0;
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        CustomMapData mapData = CustomMapUtils.findData(game);

        if (mapData == null) {
            return;
        }

        this.data  = mapData;
        this.pool  = game.getPool(Unit.KIND);
        this.units = new long[mapData.getNamedUnits().size()];

        game.addStateContributor(KEY.getName(), this, StateScope.SHARED);
    }


    /**
     * Places the named units of the game's map with their start health and invincibility. Called once while the map populates the game.
     *
     * @param game the game
     */
    @Override
    public void place(@NotNull Game game) {
        CustomMapData mapData = this.data;
        EntityPool<Unit> attachedPool = this.pool;

        if (mapData == null || attachedPool == null) {
            return;
        }

        CollisionSystem collision = game.getSystem(CollisionSystem.KEY);
        CombatSystem combat = game.getSystem(CombatSystem.KEY);
        UnitInvincibility invincibility = game.getSystem(UnitInvincibility.KEY);

        for (int index = 0; index < this.units.length; index++) {
            NamedUnit named = mapData.getNamedUnits().get(index);

            if (named.getSlotIndex() >= game.getPlayerCount()) {
                continue;
            }

            Unit unit = game.getUnitLifecycle().spawn(game.getPlayer(named.getSlotIndex()), named.getType(), named.getX(), named.getY(),
                                                      (spawned, x, y, position) -> collision.findFreePosition(spawned, x, y, null, position));

            if (unit == null) {
                continue;
            }

            game.getUnitLifecycle().complete(unit);

            if (named.getHealth() < NamedUnit.FULL_HEALTH) {
                combat.setHitPoints(unit, Math.max(1, (int) ((long) combat.getMaximumHitPoints(unit) * named.getHealth() / NamedUnit.FULL_HEALTH)));
            }

            if (named.isInvincible()) {
                invincibility.setInvincible(unit, true);
            }

            this.units[index] = attachedPool.encodeRef(unit);
        }

        this.revision++;
    }

    /**
     * Finds the unit a name stands for.
     *
     * @param name the named unit of the map
     * @return the unit, or {@code null} if it was not placed or is no longer in the game
     */
    @Override
    public @Nullable Unit find(@NotNull NamedUnit name) {
        CustomMapData mapData = this.data;
        EntityPool<Unit> attachedPool = this.pool;
        int index = mapData != null ? mapData.indexOf(name) : -1;

        if (index < 0 || attachedPool == null || this.units[index] == EntityRef.NONE) {
            return null;
        }

        Unit unit = attachedPool.resolveEncoded(this.units[index]);

        return unit != null && unit.isInGame() ? unit : null;
    }

    /**
     * Mixes this part of the simulation state into the hash: the references of the named units.
     *
     * @param hash  the hash being computed
     * @param scope the scope of the pass, {@link StateScope#SHARED} for the shared state hash or {@link StateScope#MACHINE} for the full one
     */
    @Override
    public void contributeStateHash(@NotNull StateHash hash, @NotNull StateScope scope) {
        for (long unit : this.units) {
            hash.mixLong(unit);
        }
    }

    /**
     * Tests whether this part can write its state concurrently with the other parts of its game that answer {@code true}.
     *
     * @return {@code true}
     */
    @Override
    public boolean canCaptureConcurrently() {
        return true;
    }

    /**
     * Returns the revision of the values this part writes.
     *
     * @return the number of placements and snapshots read so far
     */
    @Override
    public long getSnapshotRevision() {
        return this.revision;
    }

    /**
     * Writes this part of the simulation state: the references of the named units.
     *
     * @param writer the writer of the snapshot
     */
    @Override
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        for (long unit : this.units) {
            writer.writeLong(unit);
        }
    }

    /**
     * Reads this part of the simulation state back, replacing the current values.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early
     */
    @Override
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        for (int index = 0; index < this.units.length; index++) {
            this.units[index] = reader.readLong();
        }

        this.revision++;
    }
}
