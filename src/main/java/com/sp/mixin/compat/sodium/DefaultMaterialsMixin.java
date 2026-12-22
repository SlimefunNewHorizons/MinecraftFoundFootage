package com.sp.mixin.compat.sodium;

import com.sp.compat.sodium.SodiumMaterials;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DefaultMaterials.class, remap = false)
public class DefaultMaterialsMixin {
    // Sodium only knows the vanilla layers and throws on the mod's own (PBR, Poolrooms sky): draw them as solid
    @Inject(method = "forRenderLayer", at = @At("HEAD"), cancellable = true)
    private static void spb$customLayers(RenderLayer layer, CallbackInfoReturnable<Material> cir) {
        if (SodiumMaterials.isCustomLayer(layer)) {
            cir.setReturnValue(DefaultMaterials.SOLID);
        }
    }

    // The block's material id rides along to the shader
    @Inject(method = "forBlockState", at = @At("RETURN"), cancellable = true)
    private static void spb$blockId(BlockState state, CallbackInfoReturnable<Material> cir) {
        cir.setReturnValue(SodiumMaterials.forBlock(cir.getReturnValue(), state));
    }
}
