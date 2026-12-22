package com.sp.mixin;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.cca_stuff.PlayerComponent;
import com.sp.cca_stuff.WorldEvents;
import com.sp.entity.custom.SlideSeatEntity;
import com.sp.init.BackroomsLevels;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends Entity {

    protected PlayerEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;noClip:Z", ordinal = 0, shift = At.Shift.AFTER))
    private void enableNoclip(CallbackInfo ci) {
        PlayerComponent playerComponent = InitializeComponents.PLAYER.get(this);

        if (playerComponent.shouldNoClip()) {
            this.noClip = playerComponent.shouldNoClip();
        }
    }

    // Nothing hurts down a FUN slide (only /kill and the void still do)
    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void safeOnSlide(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (this.getVehicle() instanceof SlideSeatEntity && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(true);
        }
    }

    // No sneaking off a FUN slide: the seat would only pull the player back on every tick
    @Inject(method = "shouldDismount", at = @At("HEAD"), cancellable = true)
    private void stayOnSlide(CallbackInfoReturnable<Boolean> cir) {
        if (this.getVehicle() instanceof SlideSeatEntity) {
            cir.setReturnValue(false);
        }
    }

    // Potential fix for: https://github.com/SpacePotatoee/MinecraftFoundFootage/issues/85
    // IDK tho. I am just throwing shit at the wall to see what sticks.
    @Inject(method = "onDeath", at = @At("HEAD"))
    public void onDeath(DamageSource damageSource, CallbackInfo ci) {
        PlayerComponent playerComponent = InitializeComponents.PLAYER.get(this);

        PlayerEntity player = (PlayerEntity) (Object) this;

        WorldEvents events = InitializeComponents.EVENTS.get(player.getWorld());

        if (damageSource.isOf(DamageTypes.OUT_OF_WORLD)) {
            BackroomsLevels.getLevel(player.getWorld()).ifPresent(backroomsLevel -> {
                player.setPosition(backroomsLevel.getSafeSpawnPos());
            });
        }

        boolean targetingThisPlayer = events.activeSkinWalkerEntity != null && events.activeSkinWalkerEntity.getTarget() == player;
        if (playerComponent.hasBeenCaptured() || playerComponent.isBeingCaptured() || targetingThisPlayer) {
            if (this.getWorld() instanceof ServerWorld) {
                ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;

                serverPlayer.setCameraEntity(serverPlayer);
            }

            if (events.activeSkinWalkerEntity != null) {
                events.activeSkinWalkerEntity.discard();
                events.activeSkinWalkerEntity = null;
            }

            playerComponent.setBeingCaptured(false);
            playerComponent.setBeingReleased(false);
            playerComponent.setShouldNoClip(false);
            playerComponent.setHasBeenCaptured(false);
            playerComponent.setShouldBeMuted(false);
            playerComponent.sync();
        }
    }
}
