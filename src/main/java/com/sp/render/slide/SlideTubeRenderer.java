package com.sp.render.slide;

import com.sp.SPBRevamped;
import com.sp.entity.client.model.BoneBuffers;
import com.sp.entity.custom.SlideSeatEntity;
import com.sp.render.RenderLayers;
import com.sp.world.fun.SlidePath;
import com.sp.world.fun.SlideScene;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Draws the tube of a FUN slide around whoever rides it on this computer; nobody else is in there. With the world and
 * not as the look of the seat: the game leaves out entities whose piece of the world is still loading, and the rider
 * goes through a new one every second. The lights run ahead of the rider.
 */
public final class SlideTubeRenderer {
    private static final int BEHIND = 3, AHEAD = 16;
    // Ticks the lights take to come on after the dark start, and to go out at the bottom
    private static final float LIGHTS_ON = 24, LIGHTS_OUT = 10;
    private static final Identifier GLASS = new Identifier(SPBRevamped.MOD_ID, "textures/entity/slide/glass.png");

    private final BoneBuffers buffers = new BoneBuffers();
    private SlidePath.Ride ride;
    private SlideTubeMesh mesh;

    private SlideTubeRenderer() {}

    /**
     * Call during client init.
     */
    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(new SlideTubeRenderer()::render);
    }

    /**
     * Whether the player of this computer is going down a slide, in or on the way to a dark level.
     */
    public static boolean isDark() {
        SlidePath.Stretch level = levelAhead();
        return level != null && SlideScene.isDark(level.level());
    }

    /**
     * The level that player is in or on the way to on a slide; null after the last, or on no slide.
     */
    public static SlidePath.Stretch levelAhead() {
        double step = tubeStep();
        return step < 0 ? null : ((SlideSeatEntity) MinecraftClient.getInstance().player.getVehicle()).ride().levelAt(step);
    }

    /**
     * How near it is, 0 to 1 (see {@link SlidePath.Ride#nearness}).
     */
    public static float nearness() {
        double step = tubeStep();
        return step < 0 ? 0 : ((SlideSeatEntity) MinecraftClient.getInstance().player.getVehicle()).ride().nearness(step);
    }

    private static double tubeStep() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && client.player.getVehicle() instanceof SlideSeatEntity seat ? seat.tubeStep(client.getTickDelta()) : -1;
    }

    private void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !(client.player.getVehicle() instanceof SlideSeatEntity seat)) {
            this.buffers.close();
            this.ride = null;
            this.mesh = null;
            return;
        }
        // There is no getting off halfway down, whatever the game says
        client.inGameHud.setOverlayMessage(Text.empty(), false);
        double step = seat.tubeStep(context.tickDelta());
        if (step < 0) return;
        if (seat.ride() != this.ride) {
            this.ride = seat.ride();
            this.buffers.close();
            this.mesh = new SlideTubeMesh(this.ride);
        }

        MatrixStack matrices = context.matrixStack();
        matrices.push();
        Vec3d origin = this.mesh.origin().subtract(context.camera().getPos());
        matrices.translate(origin.x, origin.y, origin.z);
        double here = this.mesh.segmentAt(step);
        float on = (float) MathHelper.clamp(Math.min(0.3 + step / LIGHTS_ON, (this.ride.points().size() - step) / LIGHTS_OUT), 0, 1);
        int first = Math.max(0, (int) here - BEHIND), last = Math.min(this.mesh.size() - 1, (int) here + AHEAD);
        Identifier texture = new Identifier(SPBRevamped.MOD_ID, "textures/entity/slide/tube_" + seat.color().name().toLowerCase(Locale.ROOT) + ".png");
        this.layer(context, RenderLayer.getEntityCutoutNoCull(texture), texture, matrices.peek(), draw -> {
            for (int i = first; i <= last; i++) {
                // Waves of light that run down the tube, a little faster than the rider
                double wave = 0.5 + 0.5 * Math.cos(MathHelper.TAU * (i / 5.0 - (seat.age + context.tickDelta()) / 16.0));
                SlideTubeMesh.Segment segment = this.mesh.segment(i);
                draw.accept(segment.tube(), segment.glass().length > 0 ? on : on * (float) (0.62 + 0.38 * wave * wave));
                draw.accept(segment.lamps(), on * (float) (0.75 + 0.25 * wave));
            }
        });
        // From the far end to the near one
        this.layer(context, BoneBuffers.usable() ? RenderLayers.getSlideGlass(GLASS) : RenderLayer.getEntityTranslucentEmissive(GLASS), GLASS, matrices.peek(), draw -> {
            for (int i = last; i >= first; i--) draw.accept(this.mesh.segment(i).glass(), 1F);
        });
        matrices.pop();
    }

    private void layer(WorldRenderContext context, RenderLayer layer, Identifier texture, MatrixStack.Entry entry, Consumer<BiConsumer<float[], Float>> pieces) {
        boolean direct = BoneBuffers.usable();
        if (direct) {
            layer.startDrawing();
            // So close to the eyes its pixels would show
            MinecraftClient.getInstance().getTextureManager().getTexture(texture).setFilter(true, false);
        }
        pieces.accept((quads, bright) -> {
            if (quads.length > 0) this.draw(quads, bright, direct, layer, context.consumers(), entry);
        });
        if (direct) {
            VertexBuffer.unbind();
            layer.endDrawing();
        } else if (context.consumers() instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(layer);
        }
    }

    private void draw(float[] quads, float bright, boolean direct, RenderLayer layer, VertexConsumerProvider consumers, MatrixStack.Entry entry) {
        if (direct) {
            this.buffers.look(LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, bright, bright, bright, 1);
            this.buffers.draw(quads, entry.getPositionMatrix());
        } else {
            emit(quads, entry, consumers.getBuffer(layer), bright);
        }
    }

    private static void emit(float[] d, MatrixStack.Entry entry, VertexConsumer vertices, float bright) {
        Vector4f p = new Vector4f();
        Vector3f n = new Vector3f();
        for (int i = 0; i < d.length; i += 8) {
            entry.getPositionMatrix().transform(p.set(d[i] / 16, d[i + 1] / 16, d[i + 2] / 16, 1));
            entry.getNormalMatrix().transform(n.set(d[i + 5], d[i + 6], d[i + 7]));
            vertices.vertex(p.x, p.y, p.z, bright, bright, bright, 1, d[i + 3], d[i + 4], OverlayTexture.DEFAULT_UV,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, n.x, n.y, n.z);
        }
    }
}
