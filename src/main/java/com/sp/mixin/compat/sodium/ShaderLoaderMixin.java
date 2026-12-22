package com.sp.mixin.compat.sodium;

import com.sp.compat.sodium.SodiumGBuffer;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Sodium's terrain shaders fill the mod's G-buffer too (see SodiumGBuffer)
@Mixin(value = ShaderLoader.class, remap = false)
public class ShaderLoaderMixin {
    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true)
    private static void spb$writeGBuffer(Identifier name, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(SodiumGBuffer.patch(name.toString(), cir.getReturnValue()));
    }
}
