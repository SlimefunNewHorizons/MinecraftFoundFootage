package com.sp.render.slide;

import com.sp.SPBRevamped;
import com.sp.entity.client.model.BoneBuffers;
import com.sp.entity.custom.SlideSeatEntity;
import com.sp.world.fun.SlideCamera;
import com.sp.world.fun.SlidePath;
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

import java.util.List;
import java.util.Locale;

/**
 * Draws the tube of a FUN slide around whoever rides it on this computer; nobody else is in there. With the world and
 * not as the look of the seat: the game leaves out entities whose piece of the world is still loading, and the rider
 * goes through a new one every second. The lights run ahead of the rider, and go down at the stops, where the view is
 * outside.
 */
public final class SlideTubeRenderer {
    private static final int BEHIND = 3, AHEAD = 16;
    // Ticks the lights take to come on after the dark start, and to go out at the bottom
    private static final float LIGHTS_ON = 24, LIGHTS_OUT = 10;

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

    private void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !(client.player.getVehicle() instanceof SlideSeatEntity seat)) return;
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
        Identifier texture = new Identifier(SPBRevamped.MOD_ID, "textures/entity/slide/tube_" + seat.color().name().toLowerCase(Locale.ROOT) + ".png");
        RenderLayer layer = RenderLayer.getEntityCutoutNoCull(texture);
        boolean direct = BoneBuffers.usable();
        if (direct) {
            layer.startDrawing();
            // So close to the eyes its pixels would show
            client.getTextureManager().getTexture(texture).setFilter(true, false);
        }

        double here = this.mesh.segmentAt(step);
        float on = (float) MathHelper.clamp(Math.min(0.3 + step / LIGHTS_ON, (this.ride.points().size() - step) / LIGHTS_OUT), 0, 1);
        float dim = on * (1 - 0.6F * SlideCamera.at(this.ride, step).lookWeight());
        List<SlideTubeMesh.Segment> segments = this.mesh.segments();
        int last = Math.min(segments.size() - 1, (int) here + AHEAD);
        for (int i = Math.max(0, (int) here - BEHIND); i <= last; i++) {
            // Waves of light that run down the tube, a little faster than the rider
            double wave = 0.5 + 0.5 * Math.cos(MathHelper.TAU * (i / 5.0 - (seat.age + context.tickDelta()) / 16.0));
            this.draw(segments.get(i).tube(), dim * (float) (0.62 + 0.38 * wave * wave), direct, layer, context.consumers(), matrices.peek());
            this.draw(segments.get(i).lamps(), on * (float) (0.75 + 0.25 * wave), direct, layer, context.consumers(), matrices.peek());
        }
        if (direct) {
            VertexBuffer.unbind();
            layer.endDrawing();
        } else if (context.consumers() instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(layer);
        }
        matrices.pop();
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
