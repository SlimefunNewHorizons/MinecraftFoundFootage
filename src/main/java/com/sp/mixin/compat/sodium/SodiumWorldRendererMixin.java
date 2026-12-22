package com.sp.mixin.compat.sodium;

import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.fabric.ext.LevelRendererExtension;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Veil's render stage after each terrain layer, as Veil's own Sodium mixin does it, for the current Sodium
// signature (see VeilSodiumCanceller)
@Mixin(value = SodiumWorldRenderer.class, remap = false)
public class SodiumWorldRendererMixin {
    @Inject(method = "drawChunkLayer", at = @At("TAIL"))
    private void spb$veilRenderStage(RenderLayer layer, ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
        MatrixStack stack = new MatrixStack();
        stack.peek().getPositionMatrix().set(matrices.modelView());
        ((LevelRendererExtension) MinecraftClient.getInstance().worldRenderer).veil$renderStage(layer, stack, RenderSystem.getProjectionMatrix());
    }
}
