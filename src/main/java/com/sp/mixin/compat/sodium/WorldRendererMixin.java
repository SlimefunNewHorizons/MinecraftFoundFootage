package com.sp.mixin.compat.sodium;

import com.sp.compat.RendererCompat;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.render.BufferBuilderStorage;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris holds every entity and block entity back and draws them all together later, when Veil is already past its
 * opaque stage: they end up in the transparent buffer, with the light, the shading and the lamps of what is behind
 * them painted on top. So they are drawn here, right before Veil ends the opaque stage, and the entities before the
 * block entities, as the game does: a lamp drawn first would shine through whoever stands in front of it.
 */
// Same point as Veil's own hook, and below its priority (1000), so this one runs first
@Mixin(value = WorldRenderer.class, priority = 900)
public class WorldRendererMixin {
    @Shadow
    @Final
    private BufferBuilderStorage bufferBuilders;

    @Inject(method = "render", at = {
            @At(value = "CONSTANT", args = "stringValue=blockentities"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/OutlineVertexConsumerProvider;draw()V", shift = At.Shift.BEFORE)
    })
    private void spb$drawHeldBackEntities(MatrixStack matrices, float tickDelta, long limitTime, boolean renderBlockOutline, Camera camera, GameRenderer gameRenderer, LightmapTextureManager lightmapTextureManager, Matrix4f projectionMatrix, CallbackInfo ci) {
        if (RendererCompat.IRIS && VeilRenderSystem.renderer().getDeferredRenderer().isActive()) {
            this.bufferBuilders.getEntityVertexConsumers().draw();
        }
    }
}
