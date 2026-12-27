package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.client.display.DetailSet;
import org.fogofwarlabs.sc4j.engine.client.render.GraphicsDevice;
import org.fogofwarlabs.sc4j.engine.client.render.material.SpriteMaterial;
import org.fogofwarlabs.sc4j.engine.client.render.material.StandardMaterials;
import org.fogofwarlabs.sc4j.engine.client.render.material.TeamColorRule;
import org.fogofwarlabs.sc4j.engine.client.render.residency.*;
import org.fogofwarlabs.sc4j.engine.client.world.sprite.VisualSprite;
import org.fogofwarlabs.sc4j.engine.client.world.sprite.VisualSprites;
import org.fogofwarlabs.sc4j.engine.content.registry.ContentDefinition;
import org.fogofwarlabs.sc4j.engine.content.type.AnimationKind;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.type.VisualType;
import org.fogofwarlabs.sc4j.engine.resource.*;
import org.fogofwarlabs.sc4j.engine.resource.graphics.SpriteSheet;
import org.fogofwarlabs.sc4j.engine.resource.pack.PackAssets;
import org.fogofwarlabs.sc4j.engine.resource.texel.TexelFormat;
import org.fogofwarlabs.sc4j.smogfront.content.BlockSheetLoader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

/**
 * Holds the sprites of the visual types of the game's content ({@link VisualSprites}) and every other block sheet of the game's pack
 * ({@link BlockSheetLoader}), such as those of the effects, resident in a pool of their own.
 * <p>
 * On a device that samples BC3 blocks the sheets are uploaded from the open of the client on; {@link #awaitResident} waits for them. On any
 * other device, which converts the blocks to larger textures, a sheet is uploaded at its first draw, and the sheets not used for longest make
 * room for others.
 */
public final class GameSprites implements AutoCloseable {
    /**
     * The material of the sprites: the picture with the team colour added through the mask, or the picture alone for a sheet without mask.
     */
    public static final @NotNull SpriteMaterial MATERIAL = StandardMaterials.teamColor(TeamColorRule.ADD);

    private static final @NotNull Logger LOGGER = Logger.of(GameSprites.class);

    private static final @NotNull String POOL = "smogfront sprites";
    /**
     * The bytes of converted sheets a device without BC3 textures holds.
     */
    private static final long CONVERTED_LIMIT = 2L << 30;

    /**
     * Gives the block sheets of the pack as its sprite sheets, each read once.
     */
    private static final class BlockSheets implements ResourceProvider {
        private final @NotNull PackAssets pack;
        private final @NotNull Map<@NotNull ResourceKey, @NotNull SpriteSheet> sheets;

        private BlockSheets(@NotNull PackAssets pack) {
            this.pack   = pack;
            this.sheets = new HashMap<>();
        }

        /**
         * Loads a resource.
         * <p>
         * Loads a sprite sheet from the block sheets, any other resource from the pack.
         *
         * @param <T>  the model type
         * @param type the resource type
         * @param key  the key of the resource
         * @return the resource
         * @throws ResourceNotFoundException if the provider has no resource of the type under the key, or does not offer the type
         * @throws IOException               if the resource cannot be read
         */
        @Override
        public <T> @NotNull T load(@NotNull ResourceType<T> type, @NotNull ResourceKey key) throws IOException {
            if (type != ResourceTypes.SPRITE_SHEET) {
                return this.pack.load(type, key);
            }

            SpriteSheet sheet = this.sheets.get(key);

            if (sheet == null) {
                sheet = this.pack.load(BlockSheetLoader.TYPE, key);

                this.sheets.put(key, sheet);
            }

            return type.cast(sheet);
        }
    }

    /**
     * Opens the sprites of the content's visual types and the other block sheets of the pack.
     *
     * @param device     the device that draws the sprites
     * @param residency  the residency of the client
     * @param pack       the game's pack
     * @param definition the content definition, with the visual types and the unit types that name them
     * @return the created {@link GameSprites} instance, closed by the caller
     * @throws IOException              if a sheet cannot be read
     * @throws IllegalArgumentException if a sheet has not the facings of its visual type
     */
    public static @NotNull GameSprites open(@NotNull GraphicsDevice device, @NotNull Residency residency,
                                            @NotNull PackAssets pack, @NotNull ContentDefinition definition) throws IOException {
        boolean sampled = device.getCapabilities().isNative(TexelFormat.BC3);
        ResidencyPolicy policy = sampled ? ResidencyPolicies.residentAtOpen() : ResidencyPolicies.budgeted(CONVERTED_LIMIT, true);
        ResidencyPool pool = residency.createPool(POOL, policy);
        BlockSheets blockSheets = new BlockSheets(pack);
        Map<ResourceKey, DetailSet<ResidentSheet>> sheets = new LinkedHashMap<>();

        try {
            VisualSprites visuals = VisualSprites.open(blockSheets, definition, pool, sheet -> MATERIAL);

            for (ResourceKey key : pack.getKeys(BlockSheetLoader.TYPE)) {
                sheets.put(key, VisualSprites.trackSheets(pool, DetailSet.of(blockSheets.load(ResourceTypes.SPRITE_SHEET, key))));
            }

            return new GameSprites(pool, sampled, visuals, sheets);
        } catch (IOException | RuntimeException exception) {
            pool.close();

            throw exception;
        }
    }


    private final @NotNull ResidencyPool pool;
    private final boolean uploadedAtOpen;

    private final @NotNull VisualSprites visuals;
    private final @NotNull Map<@NotNull ResourceKey, @NotNull DetailSet<ResidentSheet>> sheets;

    private final @NotNull Set<@NotNull ResourceKey> reported;

    private GameSprites(@NotNull ResidencyPool pool, boolean uploadedAtOpen,
                        @NotNull VisualSprites visuals, @NotNull Map<@NotNull ResourceKey, @NotNull DetailSet<ResidentSheet>> sheets) {
        this.pool           = pool;
        this.uploadedAtOpen = uploadedAtOpen;

        this.visuals = visuals;
        this.sheets  = sheets;

        this.reported = new HashSet<>();
    }

    /**
     * @return the pool the sheets are resident in
     */
    public @NotNull ResidencyPool getPool() {
        return this.pool;
    }


    /**
     * Finds the sprite a visual type shows while it plays an animation.
     *
     * @param type the visual type
     * @param kind the animation kind the entity plays, or {@code null} for none
     * @return the sprite, or {@code null} for a type without a block sheet
     */
    public @Nullable VisualSprite findSprite(@NotNull VisualType type, @Nullable AnimationKind kind) {
        return this.visuals.findSprite(type, kind);
    }

    /**
     * Finds the sprite of the standing visual a unit type names.
     *
     * @param type the unit type
     * @return the sprite, or {@code null} for a type without visual or a visual without a block sheet
     */
    public @Nullable VisualSprite findUnitSprite(@NotNull UnitType type) {
        return this.visuals.findUnitSprite(type);
    }

    /**
     * Finds a block sheet of the pack.
     *
     * @param key the key of the sheet in the pack's block sheet section ({@link BlockSheetLoader#SECTION})
     * @return the sheet, or {@code null} if the pack has none under the key
     */
    public @Nullable DetailSet<ResidentSheet> findSheet(@NotNull ResourceKey key) {
        return this.sheets.get(key);
    }

    /**
     * Waits until the sheets that are resident from the open of the client on are uploaded. On a device whose sheets are uploaded at their
     * first draw it waits for the uploads that are pending.
     *
     * @throws IOException if a sheet that is resident from the open on, or one whose upload was pending, could not be uploaded
     */
    public void awaitResident() throws IOException {
        this.pool.awaitResident();

        if (!this.uploadedAtOpen) {
            return;
        }

        IOException failure = null;

        for (Map.Entry<ResourceKey, DetailSet<ResidentSheet>> entry : this.sheets.entrySet()) {
            IOException sheetFailure = this.pool.findFailure(entry.getValue().getResource());

            if (sheetFailure == null) {
                continue;
            }

            IOException named = Exceptions.newIOException(sheetFailure, "The sprite sheet {0} cannot be uploaded: {1}", entry.getKey(),
                                                          sheetFailure.getMessage());

            if (failure == null) {
                failure = named;
            } else {
                failure.addSuppressed(named);
            }
        }

        if (failure != null) {
            throw failure;
        }
    }

    /**
     * Logs each sheet whose upload failed, once; such a sheet is not drawn.
     */
    public void reportFailures() {
        for (Map.Entry<ResourceKey, DetailSet<ResidentSheet>> entry : this.sheets.entrySet()) {
            IOException failure = this.pool.findFailure(entry.getValue().getResource());

            if (failure != null && this.reported.add(entry.getKey())) {
                LOGGER.warning("SPRITE SHEET {0} NOT DRAWN: {1}", entry.getKey(), failure.getMessage());
            }
        }
    }


    /**
     * Disposes resources: releases the textures of the sheets.
     */
    @Override
    public void close() {
        this.visuals.close();
        this.pool.close();
    }
}
