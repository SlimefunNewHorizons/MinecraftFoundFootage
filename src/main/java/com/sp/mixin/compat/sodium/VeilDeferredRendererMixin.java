package com.sp.mixin.compat.sodium;

import com.sp.compat.RendererCompat;
import foundry.veil.api.client.render.deferred.VeilDeferredRenderer;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Veil turns its deferred renderer off whenever Sodium is loaded, because Sodium's terrain would not fill the
 * G-buffer. The mod's terrain does (see SodiumGBuffer), so it stays on; only a shader pack chosen in Iris (which
 * replaces the whole lighting) or Fabulous graphics turn it off.
 */
@Mixin(value = VeilDeferredRenderer.class, remap = false)
public class VeilDeferredRendererMixin {
    @Inject(method = "isSupported", at = @At("HEAD"), cancellable = true)
    private static void spb$supportedWithSodium(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(!MinecraftClient.isFabulousGraphicsOrBetter() && !RendererCompat.shaderPackInUse());
    }
}
