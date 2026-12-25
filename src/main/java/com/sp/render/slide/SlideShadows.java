package com.sp.render.slide;

import com.sp.world.fun.SlidePath;
import com.sp.world.fun.SlideScene;
import com.sp.world.generation.PieceStates;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockView;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells the shader of the lamps which blocks of the level a slide goes through stop their light. The shadow map of
 * Level 0 only works at the height of that level, and draws the world once more every frame.
 */
public final class SlideShadows {
    private static final Map<String, CompletableFuture<int[]>> COLUMNS = new ConcurrentHashMap<>();
    // The level in the texture: a pixel for every column of blocks, a bit of its color for every block
    private static String shown;
    private static NativeImageBackedTexture texture;

    private SlideShadows() {}

    /**
     * Call with the shader of any kind of light, before it is used.
     */
    public static void prepare(ShaderProgram shader) {
        SlidePath.Stretch level = SlideTubeRenderer.levelAhead();
        // Reading a level takes a while: never in the middle of a frame
        CompletableFuture<int[]> columns = level == null ? null : COLUMNS.computeIfAbsent(level.level(), name -> CompletableFuture.supplyAsync(
                () -> SlideScene.of(name).columns(piece -> PieceStates.resolve(piece).isOpaqueFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN)),
                Util.getMainWorkerExecutor()));
        if (columns == null || !columns.isDone()) {
            shader.setVector("SlideSize", 0F, 0F, 0F);
            return;
        }
        SlideScene.Plan plan = level.plan();
        if (!level.level().equals(shown)) {
            if (texture != null) texture.close();
            NativeImage image = new NativeImage(plan.length(), plan.width(), false);
            int[] bits = columns.join();
            for (int i = 0; i < bits.length; i++) image.setColor(i % plan.length(), i / plan.length(), bits[i]);
            texture = new NativeImageBackedTexture(image);
            shown = level.level();
        }
        shader.addSampler("SlideBlocks", texture.getGlId());
        shader.setVector("SlideCorner", level.corner().getX(), level.corner().getY(), level.corner().getZ());
        shader.setVector("SlideSize", plan.length(), plan.height(), plan.width());
    }
}
