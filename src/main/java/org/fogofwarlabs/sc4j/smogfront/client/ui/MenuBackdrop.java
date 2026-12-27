package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.display.DetailSet;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.SplittableRandom;

/**
 * Draws the living backdrop of the menus: the pack's four layers of the wasteland ({@code ui/title-sky}, {@code -far}, {@code -mid},
 * {@code -near}) covering the surface and shifting against each other as the view drifts slowly, bands of sand smog drifting between them,
 * dust in the air, the flickering lights of the camps and the glow of the stacks, under a vignette. A shade darkens the whole for the menus
 * that put panels over it.
 */
public final class MenuBackdrop {
    /**
     * The sky with the low sun.
     */
    public static final @NotNull ResourceKey SKY = ResourceKey.of("ui/title-sky");
    /**
     * The distant horizon with the stacks.
     */
    public static final @NotNull ResourceKey FAR = ResourceKey.of("ui/title-far");
    /**
     * The camps and the wrecks of the middle distance.
     */
    public static final @NotNull ResourceKey MID = ResourceKey.of("ui/title-mid");
    /**
     * The wreckage of the foreground.
     */
    public static final @NotNull ResourceKey NEAR = ResourceKey.of("ui/title-near");

    private static final float OVERSCAN = 0.06f;
    private static final float DRIFT_X_SHARE = 0.022f;
    private static final float DRIFT_Y_SHARE = 0.008f;
    private static final float DRIFT_X_PERIOD = 53_000;
    private static final float DRIFT_Y_PERIOD = 37_000;
    private static final float SKY_DEPTH = 0.2f;
    private static final float FAR_DEPTH = 0.35f;
    private static final float MID_DEPTH = 0.65f;
    private static final float NEAR_DEPTH = 1;

    private static final float BAND_FAR_TOP = 0.42f;
    private static final float BAND_FAR_HEIGHT = 0.36f;
    private static final float BAND_FAR_SPEED = 9;
    private static final float BAND_FAR_ALPHA = 0.45f;
    private static final float BAND_MID_TOP = 0.6f;
    private static final float BAND_MID_HEIGHT = 0.42f;
    private static final float BAND_MID_SPEED = 21;
    private static final float BAND_MID_ALPHA = 0.32f;
    private static final float BAND_HIGH_TOP = -0.05f;
    private static final float BAND_HIGH_HEIGHT = 0.5f;
    private static final float BAND_HIGH_SPEED = 5;
    private static final float BAND_HIGH_ALPHA = 0.18f;
    private static final float BAND_TILE_SHARE = 0.9f;
    private static final float MILLISECONDS = 1000;

    private static final int DUST_COUNT = 110;
    private static final long DUST_SEED = 0x0D05_7A1CL;
    private static final float DUST_TOP = 0.15f;
    private static final float DUST_MINIMUM_SPEED = 8;
    private static final float DUST_SPEED_RANGE = 26;
    private static final float DUST_MINIMUM_SIZE = 1.2f;
    private static final float DUST_SIZE_RANGE = 2.6f;
    private static final float DUST_MINIMUM_ALPHA = 0.12f;
    private static final float DUST_ALPHA_RANGE = 0.35f;
    private static final float DUST_WOBBLE = 14;
    private static final float DUST_WOBBLE_RATE = 0.0006f;
    private static final float DUST_TWINKLE_RATE = 0.0021f;
    private static final float DUST_TWINKLE_SPREAD = 3;
    private static final float DUST_MARGIN = 30;
    private static final int DUST_COLOR = 0xF2DCB4FF;

    private static final float LIGHT_RADIUS = 9;
    private static final float LIGHT_ALPHA = 0.85f;
    private static final float FLICKER_RATE = 0.017f;
    private static final float FLICKER_DEPTH = 0.45f;
    private static final float FLICKER_SECOND_RATE = 2.37f;
    private static final float FLICKER_SECOND_PHASE = 1.3f;
    private static final float STACK_RADIUS = 46;
    private static final float STACK_ALPHA = 0.32f;
    private static final float STACK_PULSE_RATE = 0.0011f;
    private static final float SUN_RADIUS = 240;
    private static final float SUN_ALPHA = 0.16f;
    private static final float SUN_PULSE_RATE = 0.0004f;
    private static final int STACK_COLOR = 0xFF5A30FF;
    private static final int SUN_COLOR = 0xFFB060FF;

    private static final float VIGNETTE_ALPHA = 0.75f;
    private static final float FOOT_SHARE = 0.32f;
    private static final float FOOT_ALPHA = 0.7f;
    private static final float TAU = (float) (2 * Math.PI);
    private static final float HALF = 0.5f;

    /**
     * The lights of the camps of the middle layer: horizontal and vertical share of the layer, then whether the light is teal (else amber).
     */
    private static final float @NotNull [] @NotNull [] CAMP_LIGHTS = {
            {0.609f, 0.868f, 0}, {0.6f, 0.866f, 0}, {0.617f, 0.893f, 0},
            {0.049f, 0.787f, 1}, {0.127f, 0.781f, 1}, {0.164f, 0.868f, 1}, {0.26f, 0.818f, 1}
    };
    /**
     * The mouths of the stacks of the far layer, by share of the layer, then the size of the glow.
     */
    private static final float @NotNull [] @NotNull [] STACK_MOUTHS = {
            {0.673f, 0.478f, 1}, {0.282f, 0.69f, 0.45f}, {0.466f, 0.666f, 0.5f}
    };
    private static final float SUN_X = 0.161f;
    private static final float SUN_Y = 0.528f;

    /**
     * The offsets of the values of one mote of dust.
     */
    private static final class Mote {
        private static final int X = 0;
        private static final int Y = 1;
        private static final int SPEED = 2;
        private static final int SIZE = 3;
        private static final int ALPHA = 4;
        private static final int PHASE = 5;
        private static final int FIELDS = 6;

        private Mote() {
        }
    }

    /**
     * Returns the dust of the air: per mote its horizontal and vertical share of the surface, speed, size, alpha and phase.
     */
    private static float @NotNull [] createDust() {
        SplittableRandom random = new SplittableRandom(DUST_SEED);
        float[] motes = new float[DUST_COUNT * Mote.FIELDS];

        for (int index = 0; index < motes.length; index += Mote.FIELDS) {
            motes[index + Mote.X]     = (float) random.nextDouble();
            motes[index + Mote.Y]     = DUST_TOP + (float) random.nextDouble() * (1 - DUST_TOP);
            motes[index + Mote.SPEED] = DUST_MINIMUM_SPEED + (float) random.nextDouble() * DUST_SPEED_RANGE;
            motes[index + Mote.SIZE]  = DUST_MINIMUM_SIZE + (float) random.nextDouble() * DUST_SIZE_RANGE;
            motes[index + Mote.ALPHA] = DUST_MINIMUM_ALPHA + (float) random.nextDouble() * DUST_ALPHA_RANGE;
            motes[index + Mote.PHASE] = (float) random.nextDouble() * TAU;
        }

        return motes;
    }

    /**
     * Returns an uneven flicker from {@code 0} to {@code 1} over a phase: two waves of unrelated rates, sharpened.
     */
    private static float flicker(float phase) {
        float wave = (float) (Math.sin(phase) * Math.sin(phase * FLICKER_SECOND_RATE + FLICKER_SECOND_PHASE));

        return wave * wave;
    }


    private final @NotNull PictureRenderer pictures;
    private final @NotNull InterfaceTextures textures;

    private final @NotNull DetailSet<Picture> sky;
    private final @NotNull DetailSet<Picture> far;
    private final @NotNull DetailSet<Picture> mid;
    private final @NotNull DetailSet<Picture> near;

    private final float @NotNull [] dust;

    /**
     * Creates a {@link MenuBackdrop} instance and reads its layers.
     *
     * @param pictures the renderer of the layers
     * @param textures the interface textures
     * @throws IOException if a layer cannot be read
     */
    public MenuBackdrop(@NotNull PictureRenderer pictures, @NotNull InterfaceTextures textures) throws IOException {
        this.pictures = pictures;
        this.textures = textures;

        this.sky  = pictures.getDetails(SKY);
        this.far  = pictures.getDetails(FAR);
        this.mid  = pictures.getDetails(MID);
        this.near = pictures.getDetails(NEAR);

        this.dust = createDust();
    }


    /**
     * Draws the backdrop over the whole canvas.
     *
     * @param canvas the canvas
     * @param time   the client time in milliseconds
     * @param scale  the scale of the menus, which sizes the dust and the lights
     * @param shade  how much the backdrop is darkened, {@code 0} (not at all) to {@code 1} (to the dark haze)
     */
    public void draw(@NotNull Canvas canvas, long time, float scale, float shade) {
        float width = canvas.getWidth();
        float height = canvas.getHeight();
        Picture base = this.sky.getResource();
        float cover = Math.max(width / base.getWidth(), height / base.getHeight()) * (1 + OVERSCAN);
        float layerWidth = base.getWidth() * cover;
        float layerHeight = base.getHeight() * cover;
        float driftX = (float) Math.sin(time * TAU / DRIFT_X_PERIOD) * width * DRIFT_X_SHARE;
        float driftY = (float) Math.sin(time * TAU / DRIFT_Y_PERIOD) * height * DRIFT_Y_SHARE;
        float left = (width - layerWidth) * HALF;
        float top = (height - layerHeight) * HALF;
        float seconds = time / MILLISECONDS;

        this.drawLayer(canvas, this.sky, left + driftX * SKY_DEPTH, top + driftY * SKY_DEPTH, layerWidth, layerHeight);
        this.drawSun(canvas, left + driftX * SKY_DEPTH + layerWidth * SUN_X, top + driftY * SKY_DEPTH + layerHeight * SUN_Y, time, scale);
        this.drawBand(canvas, height * BAND_HIGH_TOP, height * BAND_HIGH_HEIGHT, seconds * BAND_HIGH_SPEED * scale, width,
                      PaletteUtils.withAlpha(PaletteUtils.SMOG, BAND_HIGH_ALPHA));
        this.drawLayer(canvas, this.far, left + driftX * FAR_DEPTH, top + driftY * FAR_DEPTH, layerWidth, layerHeight);
        this.drawStacks(canvas, left + driftX * FAR_DEPTH, top + driftY * FAR_DEPTH, layerWidth, layerHeight, time, scale);
        this.drawBand(canvas, height * BAND_FAR_TOP, height * BAND_FAR_HEIGHT, seconds * BAND_FAR_SPEED * scale, width,
                      PaletteUtils.withAlpha(PaletteUtils.SMOG, BAND_FAR_ALPHA));
        this.drawLayer(canvas, this.mid, left + driftX * MID_DEPTH, top + driftY * MID_DEPTH, layerWidth, layerHeight);
        this.drawCampLights(canvas, left + driftX * MID_DEPTH, top + driftY * MID_DEPTH, layerWidth, layerHeight, time, scale);
        this.drawBand(canvas, height * BAND_MID_TOP, height * BAND_MID_HEIGHT, seconds * BAND_MID_SPEED * scale, width,
                      PaletteUtils.withAlpha(PaletteUtils.SMOG, BAND_MID_ALPHA));
        this.drawLayer(canvas, this.near, left + driftX * NEAR_DEPTH, top + driftY * NEAR_DEPTH, layerWidth, layerHeight);
        this.drawDust(canvas, width, height, time, scale);

        canvas.drawTexture(this.textures.getVignette(), 0, 0, width, height, PaletteUtils.withAlpha(PaletteUtils.INK, VIGNETTE_ALPHA));
        DrawUtils.drawShadeDown(canvas, this.textures, 0, height * (1 - FOOT_SHARE), width, height * FOOT_SHARE,
                                PaletteUtils.withAlpha(PaletteUtils.INK, FOOT_ALPHA));

        if (shade > 0) {
            canvas.fillRectangle(0, 0, width, height, PaletteUtils.withAlpha(PaletteUtils.SMOG_DARK, shade));
        }
    }

    private void drawLayer(@NotNull Canvas canvas, @NotNull DetailSet<Picture> layer, float left, float top, float width, float height) {
        Picture picture = layer.getResource();
        Picture drawn = layer.find(canvas.getPixelScaleX() * width / picture.getWidth());
        Texture texture = this.pictures.getTexture(drawn, PictureRenderer.NO_TEAM_COLOR);

        canvas.drawTexture(texture, left, top, width, height, PictureRenderer.OPAQUE_WHITE);
    }

    private void drawBand(@NotNull Canvas canvas, float top, float height, float offset, float width, int color) {
        Texture cloud = this.textures.getCloud();
        float tileWidth = width * BAND_TILE_SHARE;
        float first = -(offset % tileWidth);

        for (float left = first; left < width; left += tileWidth) {
            canvas.drawTexture(cloud, left, top, tileWidth, height, color);
        }
    }

    private void drawSun(@NotNull Canvas canvas, float centerX, float centerY, long time, float scale) {
        float pulse = 1 + (float) Math.sin(time * SUN_PULSE_RATE) * HALF * HALF;
        float radius = SUN_RADIUS * scale;

        DrawUtils.drawGlow(canvas, this.textures, centerX, centerY, radius, radius, PaletteUtils.withAlpha(SUN_COLOR, SUN_ALPHA * pulse));
    }

    private void drawStacks(@NotNull Canvas canvas, float left, float top, float width, float height, long time, float scale) {
        for (int index = 0; index < STACK_MOUTHS.length; index++) {
            float[] mouth = STACK_MOUTHS[index];
            float pulse = HALF + HALF * (float) Math.sin(time * STACK_PULSE_RATE + index * TAU / STACK_MOUTHS.length);
            float radius = STACK_RADIUS * scale * mouth[2];

            DrawUtils.drawGlow(canvas, this.textures, left + width * mouth[0], top + height * mouth[1], radius, radius * HALF,
                               PaletteUtils.withAlpha(STACK_COLOR, STACK_ALPHA * (HALF + HALF * pulse)));
        }
    }

    private void drawCampLights(@NotNull Canvas canvas, float left, float top, float width, float height, long time, float scale) {
        for (int index = 0; index < CAMP_LIGHTS.length; index++) {
            float[] light = CAMP_LIGHTS[index];
            float flicker = flicker(time * FLICKER_RATE + index * TAU);
            int color = light[2] > 0 ? PaletteUtils.SEREN : PaletteUtils.AMBER_BRIGHT;
            float radius = LIGHT_RADIUS * scale;

            DrawUtils.drawGlow(canvas, this.textures, left + width * light[0], top + height * light[1], radius, radius,
                               PaletteUtils.withAlpha(color, LIGHT_ALPHA * (1 - FLICKER_DEPTH * flicker)));
        }
    }

    private void drawDust(@NotNull Canvas canvas, float width, float height, long time, float scale) {
        float margin = DUST_MARGIN * scale;
        float span = width + 2 * margin;
        boolean added = DrawUtils.beginAdding(canvas);

        for (int index = 0; index < this.dust.length; index += Mote.FIELDS) {
            float travelled = this.dust[index + Mote.X] * span + this.dust[index + Mote.SPEED] * scale * time / MILLISECONDS;
            float x = travelled % span - margin;
            float phase = this.dust[index + Mote.PHASE];
            float y = this.dust[index + Mote.Y] * height + (float) Math.sin(time * DUST_WOBBLE_RATE + phase) * DUST_WOBBLE * scale;
            float twinkle = HALF + HALF * (float) Math.sin(time * DUST_TWINKLE_RATE + phase * DUST_TWINKLE_SPREAD);
            float size = this.dust[index + Mote.SIZE] * scale;

            canvas.drawTexture(this.textures.getGlow(), x - size, y - size, 2 * size, 2 * size,
                               PaletteUtils.withAlpha(DUST_COLOR, this.dust[index + Mote.ALPHA] * twinkle));
        }

        DrawUtils.endAdding(canvas, added);
    }
}
