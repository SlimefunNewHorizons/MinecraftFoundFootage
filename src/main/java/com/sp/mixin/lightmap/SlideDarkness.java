package com.sp.mixin.lightmap;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.sp.render.slide.SlideTubeRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightmapTextureManager.class)
public class SlideDarkness {

    //It is never quite dark in FUN, but some of the levels its slides go through have no other light than their lamps
    @ModifyExpressionValue(method = "getBrightness", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/dimension/DimensionType;ambientLight()F"))
    private static float darkOnTheSlide(float ambient) {
        return SlideTubeRenderer.isDark() ? 0 : ambient;
    }

}
