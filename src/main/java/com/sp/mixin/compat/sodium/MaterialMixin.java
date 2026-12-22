package com.sp.mixin.compat.sodium;

import com.sp.compat.sodium.SodiumGBuffer;
import com.sp.compat.sodium.SodiumMaterials;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Material.class, remap = false)
public class MaterialMixin implements SodiumMaterials.MaterialId {
    @Unique
    private int spb$id;

    @Override
    public void spb$setId(int id) {
        this.spb$id = id;
    }

    @Inject(method = "bits", at = @At("RETURN"), cancellable = true)
    private void spb$withId(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(SodiumGBuffer.withId(cir.getReturnValue(), this.spb$id));
    }
}
