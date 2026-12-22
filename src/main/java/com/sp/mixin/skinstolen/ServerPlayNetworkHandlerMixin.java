package com.sp.mixin.skinstolen;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.cca_stuff.PlayerComponent;
import net.minecraft.network.packet.c2s.play.SpectatorTeleportC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
    @Shadow public ServerPlayerEntity player;

    //*The spectator menu would teleport you out of the body you are stuck watching from
    @Inject(method = "onSpectatorTeleport", at = @At("HEAD"), cancellable = true)
    private void noTeleportingAway(SpectatorTeleportC2SPacket packet, CallbackInfo ci) {
        PlayerComponent component = InitializeComponents.PLAYER.get(this.player);
        if (component.isFunDead() || component.hasBeenCaptured()) {
            ci.cancel();
        }
    }
}
