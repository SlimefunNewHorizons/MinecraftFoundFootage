package com.sp.world.fun;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.cca_stuff.PlayerComponent;
import com.sp.init.BackroomsLevels;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.SetCameraEntityS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameMode;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dying in Level FUN: the player is not killed, they become a spectator locked inside a teammate who is still
 * alive, with no voice and no chat, until the round ends.
 */
public final class FunDeath {
    private FunDeath() {}

    private static FunBackroomsLevel fun() {
        return (FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL;
    }

    public static void onCaught(ServerWorld world, ServerPlayerEntity player) {
        FunRound round = fun().round();
        if (!round.canSlide(player.getUuid())) return;
        round.markDead(player.getUuid());

        PlayerComponent component = InitializeComponents.PLAYER.get(player);
        component.setPrevGameMode(player.interactionManager.getGameMode());
        component.setShouldBeMuted(true);
        component.setFunDead(true);
        component.sync();
        player.changeGameMode(GameMode.SPECTATOR);
        watch(world, player);
        fun().justChanged();

        if (round.allDead()) {
            fun().restart(world);
        }
    }

    /**
     * Back to playing: their own body, their game mode, their voice.
     */
    public static void restore(ServerPlayerEntity player) {
        PlayerComponent component = InitializeComponents.PLAYER.get(player);
        boolean wasDead = component.isFunDead();
        component.setFunDead(false);
        component.setShouldBeMuted(false);
        component.sync();
        fun().round().revive(player.getUuid());
        if (wasDead) {
            player.setCameraEntity(player);
            player.changeGameMode(component.getPrevGameMode() != null ? component.getPrevGameMode() : GameMode.SURVIVAL);
        }
    }

    /**
     * Keeps every dead player inside a teammate who is alive, moving on when that teammate dies. Dead players whose
     * round is over (a restart, a reconnection after the reset) get their body back in the lobby.
     */
    public static void tick(ServerWorld world) {
        FunRound round = fun().round();
        List<UUID> alive = world.getPlayers().stream().map(Entity::getUuid).filter(uuid -> round.alive().contains(uuid)).toList();
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            if (!InitializeComponents.PLAYER.get(player).isFunDead()) continue;
            if (!round.isDead(player.getUuid())) {
                restore(player);
                fun().sendToLobby(player);
                continue;
            }
            UUID current = player.getCameraEntity() instanceof ServerPlayerEntity watched && watched != player ? watched.getUuid() : null;
            Optional<UUID> target = FunSpectate.pickTarget(alive, player.getUuid(), current);
            if (target.isEmpty()) continue;
            ServerPlayerEntity teammate = world.getServer().getPlayerManager().getPlayer(target.get());
            if (teammate == null) continue;
            if (!target.get().equals(current)) {
                player.setCameraEntity(teammate);
            } else if (world.getTime() % 20 == 0) {
                // The client may have lost it (a cutscene ending late, lag): tell it again
                player.networkHandler.sendPacket(new SetCameraEntityS2CPacket(teammate));
            }
        }
    }

    private static void watch(ServerWorld world, ServerPlayerEntity player) {
        FunRound round = fun().round();
        List<UUID> alive = world.getPlayers().stream().map(Entity::getUuid).filter(uuid -> round.alive().contains(uuid)).toList();
        FunSpectate.pickTarget(alive, player.getUuid(), null)
                .map(uuid -> world.getServer().getPlayerManager().getPlayer(uuid))
                .ifPresent(player::setCameraEntity);
    }
}
