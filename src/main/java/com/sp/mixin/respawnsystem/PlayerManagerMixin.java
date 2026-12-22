package com.sp.mixin.respawnsystem;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.init.BackroomsLevels;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.Optional;

@Mixin(PlayerManager.class)
public class PlayerManagerMixin {

    @Shadow @Final private MinecraftServer server;

    @Unique ServerPlayerEntity targetPlayer;

    @Inject(method = "respawnPlayer", at = @At("HEAD"))
    private void setTargetPlayer(ServerPlayerEntity player, boolean alive, CallbackInfoReturnable<ServerPlayerEntity> cir){
        this.targetPlayer = player;
    }

    @Unique
    private BlockPos getCheckpointPos(ServerPlayerEntity player) {
        GlobalPos checkpoint = InitializeComponents.PLAYER.get(player).getCheckpoint();
        if (checkpoint != null && checkpoint.getDimension().equals(player.getWorld().getRegistryKey())) {
            return checkpoint.getPos();
        }
        return null;
    }

    @Redirect(method = "respawnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerPlayerEntity;getSpawnPointPosition()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos setSpawnPointPos(ServerPlayerEntity instance){
        // Level FUN: the death spot is a slide tube or a maze that gets torn down, so always the lobby
        if (targetPlayer.getWorld().getRegistryKey() == BackroomsLevels.FUN_WORLD_KEY) {
            return BlockPos.ofFloored(BackroomsLevels.FUN_BACKROOMS_LEVEL.getSpawnPos());
        }
        if(BackroomsLevels.isInBackrooms(targetPlayer.getWorld().getRegistryKey())) {
            BlockPos checkpointPos = getCheckpointPos(targetPlayer);
            if (checkpointPos != null) {
                return checkpointPos;
            }
            return targetPlayer.getLastDeathPos().isPresent() ? targetPlayer.getLastDeathPos().get().getPos() : instance.getSpawnPointPosition();
        }
        return instance.getSpawnPointPosition();
    }


    @Redirect(method = "respawnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getWorld(Lnet/minecraft/registry/RegistryKey;)Lnet/minecraft/server/world/ServerWorld;"))
    private @Nullable ServerWorld getCurrentWorld(MinecraftServer instance, RegistryKey<World> key){
        if(BackroomsLevels.isInBackrooms(targetPlayer.getWorld().getRegistryKey())) {
            return instance.getWorld(targetPlayer.getWorld().getRegistryKey());
        }

        return instance.getWorld(key);
    }



    @Redirect(method = "respawnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;findRespawnPosition(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/BlockPos;FZZ)Ljava/util/Optional;"))
    private Optional<Vec3d> respawn(ServerWorld world, BlockPos pos, float angle, boolean forced, boolean alive){
        if (targetPlayer.getWorld().getRegistryKey() == BackroomsLevels.FUN_WORLD_KEY) {
            return Optional.of(BackroomsLevels.FUN_BACKROOMS_LEVEL.getSpawnPos());
        }
        if(BackroomsLevels.isInBackrooms(targetPlayer.getWorld().getRegistryKey())) {
            BlockPos checkpointPos = getCheckpointPos(targetPlayer);
            if (checkpointPos != null) {
                return PlayerEntity.findRespawnPosition(world, checkpointPos, angle, forced, alive)
                    .or(() -> Optional.of(BlockPos.ofFloored(BackroomsLevels.getCurrentLevelsOrigin(world.getRegistryKey())).toCenterPos()));
            }
            if (targetPlayer.getLastDeathPos().isPresent()) {
                Vec3d lastDeathPos = targetPlayer.getLastDeathPos().get().getPos().toCenterPos();
                if(lastDeathPos.y < 0){
                    return Optional.of(BlockPos.ofFloored(BackroomsLevels.getCurrentLevelsOrigin(world.getRegistryKey())).toCenterPos());
                }
                return Optional.of(targetPlayer.getLastDeathPos().get().getPos().toCenterPos());
            }
        }
        return PlayerEntity.findRespawnPosition(world, pos, angle, forced, alive);
    }


    @ModifyArgs(method = "respawnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerPlayerEntity;refreshPositionAndAngles(DDDFF)V"))
    private void setSpawnAngle(Args args){
        if(BackroomsLevels.isInBackrooms(targetPlayer.getWorld().getRegistryKey())) {
            args.set(3, targetPlayer.getYaw());
            args.set(4, targetPlayer.getPitch());
        }
    }


    @ModifyArgs(method = "respawnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerPlayerEntity;setSpawnPoint(Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/util/math/BlockPos;FZZ)V"))
    private void respawn2(Args args){
        if(BackroomsLevels.isInBackrooms(targetPlayer.getWorld().getRegistryKey())) {
            ServerWorld currentWorld = this.server.getWorld(targetPlayer.getWorld().getRegistryKey());
            Optional<GlobalPos> lastDeathPos = targetPlayer.getLastDeathPos();

            if (currentWorld != null) {
                BlockPos checkpointPos = getCheckpointPos(targetPlayer);
                if (checkpointPos != null) {
                    args.set(0, currentWorld.getRegistryKey());
                    args.set(1, checkpointPos);
                    args.set(2, args.get(2));
                    args.set(3, args.get(3));
                    args.set(4, args.get(4));
                    return;
                }

                if (lastDeathPos.isPresent()) {
                    BlockPos pos = lastDeathPos.get().getPos();

                    if (pos.getY() < 0){
                        pos = BlockPos.ofFloored(BackroomsLevels.getCurrentLevelsOrigin(currentWorld.getRegistryKey()));
                    }

                    args.set(0, currentWorld.getRegistryKey());
                    args.set(1, pos);
                    args.set(2, args.get(2));
                    args.set(3, args.get(3));
                    args.set(4, args.get(4));
                }
            }
        }
    }

}
