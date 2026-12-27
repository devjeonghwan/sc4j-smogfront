package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.ability.AbilityCastEvent;
import org.fogofwarlabs.sc4j.engine.client.camera.ViewTransform;
import org.fogofwarlabs.sc4j.engine.client.projection.WorldProjection;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.client.world.layer.FrameTime;
import org.fogofwarlabs.sc4j.engine.client.world.layer.WorldLayer;
import org.fogofwarlabs.sc4j.engine.client.world.particle.*;
import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.event.Delivery;
import org.fogofwarlabs.sc4j.engine.event.PresentationEventBus;
import org.fogofwarlabs.sc4j.engine.event.PresentationListener;
import org.fogofwarlabs.sc4j.engine.event.Subscription;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.order.OrderTarget;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.smogfront.ability.AbilityProperties;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shows the abilities that strike an area ({@link AbilityProperties#RADIUS}), such as a pressure wave: where a unit uses one
 * ({@link AbilityCastEvent}), a shock ring runs out over the ground from the point to the radius of the ability in {@value #RING_TICKS} ticks
 * and fades, and a burst of dust ({@value #BURST} puffs of a {@link StandardParticleSystem}) blows outward from the point.
 * <p>
 * The pulses read the game but never change it. A pulse at a point the person does not see is not shown. The dust moves on the client's frame
 * time and holds while the game time stands still. A retracted use takes its pulse back, and a jump of the shown course drops every pulse.
 */
public final class AbilityPulses implements WorldLayer, AutoCloseable {
    /**
     * The ticks a shock ring takes to run out to the radius of its ability.
     */
    public static final int RING_TICKS = 12;
    /**
     * The puffs of dust a pulse blows out.
     */
    public static final int BURST = 18;

    private static final int RING_SEGMENTS = 40;
    private static final float START_SHARE = 0.15f;
    private static final float RING_THICKNESS = 3;
    private static final float GLOW_THICKNESS = 9;
    private static final int RING_COLOR = 0xF2E6C800;
    private static final int GLOW_COLOR = 0xD9C29A00;
    private static final int RING_ALPHA = 0xE0;
    private static final int GLOW_ALPHA = 0x50;

    private static final int BUDGET = 160;
    private static final long SEED = 1;

    /**
     * One shown pulse: its point, its radius, the tick it started at and the emitter of its dust.
     */
    private static final class Pulse {
        private final int x;
        private final int y;
        private final int radius;
        private final int startTick;
        private final @NotNull ParticleEmitter dust;

        private Pulse(int x, int y, int radius, int startTick, @NotNull ParticleEmitter dust) {
            this.x         = x;
            this.y         = y;
            this.radius    = radius;
            this.startTick = startTick;
            this.dust      = dust;
        }
    }

    /**
     * Starts and takes back pulses.
     */
    private final class CastListener implements PresentationListener<AbilityCastEvent> {
        /**
         * Called at a play step with an event of a tick that ran.
         * <p>
         * Starts the pulse of the ability.
         *
         * @param event the event
         */
        @Override
        public void onEvent(@NotNull AbilityCastEvent event) {
            AbilityPulses.this.startedPulses.remove(event);
            AbilityPulses.this.startPulse(event);
        }

        /**
         * Called when a rollback took back a predicted event the listener received, or changed it; the changed event comes anew.
         * <p>
         * Drops the pulse of the ability with its dust.
         *
         * @param event the event the listener received
         */
        @Override
        public void onRetracted(@NotNull AbilityCastEvent event) {
            AbilityPulses layer = AbilityPulses.this;
            Pulse pulse = layer.startedPulses.remove(event);

            if (pulse != null) {
                layer.pulses.remove(pulse);
                layer.particles.removeEmitter(pulse.dust);
            }
        }

        /**
         * Called when the shown course jumped.
         * <p>
         * Drops every pulse with its dust.
         */
        @Override
        public void onResync() {
            AbilityPulses layer = AbilityPulses.this;

            layer.startedPulses.clear();
            layer.pulses.clear();
            layer.particles.clear();
        }
    }


    /**
     * Creates the style of the dust of a pulse: sand that blows out fast at once, slows its rise and fades.
     *
     * @param puffs the sheet of the puffs
     * @return the created {@link ParticleStyle} instance
     */
    private static @NotNull ParticleStyle createDust(@NotNull ParticleSheet puffs) {
        return new ParticleStyle.Builder().setSheet(puffs)
                                          .setCapacity(BURST)
                                          .setBurst(BURST)
                                          .setLife(0.5f, 0.9f)
                                          .setRise(8, 24)
                                          .setSpeed(0, 240)
                                          .addForce(new DragForce(0, 3.5f))
                                          .setCeiling(40, 0.5f)
                                          .setSize(18, 30)
                                          .setGrowth(1.5f, 2.5f)
                                          .setGrowthCurve(LifeCurve.EASE_OUT)
                                          .setSpin(20, 90)
                                          .setColors(ColorRamp.of(0, 0xC9B18AD0, 40, 0xB49C7890, 100, 0xA08A6A00))
                                          .build();
    }


    private final @NotNull Canvas canvas;
    private final @NotNull GameView view;
    private final @NotNull TypeTable<OrderType> orderTable;

    private final @NotNull ParticleStyle dust;
    private final @NotNull StandardParticleSystem particles;
    private final @NotNull List<@NotNull Pulse> pulses;
    private final @NotNull Map<@NotNull AbilityCastEvent, @NotNull Pulse> startedPulses;

    private final @NotNull Subscription casts;

    /**
     * Creates an {@link AbilityPulses} instance that hears the uses of the abilities until it is closed.
     *
     * @param canvas the canvas the pulses draw on
     * @param view   the read-only view of the game
     * @param game   the game, which gives the radius of the abilities
     * @param events the presentation events of the game
     * @param puffs  the sheet of the puffs ({@link SmokePuffUtils})
     */
    public AbilityPulses(@NotNull Canvas canvas, @NotNull GameView view, @NotNull Game game, @NotNull PresentationEventBus events,
                         @NotNull ParticleSheet puffs) {
        this.canvas     = canvas;
        this.view       = view;
        this.orderTable = game.getContent().getTable(OrderType.KIND);

        this.dust          = createDust(puffs);
        this.particles     = new StandardParticleSystem(BUDGET, SEED);
        this.pulses        = new ArrayList<>();
        this.startedPulses = new IdentityHashMap<>();

        this.casts = events.addListener(AbilityCastEvent.TYPE, new CastListener(), Delivery.PREDICTED);
    }


    /**
     * Starts the pulse of an area ability a unit used at a point the person sees; an ability without target strikes at its caster.
     */
    private void startPulse(@NotNull AbilityCastEvent event) {
        Player player = this.view.findViewedPlayer();
        Unit caster = event.getCaster();
        OrderTarget target = event.getTarget();
        int radius = this.orderTable.get(AbilityProperties.RADIUS, event.getAbility());
        int x = target.isNone() ? caster.getPositionX() : target.getX();
        int y = target.isNone() ? caster.getPositionY() : target.getY();

        if (radius <= 0 || player != null && !this.view.isVisible(player, x, y)) {
            return;
        }

        Pulse pulse = new Pulse(x, y, radius, this.view.getGameTime() - 1, this.particles.play(this.dust, x, y, 0));

        this.pulses.add(pulse);
        this.startedPulses.put(event, pulse);
    }


    /**
     * Updates the layer's timed visuals before the frame draws: drops the rings that ran out and moves the dust.
     *
     * @param time the time of the frame, filled again for the next frame
     */
    @Override
    public void update(@NotNull FrameTime time) {
        int tick = this.view.getGameTime();

        this.pulses.removeIf(pulse -> tick - pulse.startTick > RING_TICKS || tick < pulse.startTick);
        this.particles.update(time);
    }

    /**
     * Draws the layer for a frame: the shock rings and the dust.
     *
     * @param viewport the frame's viewport
     */
    @Override
    public void draw(@NotNull ViewTransform viewport) {
        int tick = this.view.getGameTime();

        for (Pulse pulse : this.pulses) {
            float share = Math.clamp((float) (tick - pulse.startTick) / RING_TICKS, 0, 1);
            float radius = pulse.radius * (START_SHARE + (1 - START_SHARE) * share);
            float fade = 1 - share * share;

            this.drawRing(viewport, pulse, radius, GLOW_THICKNESS, GLOW_COLOR | Math.round(GLOW_ALPHA * fade));
            this.drawRing(viewport, pulse, radius, RING_THICKNESS, RING_COLOR | Math.round(RING_ALPHA * fade));
        }

        this.particles.draw(this.canvas, viewport);
    }

    /**
     * Draws a circle on the ground about the point of a pulse as a closed line of {@value #RING_SEGMENTS} pieces.
     */
    private void drawRing(@NotNull ViewTransform viewport, @NotNull Pulse pulse, float radius, float thickness, int color) {
        WorldProjection projection = viewport.getProjection();
        float lastX = 0;
        float lastY = 0;

        for (int segment = 0; segment <= RING_SEGMENTS; segment++) {
            double angle = Math.TAU * segment / RING_SEGMENTS;
            int worldX = pulse.x + (int) Math.round(radius * Math.cos(angle));
            int worldY = pulse.y + (int) Math.round(radius * Math.sin(angle));
            float screenX = viewport.toScreenX(projection.toProjectedX(worldX, worldY));
            float screenY = viewport.toScreenY(projection.toProjectedY(worldX, worldY));

            if (segment > 0) {
                this.canvas.drawLine(lastX, lastY, screenX, screenY, thickness * viewport.getZoom(), color);
            }

            lastX = screenX;
            lastY = screenY;
        }
    }


    /**
     * Disposes resources: stops hearing the abilities and releases the particles.
     */
    @Override
    public void close() {
        this.casts.close();
        this.particles.close();
    }
}
