package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.render.TextureSampling;
import org.jetbrains.annotations.NotNull;

import java.util.SplittableRandom;

/**
 * Holds the white textures the interface tints and stretches for its soft shapes, drawn by the game rather than read from the pack: a round
 * glow, a vertical ramp, a horizontal streak, a band of smog cloud that repeats across its width and a vignette. Each is white with its
 * shape in the alpha channel and samples linearly.
 */
public final class InterfaceTextures implements AutoCloseable {
    private static final int GLOW_SIZE = 64;
    private static final int RAMP_SIZE = 64;
    private static final int STREAK_SIZE = 128;
    private static final int CLOUD_WIDTH = 512;
    private static final int CLOUD_HEIGHT = 256;
    private static final int VIGNETTE_SIZE = 128;

    private static final int CLOUD_CELLS = 8;
    private static final int CLOUD_OCTAVES = 5;
    private static final long CLOUD_SEED = 0x5E6F_0C10_D5L;
    private static final float CLOUD_FLOOR = 0.38f;
    private static final float CLOUD_GAIN = 2.1f;
    private static final float CLOUD_FADE = 0.4f;
    private static final float OCTAVE_FALLOFF = 0.5f;

    private static final float VIGNETTE_START = 0.45f;
    private static final float VIGNETTE_POWER = 1.6f;

    private static final int WHITE = 0x00FFFFFF;
    private static final int ALPHA_SHIFT = 24;
    private static final float CHANNEL_MAXIMUM = 255;
    private static final float HALF = 0.5f;
    private static final float SMOOTH_THREE = 3;
    private static final float SMOOTH_TWO = 2;

    /**
     * Creates the textures on a canvas.
     *
     * @param canvas the canvas
     * @return the created {@link InterfaceTextures} instance, closed by the caller
     */
    public static @NotNull InterfaceTextures create(@NotNull Canvas canvas) {
        return new InterfaceTextures(upload(canvas, GLOW_SIZE, GLOW_SIZE, drawGlow()),
                                     upload(canvas, 1, RAMP_SIZE, drawRamp()),
                                     upload(canvas, STREAK_SIZE, 1, drawStreak()),
                                     upload(canvas, CLOUD_WIDTH, CLOUD_HEIGHT, drawCloud()),
                                     upload(canvas, VIGNETTE_SIZE, VIGNETTE_SIZE, drawVignette()));
    }

    private static @NotNull Texture upload(@NotNull Canvas canvas, int width, int height, float @NotNull [] alphas) {
        int[] colors = new int[alphas.length];

        for (int index = 0; index < alphas.length; index++) {
            int alpha = Math.round(Math.max(0, Math.min(1, alphas[index])) * CHANNEL_MAXIMUM);

            colors[index] = alpha << ALPHA_SHIFT | WHITE;
        }

        return canvas.uploadTexture(width, height, colors, TextureSampling.LINEAR);
    }

    private static float smooth(float value) {
        float clamped = Math.max(0, Math.min(1, value));

        return clamped * clamped * (SMOOTH_THREE - SMOOTH_TWO * clamped);
    }

    private static float @NotNull [] drawGlow() {
        float[] alphas = new float[GLOW_SIZE * GLOW_SIZE];
        float center = (GLOW_SIZE - 1) * HALF;

        for (int y = 0; y < GLOW_SIZE; y++) {
            for (int x = 0; x < GLOW_SIZE; x++) {
                float distance = (float) Math.hypot(x - center, y - center) / center;
                float falloff = 1 - smooth(distance);

                alphas[y * GLOW_SIZE + x] = falloff * falloff;
            }
        }

        return alphas;
    }

    private static float @NotNull [] drawRamp() {
        float[] alphas = new float[RAMP_SIZE];

        for (int y = 0; y < RAMP_SIZE; y++) {
            alphas[y] = smooth((float) y / (RAMP_SIZE - 1));
        }

        return alphas;
    }

    private static float @NotNull [] drawStreak() {
        float[] alphas = new float[STREAK_SIZE];
        float center = (STREAK_SIZE - 1) * HALF;

        for (int x = 0; x < STREAK_SIZE; x++) {
            alphas[x] = 1 - smooth(Math.abs(x - center) / center);
        }

        return alphas;
    }

    private static float @NotNull [] drawCloud() {
        float[] alphas = new float[CLOUD_WIDTH * CLOUD_HEIGHT];
        SplittableRandom random = new SplittableRandom(CLOUD_SEED);
        float amplitude = 1;
        float total = 0;

        for (int octave = 0; octave < CLOUD_OCTAVES; octave++) {
            int cellsX = CLOUD_CELLS << octave;
            int cellsY = (CLOUD_CELLS << octave) * CLOUD_HEIGHT / CLOUD_WIDTH;
            float[] lattice = new float[cellsX * cellsY];

            for (int index = 0; index < lattice.length; index++) {
                lattice[index] = (float) random.nextDouble();
            }

            for (int y = 0; y < CLOUD_HEIGHT; y++) {
                float cellY = (float) y * cellsY / CLOUD_HEIGHT;
                int top = (int) cellY;
                float shareY = smooth(cellY - top);

                for (int x = 0; x < CLOUD_WIDTH; x++) {
                    float cellX = (float) x * cellsX / CLOUD_WIDTH;
                    int left = (int) cellX;
                    float shareX = smooth(cellX - left);
                    float upper = lerp(lattice[top * cellsX + left], lattice[top * cellsX + (left + 1) % cellsX], shareX);
                    int below = (top + 1) % cellsY * cellsX;
                    float lower = lerp(lattice[below + left], lattice[below + (left + 1) % cellsX], shareX);

                    alphas[y * CLOUD_WIDTH + x] += lerp(upper, lower, shareY) * amplitude;
                }
            }

            total += amplitude;
            amplitude *= OCTAVE_FALLOFF;
        }

        for (int y = 0; y < CLOUD_HEIGHT; y++) {
            float fade = smooth(Math.min(y, CLOUD_HEIGHT - 1 - y) / (CLOUD_HEIGHT * CLOUD_FADE));

            for (int x = 0; x < CLOUD_WIDTH; x++) {
                int index = y * CLOUD_WIDTH + x;

                alphas[index] = smooth((alphas[index] / total - CLOUD_FLOOR) * CLOUD_GAIN) * fade;
            }
        }

        return alphas;
    }

    private static float lerp(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private static float @NotNull [] drawVignette() {
        float[] alphas = new float[VIGNETTE_SIZE * VIGNETTE_SIZE];
        float center = (VIGNETTE_SIZE - 1) * HALF;

        for (int y = 0; y < VIGNETTE_SIZE; y++) {
            for (int x = 0; x < VIGNETTE_SIZE; x++) {
                float distance = (float) Math.hypot((x - center) / center, (y - center) / center);
                float edge = smooth((distance - VIGNETTE_START) / (1 - VIGNETTE_START + HALF));

                alphas[y * VIGNETTE_SIZE + x] = (float) Math.pow(edge, VIGNETTE_POWER);
            }
        }

        return alphas;
    }


    private final @NotNull Texture glow;
    private final @NotNull Texture ramp;
    private final @NotNull Texture streak;
    private final @NotNull Texture cloud;
    private final @NotNull Texture vignette;

    private InterfaceTextures(@NotNull Texture glow, @NotNull Texture ramp, @NotNull Texture streak, @NotNull Texture cloud,
                              @NotNull Texture vignette) {
        this.glow     = glow;
        this.ramp     = ramp;
        this.streak   = streak;
        this.cloud    = cloud;
        this.vignette = vignette;
    }

    /**
     * @return a round glow, opaque at the centre and clear at the edge of the square
     */
    public @NotNull Texture getGlow() {
        return this.glow;
    }

    /**
     * @return a vertical ramp, clear at the top and opaque at the bottom
     */
    public @NotNull Texture getRamp() {
        return this.ramp;
    }

    /**
     * @return a horizontal streak, opaque in the middle and clear at both ends
     */
    public @NotNull Texture getStreak() {
        return this.streak;
    }

    /**
     * @return a band of smog cloud that repeats seamlessly across its width and fades out at its top and bottom
     */
    public @NotNull Texture getCloud() {
        return this.cloud;
    }

    /**
     * @return a vignette, clear in the middle and opaque towards the corners
     */
    public @NotNull Texture getVignette() {
        return this.vignette;
    }

    /**
     * Disposes resources: releases the textures.
     */
    @Override
    public void close() {
        this.glow.close();
        this.ramp.close();
        this.streak.close();
        this.cloud.close();
        this.vignette.close();
    }
}
