package com.sp.mixin.compat.sodium;

import com.sp.SPBRevampedClient;
import com.sp.init.BackroomsLevels;
import com.sp.render.ShadowMapRenderer;
import foundry.veil.api.client.render.VeilRenderSystem;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import me.jellysquid.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL20;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The few values of the mod's terrain look that Sodium's shader does not get by itself (see SodiumGBuffer)
@Mixin(value = ShaderChunkRenderer.class, remap = false)
public class ShaderChunkRendererMixin {
    @Shadow
    protected GlProgram<ChunkShaderInterface> activeProgram;

    @Inject(method = "begin", at = @At("RETURN"))
    private void spb$uniforms(TerrainRenderPass pass, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        if (this.activeProgram == null || world == null) return;
        int program = this.activeProgram.handle();

        int poolrooms = GL20.glGetUniformLocation(program, "spb_Poolrooms");
        if (poolrooms >= 0) GL20.glUniform1i(poolrooms, world.getRegistryKey() == BackroomsLevels.POOLROOMS_WORLD_KEY ? 1 : 0);

        int deferred = GL20.glGetUniformLocation(program, "spb_Deferred");
        if (deferred >= 0) GL20.glUniform1i(deferred, VeilRenderSystem.renderer().getDeferredRenderer().isActive() ? 1 : 0);
        int translucent = GL20.glGetUniformLocation(program, "spb_Translucent");
        if (translucent >= 0) GL20.glUniform1i(translucent, pass == DefaultTerrainRenderPasses.TRANSLUCENT ? 1 : 0);
        int shadow = GL20.glGetUniformLocation(program, "spb_Shadow");
        if (shadow >= 0) GL20.glUniform1i(shadow, ShadowMapRenderer.isRenderingShadowMap() ? 1 : 0);
        int warp = GL20.glGetUniformLocation(program, "spb_WarpAngle");
        if (warp >= 0) GL20.glUniform1f(warp, SPBRevampedClient.shouldRenderCameraEffect() ? SPBRevampedClient.getWarpTimer(world) : 0);

        int camera = GL20.glGetUniformLocation(program, "spb_CameraPos");
        if (camera >= 0) {
            Vec3d pos = client.gameRenderer.getCamera().getPos();
            GL20.glUniform3f(camera, (float) pos.x, (float) pos.y, (float) pos.z);
        }
    }
}
