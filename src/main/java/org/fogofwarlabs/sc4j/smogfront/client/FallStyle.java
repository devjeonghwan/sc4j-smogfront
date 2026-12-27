package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.render.BlendMode;
import org.fogofwarlabs.sc4j.engine.client.world.particle.*;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceProvider;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Holds how the fall of a building of one faction looks ({@link DeathBursts}): the particle styles of its layers, the colour of its scorch
 * mark and how long its blast and its accent last. Every style is sized for a building of the reference side of {@link DeathBursts}; the
 * bursts scale them. The layers are:
 * <ul>
 *     <li>the flash: one short glow at the heart of the building;</li>
 *     <li>the blast: puffs of fire that swell out of the building, rise and burn out;</li>
 *     <li>the debris: pieces that are thrown up, fall and raise a puff where they land;</li>
 *     <li>the accent: sparks for the Faber, glints off the panels for the Seren, embers that float up for the Caligo;</li>
 *     <li>the smoke: a plume that rises, drifts with the wind and thins out;</li>
 *     <li>the dust: sand blown out low as the building comes down.</li>
 * </ul>
 * These calm layers keep the fall within the collision box of the building. Its loud layers are fire, a dense plume, dust and, for the Faber,
 * sparks, sized for the loud reference side of {@link DeathBursts}, with an explosion sprite at the building and a few smaller explosions over
 * it; the Caligo show their loud particles and smaller explosions only past an intensity of {@code 1}, at {@link #LATE_SHARE}. How strong
 * the fall looks is one number, {@link #INTENSITY}: the calm layers show {@link #CALM_SHARE} of their particles and the loud ones
 * {@link #LOUD_SHARE}. Past {@code 1} the loud layers grow by {@link #GROWTH}, the debris comes back thrown farther ({@link #DEBRIS_SHARE})
 * and the flash comes back stronger ({@link #FLASH_SHARE}). Colours are packed {@code 0xRRGGBBAA}.
 */
public final class FallStyle {
    /**
     * How strong the fall of a building looks, from {@code 0}, calm, over {@code 1}, loud, to louder still past it.
     */
    public static final float INTENSITY = 2f;
    /**
     * The share of their particles and alpha the calm layers show at {@link #INTENSITY}.
     */
    public static final float CALM_SHARE = Math.max(1 - INTENSITY, 0);
    /**
     * The share of their particles and of the area of the explosion sprite the loud layers show at {@link #INTENSITY}.
     */
    public static final float LOUD_SHARE = INTENSITY;
    /**
     * The share of their particles and smaller explosions the loud layers of the Caligo show at {@link #INTENSITY}.
     */
    public static final float LATE_SHARE = Math.max(INTENSITY - 1, 0);
    /**
     * The factor by which the loud layers grow past an {@link #INTENSITY} of {@code 1}: the sizes and speeds of their particles, the length
     * of their plume and the size and spread of the smaller explosions.
     */
    public static final float GROWTH = (float) Math.sqrt(Math.max(INTENSITY, 1));
    /**
     * The share of their particles the debris shows at {@link #INTENSITY}: the calm share, and more again past {@code 1}.
     */
    public static final float DEBRIS_SHARE = CALM_SHARE + FallStyle.DEBRIS_GAIN * Math.max(INTENSITY - 1, 0);
    /**
     * The share of its alpha the flash shows at {@link #INTENSITY}: the calm share, and again up to all of it past {@code 1}.
     */
    public static final float FLASH_SHARE = INTENSITY <= 1 ? CALM_SHARE : Math.min(INTENSITY - 1, 1);
    /**
     * The sprite sheet of the explosion at a falling Faber or Seren building.
     */
    public static final @NotNull String EXPLOSION = "fx-explosion-large";
    /**
     * The sprite sheet of the dust at a falling Caligo building.
     */
    public static final @NotNull String DUST_PUFF = "fx-dust-puff";
    /**
     * The resource key of the debris pictures of metal: bent plates and bolts.
     */
    public static final @NotNull ResourceKey METAL = ResourceKey.of("effects/debris-metal");
    /**
     * The resource key of the debris pictures of panels: thin flat pieces with a bright edge.
     */
    public static final @NotNull ResourceKey PANEL = ResourceKey.of("effects/debris-panel");
    /**
     * The resource key of the debris pictures of timber: splinters, sticks and ragged hide.
     */
    public static final @NotNull ResourceKey TIMBER = ResourceKey.of("effects/debris-timber");

    private static final float DEBRIS_GAIN = 2;

    private static final int DRAW_LOW = 0;
    private static final int DRAW_GLOW = 1;
    private static final int DRAW_FLASH = 2;

    private static final int SMOKE_CAPACITY = 900;
    private static final int BLAST_CAPACITY = 400;
    private static final int DEBRIS_CAPACITY = 1200;
    private static final int ACCENT_CAPACITY = 400;
    private static final int DUST_CAPACITY = 400;
    private static final int FLASH_CAPACITY = 32;
    private static final int FIRE_CAPACITY = 1000;
    private static final int LOUD_SMOKE_CAPACITY = 3000;
    private static final int LOUD_DUST_CAPACITY = 1500;
    private static final int SPARK_CAPACITY = 1000;

    private static final float GRAVITY = -560;

    /**
     * Collects the values of a {@link FallStyle}.
     */
    private static final class Builder {
        private final @NotNull ParticleStyle flash;
        private final @NotNull ParticleStyle blast;
        private final @NotNull ParticleStyle debris;
        private final @NotNull ParticleStyle accent;
        private final @NotNull ParticleStyle smoke;
        private final @NotNull ParticleStyle dust;

        private final @NotNull ParticleStyle loudFire;
        private final @NotNull ParticleStyle loudSmoke;
        private final @NotNull ParticleStyle loudDust;
        private @Nullable ParticleStyle loudSparks;
        private final @NotNull String explosion;
        private boolean popping;
        private boolean late;

        private int scorchColor;
        private int accentTicks;
        private float accentPerTick;
        private int blastTicks;

        private Builder(@NotNull ParticleStyle flash, @NotNull ParticleStyle blast, @NotNull ParticleStyle debris,
                        @NotNull ParticleStyle accent, @NotNull ParticleStyle smoke, @NotNull ParticleStyle dust,
                        @NotNull ParticleStyle loudFire, @NotNull ParticleStyle loudSmoke, @NotNull ParticleStyle loudDust,
                        @NotNull String explosion) {
            this.flash  = flash;
            this.blast  = blast;
            this.debris = debris;
            this.accent = accent;
            this.smoke  = smoke;
            this.dust   = dust;

            this.loudFire   = loudFire;
            this.loudSmoke  = loudSmoke;
            this.loudDust   = loudDust;
            this.loudSparks = null;
            this.explosion  = explosion;
            this.popping    = false;
            this.late       = false;

            this.scorchColor   = 0;
            this.accentTicks   = 0;
            this.accentPerTick = 0;
            this.blastTicks    = 0;
        }
    }

    /**
     * Holds the particle sheets the styles of a fall are made of.
     */
    public static final class Sheets {
        private final @NotNull ParticleSheet puffs;
        private final @NotNull ParticleSheet metal;
        private final @NotNull ParticleSheet panel;
        private final @NotNull ParticleSheet timber;

        private Sheets(@NotNull ParticleSheet puffs, @NotNull ParticleSheet metal, @NotNull ParticleSheet panel, @NotNull ParticleSheet timber) {
            this.puffs  = puffs;
            this.metal  = metal;
            this.panel  = panel;
            this.timber = timber;
        }

        /**
         * Reads the debris sheets of the pack, each one row of square frames, and takes the sheet of the puffs.
         *
         * @param pack  the game's pack
         * @param puffs the sheet of the puffs ({@link SmokePuffUtils})
         * @return the created {@link Sheets} instance
         * @throws IOException if a picture cannot be read
         */
        public static @NotNull Sheets read(@NotNull ResourceProvider pack, @NotNull ParticleSheet puffs) throws IOException {
            return new Sheets(puffs, readRow(pack, METAL), readRow(pack, PANEL), readRow(pack, TIMBER));
        }

        private static @NotNull ParticleSheet readRow(@NotNull ResourceProvider pack, @NotNull ResourceKey key) throws IOException {
            Picture picture = pack.load(ResourceTypes.PICTURE, key);

            return new ParticleSheet(picture, picture.getWidth() / picture.getHeight(), 1);
        }
    }


    /**
     * Creates the fall of a Faber building: a warm flash, orange fire, dark metal plates and bolts, sparks and dark smoke.
     *
     * @param sheets the particle sheets
     * @return the created {@link FallStyle} instance
     */
    public static @NotNull FallStyle createFaber(@NotNull Sheets sheets) {
        ParticleStyle flash = createFlash(ColorRamp.of(0, 0xFFE8C0D0, 35, 0xFFB868A0, 100, 0xFF782800), 70, 80);
        ParticleStyle blast = createFireball(sheets.puffs, ColorRamp.of(0, 0xFFD898C0, 25, 0xF8963CC0, 60, 0xC04C1C80, 100, 0x40201000),
                                             0.35f, 0.55f);
        ParticleStyle debris = createDebris(sheets.metal, ColorRamp.of(0, 0xD8A070FF, 15, 0x8A7A70FF, 80, 0x5A5450FF, 100, 0x4A464400));

        ParticleStyle accent = new ParticleStyle.Builder().setSheet(ParticleSheet.SOFT_DOT)
                                                          .setCapacity(ACCENT_CAPACITY)
                                                          .setBlendMode(BlendMode.ADDITIVE)
                                                          .setDrawOrder(DRAW_GLOW)
                                                          .setLife(0.25f, 0.5f)
                                                          .setRise(60, 160)
                                                          .setSpeed(30, 110)
                                                          .addForce(new AccelerationForce(0, 0, GRAVITY))
                                                          .addForce(new DragForce(0.6f, 0.8f))
                                                          .setGroundKilling(true)
                                                          .setSize(2.5f, 4)
                                                          .setGrowth(0.5f, 0.7f)
                                                          .setStretch(0.03f)
                                                          .setColors(ColorRamp.of(0, 0xFFF0C8F0, 35, 0xFFB850D0, 100, 0xE0401800))
                                                          .build();

        ParticleStyle smoke = createSmoke(sheets.puffs, ColorRamp.of(0, 0x2A242000, 10, 0x2E2824B0, 50, 0x4A423C70, 100, 0x6C625800));
        ParticleStyle dust = createDust(sheets.puffs, ColorRamp.of(0, 0x9C8E7870, 40, 0x8C7E6850, 100, 0x80725C00));

        Builder builder = new Builder(flash, blast, debris, accent, smoke, dust,
                                      createLoudFire(sheets.puffs), createLoudSmoke(sheets.puffs), createLoudDust(sheets.puffs), EXPLOSION);

        builder.loudSparks = createSparks(sheets.puffs);
        builder.popping    = true;

        builder.scorchColor   = 0x1A161290;
        builder.accentTicks   = 4;
        builder.accentPerTick = 2.5f;
        builder.blastTicks    = 3;

        return new FallStyle(builder);
    }

    /**
     * Creates the fall of a Seren building: a pale blue flash, a short burst with little fire, white panels that come apart, glints and pale
     * grey smoke.
     *
     * @param sheets the particle sheets
     * @return the created {@link FallStyle} instance
     */
    public static @NotNull FallStyle createSeren(@NotNull Sheets sheets) {
        ParticleStyle flash = createFlash(ColorRamp.of(0, 0xE0F0FF90, 30, 0xA8D4FF50, 100, 0x60B0FF00), 30, 38);
        ParticleStyle blast = createFireball(sheets.puffs, ColorRamp.of(0, 0xD8F0FFC0, 25, 0xF0B060B0, 60, 0x8C5A3C70, 100, 0x30303000), 0.3f, 0.45f);
        ParticleStyle debris = createDebris(sheets.panel, ColorRamp.of(0, 0xF4F6F8FF, 30, 0xE4E8ECFF, 85, 0xB8BCC2FF, 100, 0xA0A4AA00));

        ParticleStyle accent = new ParticleStyle.Builder().setSheet(ParticleSheet.SOFT_DOT)
                                                          .setCapacity(ACCENT_CAPACITY)
                                                          .setBlendMode(BlendMode.ADDITIVE)
                                                          .setDrawOrder(DRAW_GLOW)
                                                          .setLife(0.2f, 0.4f)
                                                          .setRise(40, 120)
                                                          .setSpeed(40, 120)
                                                          .addForce(new AccelerationForce(0, 0, GRAVITY))
                                                          .addForce(new DragForce(1, 1))
                                                          .setGroundKilling(true)
                                                          .setSize(2.5f, 4)
                                                          .setGrowth(0.6f, 0.9f)
                                                          .setStretch(0.03f)
                                                          .setColors(ColorRamp.of(0, 0xFFFFFFE0, 40, 0xB8E8FFC0, 100, 0x60C0FF00))
                                                          .build();

        ParticleStyle smoke = createSmoke(sheets.puffs, ColorRamp.of(0, 0x64666A00, 10, 0x686A6EA0, 50, 0x84848470, 100, 0xA09C9400));
        ParticleStyle dust = createDust(sheets.puffs, ColorRamp.of(0, 0xB0A89470, 40, 0x9E968250, 100, 0x928A7600));

        Builder builder = new Builder(flash, blast, debris, accent, smoke, dust,
                                      createLoudFire(sheets.puffs), createLoudSmoke(sheets.puffs), createLoudDust(sheets.puffs), EXPLOSION);

        builder.popping = true;

        builder.scorchColor   = 0x24262A80;
        builder.accentTicks   = 3;
        builder.accentPerTick = 2;
        builder.blastTicks    = 2;

        return new FallStyle(builder);
    }

    /**
     * Creates the fall of a Caligo building: an amber flash, burning hide that flares longer, splinters and rags of hide, embers that float up
     * on the wind and brown smoke.
     *
     * @param sheets the particle sheets
     * @return the created {@link FallStyle} instance
     */
    public static @NotNull FallStyle createCaligo(@NotNull Sheets sheets) {
        ParticleStyle flash = createFlash(ColorRamp.of(0, 0xFFD8A0C0, 35, 0xFFA04090, 100, 0xE0500000), 70, 80);
        ParticleStyle blast = createFireball(sheets.puffs, ColorRamp.of(0, 0xFFC880C0, 25, 0xF08C30C0, 60, 0xB0441A80, 100, 0x40201000), 0.4f, 0.7f);
        ParticleStyle debris = createDebris(sheets.timber, ColorRamp.of(0, 0xC88A50FF, 15, 0x7A5A3CFF, 80, 0x4E3A28FF, 100, 0x3E2E2000));

        ParticleStyle accent = new ParticleStyle.Builder().setSheet(ParticleSheet.SOFT_DOT)
                                                          .setCapacity(ACCENT_CAPACITY)
                                                          .setBlendMode(BlendMode.ADDITIVE)
                                                          .setDrawOrder(DRAW_GLOW)
                                                          .setLife(0.8f, 1.4f)
                                                          .setRise(15, 40)
                                                          .setSpeed(5, 20)
                                                          .addForce(new AccelerationForce(0, 0, 10))
                                                          .addForce(new DragForce(0.9f, 1.2f))
                                                          .setCeiling(120, 0.5f)
                                                          .setSize(2.5f, 4)
                                                          .setGrowth(0.5f, 0.7f)
                                                          .setColors(ColorRamp.of(0, 0xFFE09CE0, 30, 0xFF8C30D0, 70, 0xE04A14A0, 100, 0x80200000))
                                                          .build();

        ParticleStyle smoke = createSmoke(sheets.puffs, ColorRamp.of(0, 0x3A2C2000, 10, 0x3E3024B0, 50, 0x5E4E3C70, 100, 0x8E7C6400));
        ParticleStyle dust = createDust(sheets.puffs, ColorRamp.of(0, 0xA08C7070, 40, 0x8E7C6250, 100, 0x846E5600));

        Builder builder = new Builder(flash, blast, debris, accent, smoke, dust,
                                      createLoudFire(sheets.puffs), createLoudSmoke(sheets.puffs), createLoudDust(sheets.puffs), DUST_PUFF);

        builder.popping = true;
        builder.late    = true;

        builder.scorchColor   = 0x22180F88;
        builder.accentTicks   = 30;
        builder.accentPerTick = 0.35f;
        builder.blastTicks    = 4;

        return new FallStyle(builder);
    }

    /**
     * Creates the style of a flash: a soft glow at the heart of the building that fades at once.
     */
    private static @NotNull ParticleStyle createFlash(@NotNull ColorRamp colors, float smallestSize, float largestSize) {
        return new ParticleStyle.Builder().setSheet(ParticleSheet.SOFT_DOT)
                                          .setCapacity(FLASH_CAPACITY)
                                          .setBlendMode(BlendMode.ADDITIVE)
                                          .setDrawOrder(DRAW_FLASH)
                                          .setLife(0.12f, 0.18f)
                                          .setSize(smallestSize, largestSize)
                                          .setGrowth(1.1f, 1.2f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setColors(colors)
                                          .build();
    }

    /**
     * Creates the style of a fireball: puffs of fire that swell out of the building, rise and burn out.
     */
    private static @NotNull ParticleStyle createFireball(@NotNull ParticleSheet puffs, @NotNull ColorRamp colors, float shortestLife,
                                                         float longestLife) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(BLAST_CAPACITY)
                                          .setBlendMode(BlendMode.ADDITIVE)
                                          .setDrawOrder(DRAW_GLOW)
                                          .setLife(shortestLife, longestLife)
                                          .setRise(10, 40)
                                          .setSpeed(10, 35)
                                          .addForce(new AccelerationForce(0, 0, 20))
                                          .addForce(new DragForce(3, 3))
                                          .setSize(18, 28)
                                          .setGrowth(1.3f, 1.7f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(30, 120)
                                          .setColors(colors)
                                          .build();
    }

    /**
     * Creates the style of the debris: pieces thrown up that fall, tumble and puff dust where they land.
     */
    private static @NotNull ParticleStyle createDebris(@NotNull ParticleSheet sheet, @NotNull ColorRamp colors) {
        ParticleStyle landing = new ParticleStyle.Builder().setSheet(ParticleSheet.SOFT_DOT)
                                                           .setCapacity(DEBRIS_CAPACITY)
                                                           .setLife(0.3f, 0.5f)
                                                           .setRise(2, 8)
                                                           .setSpeed(2, 10)
                                                           .setSize(6, 10)
                                                           .setGrowth(1.6f, 2.2f)
                                                           .setGrowthCurve(LifeCurve.EASE_OUT)
                                                           .setColors(ColorRamp.of(0, 0x8E806A60, 100, 0x8E806A00))
                                                           .build();

        return new ParticleStyle.Builder().setSheet(sheet)
                                          .setCapacity(DEBRIS_CAPACITY)
                                          .setDrawOrder(DRAW_LOW)
                                          .setLife(0.55f, 0.9f)
                                          .setRise(70, 160)
                                          .setSpeed(20, 60)
                                          .addForce(new AccelerationForce(0, 0, GRAVITY))
                                          .addForce(new DragForce(0.3f, 0.3f))
                                          .setGroundKilling(true)
                                          .setSize(6, 11)
                                          .setGrowth(0.9f, 1)
                                          .setSpin(240, 900)
                                          .setColors(colors)
                                          .addDeathBurst(landing, 1)
                                          .build();
    }

    /**
     * Creates the style of the smoke: puffs that rise, spread, drift with the wind and fade.
     */
    private static @NotNull ParticleStyle createSmoke(@NotNull ParticleSheet puffs, @NotNull ColorRamp colors) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(SMOKE_CAPACITY)
                                          .setDrawOrder(DRAW_LOW)
                                          .setLife(1.1f, 1.6f)
                                          .setRise(20, 45)
                                          .setSpeed(0, 12)
                                          .addForce(new AccelerationForce(0, 0, 8))
                                          .addForce(new DragForce(0.8f, 1))
                                          .setCeiling(160, 0.4f)
                                          .setSize(18, 26)
                                          .setGrowth(1.7f, 2.3f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(10, 40)
                                          .setColors(colors)
                                          .build();
    }

    /**
     * Creates the style of the dust: sand that blows out low, slows at once and settles.
     */
    private static @NotNull ParticleStyle createDust(@NotNull ParticleSheet puffs, @NotNull ColorRamp colors) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(DUST_CAPACITY)
                                          .setDrawOrder(DRAW_LOW)
                                          .setLife(0.6f, 1.0f)
                                          .setRise(2, 8)
                                          .setSpeed(15, 50)
                                          .addForce(new DragForce(0, 3.5f))
                                          .setCeiling(30, 0.5f)
                                          .setSize(14, 20)
                                          .setGrowth(1.5f, 2)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(20, 90)
                                          .setColors(colors)
                                          .build();
    }


    /**
     * Creates the style of the loud fire: bright flames that flare up, rise a little and die out at once.
     */
    private static @NotNull ParticleStyle createLoudFire(@NotNull ParticleSheet puffs) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(FIRE_CAPACITY)
                                          .setBlendMode(BlendMode.ADDITIVE)
                                          .setDrawOrder(DRAW_GLOW)
                                          .setLife(0.25f, 0.5f)
                                          .setRise(20, 50)
                                          .setSpeed(0, 30)
                                          .addForce(new AccelerationForce(0, 0, 30))
                                          .addForce(new DragForce(0.5f, 2))
                                          .setSize(24, 40)
                                          .setGrowth(1.6f, 2.4f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(30, 120)
                                          .setColors(ColorRamp.of(0, 0xFFF2C0FF, 25, 0xFFB04ADD, 60, 0xD2501E80, 100, 0x50140000))
                                          .build();
    }

    /**
     * Creates the style of the loud smoke: a dark plume that rises, spreads and drifts with the wind.
     */
    private static @NotNull ParticleStyle createLoudSmoke(@NotNull ParticleSheet puffs) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(LOUD_SMOKE_CAPACITY)
                                          .setLife(2.2f, 3.4f)
                                          .setRise(30, 60)
                                          .setSpeed(0, 16)
                                          .addForce(new AccelerationForce(0, 0, 14))
                                          .addForce(new DragForce(0.6f, 0.8f))
                                          .setCeiling(220, 0.4f)
                                          .setSize(30, 50)
                                          .setGrowth(2.5f, 4)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(10, 40)
                                          .setColors(ColorRamp.of(0, 0x2A221CE0, 20, 0x3E352CD0, 55, 0x6A5E50A0, 85, 0x8E806C50, 100, 0xA0907800))
                                          .build();
    }

    /**
     * Creates the style of the loud dust: sand that blows out wide and low and settles.
     */
    private static @NotNull ParticleStyle createLoudDust(@NotNull ParticleSheet puffs) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(LOUD_DUST_CAPACITY)
                                          .setLife(0.8f, 1.4f)
                                          .setRise(4, 12)
                                          .setSpeed(0, 120)
                                          .addForce(new DragForce(0, 3))
                                          .setCeiling(40, 0.5f)
                                          .setSize(22, 34)
                                          .setGrowth(2, 3)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(20, 90)
                                          .setColors(ColorRamp.of(0, 0xA8987CC0, 40, 0x96866C90, 100, 0x8A7A6200))
                                          .build();
    }

    /**
     * Creates the style of the sparks: hot specks that fly up and fall.
     */
    private static @NotNull ParticleStyle createSparks(@NotNull ParticleSheet puffs) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(SPARK_CAPACITY)
                                          .setBlendMode(BlendMode.ADDITIVE)
                                          .setDrawOrder(DRAW_GLOW)
                                          .setLife(0.5f, 0.9f)
                                          .setRise(40, 120)
                                          .setSpeed(0, 90)
                                          .addForce(new AccelerationForce(0, 0, -220))
                                          .setSize(3, 6)
                                          .setGrowth(0.6f, 0.8f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setColors(ColorRamp.of(0, 0xFFF6C8FF, 40, 0xFFC250F0, 100, 0xE0502000))
                                          .build();
    }


    private final @NotNull ParticleStyle flash;
    private final @NotNull ParticleStyle blast;
    private final @NotNull ParticleStyle debris;
    private final @NotNull ParticleStyle accent;
    private final @NotNull ParticleStyle smoke;
    private final @NotNull ParticleStyle dust;

    private final @NotNull ParticleStyle loudFire;
    private final @NotNull ParticleStyle loudSmoke;
    private final @NotNull ParticleStyle loudDust;
    private final @Nullable ParticleStyle loudSparks;
    private final @NotNull String explosion;
    private final boolean popping;
    private final boolean late;

    private final int scorchColor;
    private final int accentTicks;
    private final float accentPerTick;
    private final int blastTicks;

    private FallStyle(@NotNull Builder builder) {
        this.flash  = builder.flash;
        this.blast  = builder.blast;
        this.debris = builder.debris;
        this.accent = builder.accent;
        this.smoke  = builder.smoke;
        this.dust   = builder.dust;

        this.loudFire   = builder.loudFire;
        this.loudSmoke  = builder.loudSmoke;
        this.loudDust   = builder.loudDust;
        this.loudSparks = builder.loudSparks;
        this.explosion  = builder.explosion;
        this.popping    = builder.popping;
        this.late       = builder.late;

        this.scorchColor   = builder.scorchColor;
        this.accentTicks   = builder.accentTicks;
        this.accentPerTick = builder.accentPerTick;
        this.blastTicks    = builder.blastTicks;
    }

    /**
     * @return the style of the flash
     */
    public @NotNull ParticleStyle getFlash() {
        return this.flash;
    }

    /**
     * @return the style of the fireball or burst
     */
    public @NotNull ParticleStyle getBlast() {
        return this.blast;
    }

    /**
     * @return the style of the debris
     */
    public @NotNull ParticleStyle getDebris() {
        return this.debris;
    }

    /**
     * @return the style of the accent: sparks, glints or embers
     */
    public @NotNull ParticleStyle getAccent() {
        return this.accent;
    }

    /**
     * @return the style of the smoke
     */
    public @NotNull ParticleStyle getSmoke() {
        return this.smoke;
    }

    /**
     * @return the style of the dust
     */
    public @NotNull ParticleStyle getDust() {
        return this.dust;
    }

    /**
     * @return the style of the loud fire
     */
    public @NotNull ParticleStyle getLoudFire() {
        return this.loudFire;
    }

    /**
     * @return the style of the loud smoke
     */
    public @NotNull ParticleStyle getLoudSmoke() {
        return this.loudSmoke;
    }

    /**
     * @return the style of the loud dust
     */
    public @NotNull ParticleStyle getLoudDust() {
        return this.loudDust;
    }

    /**
     * @return the style of the sparks, or {@code null} if the fall has none
     */
    public @Nullable ParticleStyle getLoudSparks() {
        return this.loudSparks;
    }

    /**
     * @return the sprite sheet of the explosion at the building
     */
    public @NotNull String getExplosion() {
        return this.explosion;
    }

    /**
     * @return {@code true} if smaller explosions pop over the building, {@code false} otherwise
     */
    public boolean isPopping() {
        return this.popping;
    }

    /**
     * @return the share of their particles the loud layers show at {@link #INTENSITY}
     */
    public float getLoudShare() {
        return this.late ? LATE_SHARE : LOUD_SHARE;
    }

    /**
     * @return the packed colour of the scorch mark on the ground
     */
    public int getScorchColor() {
        return this.scorchColor;
    }

    /**
     * @return the ticks over which the accent is let out
     */
    public int getAccentTicks() {
        return this.accentTicks;
    }

    /**
     * @return the accent particles let out per tick at the reference size
     */
    public float getAccentPerTick() {
        return this.accentPerTick;
    }

    /**
     * @return the ticks over which the blast is let out
     */
    public int getBlastTicks() {
        return this.blastTicks;
    }
}
