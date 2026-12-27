package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.camera.ViewTransform;
import org.fogofwarlabs.sc4j.engine.client.projection.WorldProjection;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.CanvasState;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.render.TextureSampling;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.client.world.layer.WorldLayer;
import org.fogofwarlabs.sc4j.engine.event.Delivery;
import org.fogofwarlabs.sc4j.engine.event.PresentationEventBus;
import org.fogofwarlabs.sc4j.engine.event.PresentationListener;
import org.fogofwarlabs.sc4j.engine.event.Subscription;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceProvider;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.fogofwarlabs.sc4j.smogfront.trigger.GroundMark;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentedEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the marks the triggers of a map put on the ground ({@link GroundMark}) from the tick they are put until their time is over: a frame
 * around the marked area and a fill in the colour of the mark. The fill of a mark that announces something ({@link GroundMark#WARNING},
 * {@link GroundMark#SHELL}) grows from the centre and reaches the frame when the time is over; a danger and a safe place are filled all the
 * time, and no other mark is filled where a safe place lies. A held place ({@link GroundMark#HELD}) is filled all the time too, in the colour of
 * the player it belongs to, with a thicker frame. Over the last {@value #FALL_TICKS} ticks of a {@link GroundMark#SHELL} mark its
 * shell falls on the centre ({@link #drawShells}).
 * <p>
 * The layer hears the marks from the presentation events of the game and never changes the game. A retracted event takes its mark back, and a
 * jump of the shown course drops every mark.
 */
public final class GroundMarkLayer implements WorldLayer, AutoCloseable {
    /**
     * The ticks a shell is seen falling.
     */
    public static final int FALL_TICKS = 10;

    private static final @NotNull ResourceKey SHELL_PICTURE = ResourceKey.of("effects/projectile-shell");
    private static final int FALL_HEIGHT = 200;
    private static final float SHELL_SCALE = 1.5f;

    private static final float FRAME_THICKNESS = 2;
    private static final float HELD_FRAME_THICKNESS = 4;
    private static final int CORNER_COUNT = 4;
    private static final float HALF = 0.5f;

    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final int WARNING_COLOR = 0xF2B13C00;
    private static final int SHELL_COLOR = 0xFF7A2E00;
    private static final int DANGER_COLOR = 0xE2402E00;
    private static final int SAFE_COLOR = 0x62D9B000;
    private static final int NO_OWNER_COLOR = 0xC8C8C000;

    private static final int FRAME_ALPHA = 0xE0;
    private static final int GROUND_ALPHA = 0x26;
    private static final int GROWING_ALPHA = 0x58;
    private static final int DANGER_ALPHA = 0x40;
    private static final int SAFE_ALPHA = 0x38;
    private static final int HELD_ALPHA = 0x30;

    /**
     * One shown mark: its event, its area and the ticks it starts and ends at.
     */
    private static final class Mark {
        private final @NotNull TriggerPresentedEvent event;
        private final @NotNull GroundMark kind;
        private final @Nullable Player owner;

        private final int x;
        private final int y;
        private final int width;
        private final int height;

        private final int startTick;
        private final int endTick;

        private Mark(@NotNull TriggerPresentedEvent event, @NotNull GroundMark kind, int startTick) {
            this.event = event;
            this.kind  = kind;
            this.owner = event.getMarkOwner();

            this.x      = event.getX();
            this.y      = event.getY();
            this.width  = event.getWidth();
            this.height = event.getHeight();

            this.startTick = startTick;
            this.endTick   = startTick + event.getDuration();
        }
    }

    /**
     * Starts and takes back marks.
     */
    private final class MarkListener implements PresentationListener<TriggerPresentedEvent> {
        /**
         * Called at a play step with an event of a tick that ran.
         * <p>
         * Shows the mark if the event puts one for the viewed player.
         *
         * @param event the event
         */
        @Override
        public void onEvent(@NotNull TriggerPresentedEvent event) {
            GroundMarkLayer layer = GroundMarkLayer.this;
            GroundMark kind = event.getMark();

            if (event.getKind() == TriggerPresentedEvent.Kind.MARK && kind != null &&
                (event.getPlayer() == null || event.getPlayer() == layer.view.findViewedPlayer())) {
                layer.marks.add(new Mark(event, kind, layer.view.getGameTime()));
            }
        }

        /**
         * Called when a rollback took back a predicted event the listener received ({@link Delivery#PREDICTED}), or changed it; the changed event
         * comes anew.
         * <p>
         * Drops the mark.
         *
         * @param event the event the listener received
         */
        @Override
        public void onRetracted(@NotNull TriggerPresentedEvent event) {
            GroundMarkLayer.this.marks.removeIf(mark -> mark.event == event);
        }

        /**
         * Called when the shown course jumped: after a restore to a confirmed tick, after ticks that ran without presentation such as the ticks of a
         * replay seek, and after the bus moved to another simulation. The events of the jump are not delivered; the listener rebuilds what it shows
         * from the game view.
         * <p>
         * Drops every mark.
         */
        @Override
        public void onResync() {
            GroundMarkLayer.this.marks.clear();
        }
    }

    private static int getAlpha(@NotNull GroundMark kind) {
        return switch (kind) {
            case WARNING, SHELL -> GROUND_ALPHA;
            case DANGER -> DANGER_ALPHA;
            case SAFE -> SAFE_ALPHA;
            case HELD -> HELD_ALPHA;
        };
    }


    private final @NotNull Canvas canvas;
    private final @NotNull GameView view;

    private final @NotNull Texture shell;
    private final @NotNull List<@NotNull Mark> marks;
    private final float @NotNull [] corners;

    private final @NotNull Subscription events;

    /**
     * Creates a {@link GroundMarkLayer} instance that hears the marks until it is closed.
     *
     * @param canvas the canvas the layer draws on
     * @param view   the read-only view of the game
     * @param pack   the resources of the game, which give the picture of the shell
     * @param events the presentation events of the game
     * @throws IOException if the picture cannot be read
     */
    public GroundMarkLayer(@NotNull Canvas canvas, @NotNull GameView view, @NotNull ResourceProvider pack, @NotNull PresentationEventBus events) throws IOException {
        Picture picture = pack.load(ResourceTypes.PICTURE, SHELL_PICTURE);
        int[] colors = new int[picture.getWidth() * picture.getHeight()];

        picture.getColor().copyValues(0, 0, picture.getWidth(), picture.getHeight(), colors, 0);

        this.canvas = canvas;
        this.view   = view;

        this.shell   = canvas.uploadTexture(picture.getWidth(), picture.getHeight(), colors, TextureSampling.LINEAR);
        this.marks   = new ArrayList<>();
        this.corners = new float[2 * CORNER_COUNT];

        this.events = events.addListener(TriggerPresentedEvent.TYPE, new MarkListener(), Delivery.PREDICTED);
    }


    /**
     * Draws the layer for a frame: the marks that show, in the order they were put.
     *
     * @param viewport the frame's viewport
     */
    @Override
    public void draw(@NotNull ViewTransform viewport) {
        int tick = this.view.getGameTime();

        this.marks.removeIf(mark -> tick >= mark.endTick || tick < mark.startTick);

        for (Mark mark : this.marks) {
            int color = this.getColor(mark);
            float thickness = mark.kind == GroundMark.HELD ? HELD_FRAME_THICKNESS : FRAME_THICKNESS;

            this.fillMark(viewport, mark, 1, color | getAlpha(mark.kind));

            if (mark.kind == GroundMark.WARNING || mark.kind == GroundMark.SHELL) {
                float share = (float) (tick - mark.startTick + 1) / (mark.endTick - mark.startTick);

                this.fillMark(viewport, mark, share, color | GROWING_ALPHA);
            }

            this.setCorners(viewport, mark.x - mark.width / 2, mark.y - mark.height / 2, mark.x + mark.width / 2, mark.y + mark.height / 2);
            this.canvas.drawQuadrilateral(this.corners, thickness * viewport.getZoom(), color | FRAME_ALPHA);
        }
    }

    /**
     * Draws the shells that fall on the marked areas, above everything on the ground.
     *
     * @param viewport the frame's viewport
     */
    public void drawShells(@NotNull ViewTransform viewport) {
        WorldProjection projection = viewport.getProjection();
        int tick = this.view.getGameTime();
        float scale = viewport.getZoom() * SHELL_SCALE;

        for (Mark mark : this.marks) {
            int left = mark.endTick - tick;

            if (mark.kind != GroundMark.SHELL || left <= 0 || left > FALL_TICKS) {
                continue;
            }

            float x = projection.toProjectedX(mark.x, mark.y);
            float y = projection.toProjectedY(mark.x, mark.y) - (float) FALL_HEIGHT * left / FALL_TICKS;

            try (CanvasState ignored = this.canvas.save()) {
                this.canvas.translate(viewport.toScreenX(x), viewport.toScreenY(y));
                this.canvas.rotate((float) Math.PI * HALF);
                this.canvas.drawTexture(this.shell, -this.shell.getWidth() * scale * HALF, -this.shell.getHeight() * scale * HALF,
                                        this.shell.getWidth() * scale, this.shell.getHeight() * scale, OPAQUE_WHITE);
            }
        }
    }

    private int getColor(@NotNull Mark mark) {
        return switch (mark.kind) {
            case WARNING -> WARNING_COLOR;
            case SHELL -> SHELL_COLOR;
            case DANGER -> DANGER_COLOR;
            case SAFE -> SAFE_COLOR;
            case HELD -> mark.owner != null ? this.view.getPlayerView(mark.owner).getColor() << Byte.SIZE : NO_OWNER_COLOR;
        };
    }

    /**
     * Fills a share of the area of a mark about its centre. The safe places in it are left out, unless the mark is one itself.
     */
    private void fillMark(@NotNull ViewTransform viewport, @NotNull Mark mark, float share, int color) {
        int halfWidth = Math.round(mark.width * share * HALF);
        int halfHeight = Math.round(mark.height * share * HALF);
        int firstMark = mark.kind == GroundMark.SAFE ? this.marks.size() : 0;

        this.fillArea(viewport, mark.x - halfWidth, mark.y - halfHeight, mark.x + halfWidth, mark.y + halfHeight, firstMark, color);
    }

    /**
     * Fills an area without the safe places among the marks from an index on, in the parts that are left above, below and beside each of them.
     */
    private void fillArea(@NotNull ViewTransform viewport, int left, int top, int right, int bottom, int firstMark, int color) {
        if (left >= right || top >= bottom) {
            return;
        }

        for (int index = firstMark; index < this.marks.size(); index++) {
            Mark mark = this.marks.get(index);
            int safeLeft = Math.max(left, mark.x - mark.width / 2);
            int safeTop = Math.max(top, mark.y - mark.height / 2);
            int safeRight = Math.min(right, mark.x + mark.width / 2);
            int safeBottom = Math.min(bottom, mark.y + mark.height / 2);

            if (mark.kind == GroundMark.SAFE && safeLeft < safeRight && safeTop < safeBottom) {
                this.fillArea(viewport, left, top, right, safeTop, index + 1, color);
                this.fillArea(viewport, left, safeBottom, right, bottom, index + 1, color);
                this.fillArea(viewport, left, safeTop, safeLeft, safeBottom, index + 1, color);
                this.fillArea(viewport, safeRight, safeTop, right, safeBottom, index + 1, color);

                return;
            }
        }

        this.setCorners(viewport, left, top, right, bottom);
        this.canvas.fillQuadrilateral(this.corners, color);
    }

    /**
     * Fills {@link #corners} with the screen positions of the corners of an area.
     */
    private void setCorners(@NotNull ViewTransform viewport, int left, int top, int right, int bottom) {
        WorldProjection projection = viewport.getProjection();

        for (int corner = 0; corner < CORNER_COUNT; corner++) {
            int x = corner == 1 || corner == 2 ? right : left;
            int y = corner >= 2 ? bottom : top;

            this.corners[2 * corner]     = viewport.toScreenX(projection.toProjectedX(x, y));
            this.corners[2 * corner + 1] = viewport.toScreenY(projection.toProjectedY(x, y));
        }
    }


    /**
     * Disposes resources: stops hearing the marks and releases the picture.
     */
    @Override
    public void close() {
        this.events.close();
        this.shell.close();
    }
}
