package com.sp.mixin;

import com.sp.SPBRevampedClient;
import com.sp.render.camera.CatchCutscene;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void cameraShake(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        CatchCutscene.View caught = SPBRevampedClient.getCutsceneManager().catchCutscene.view();
        if (caught != null) {
            this.setPos(caught.position());
            this.setRotation(caught.yaw(), caught.pitch());
        } else if (SPBRevampedClient.shouldRenderCameraEffect()) {
            SPBRevampedClient.getCameraShake().tick((Camera) (Object) this);
        }
    }

}
