package com.sp.cca_stuff;

import com.sp.SPBRevamped;
import com.sp.entity.custom.SkinWalkerEntity;
import com.sp.init.BackroomsLevels;
import com.sp.init.ModEntities;
import com.sp.init.ModSounds;
import com.sp.sounds.voicechat.BackroomsVoicechatPlugin;
import com.sp.world.events.AbstractEvent;
import com.sp.world.levels.BackroomsLevel;
import com.sp.world.levels.RouteChain;
import com.sp.world.levels.BackroomsLevelWithLights;
import com.sp.world.levels.custom.Level0BackroomsLevel;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ServerTickingComponent;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WorldEvents implements AutoSyncedComponent, ServerTickingComponent {
    private final World world;

    private AbstractEvent activeEvent;
    public int ticks;
    private int delay;

    private static final UUID nullUUID = UUID.randomUUID();
    private UUID activeSkinwalkerTarget;
    public SkinWalkerEntity activeSkinWalkerEntity;

    public boolean done;
    private int tick;

    public WorldEvents(World world) {
        this.world = world;
        this.ticks = 0;
        this.delay = 1800;
        this.activeSkinwalkerTarget = nullUUID;

        this.done = false;
    }

    public void setActiveEvent(AbstractEvent activeEvent) {
        this.activeEvent = activeEvent;
    }
    public AbstractEvent getActiveEvent() {
        return this.activeEvent;
    }

    public PlayerEntity getActiveSkinwalkerTarget() {
        if(this.activeSkinwalkerTarget == null || this.activeSkinwalkerTarget.equals(nullUUID)){
            return null;
        }
        return this.world.getPlayerByUuid(this.activeSkinwalkerTarget);
    }
    public void setActiveSkinwalkerTarget(UUID uuid) {
        this.activeSkinwalkerTarget = uuid;
        this.sync();
    }

    public void sync() {
        InitializeComponents.EVENTS.sync(this.world);
    }

    // The language the server owner picked with /skinwalkerlang, kept in the overworld's component. "auto" lets each
    // player read the lines in their own game language.
    private String serverLang = "auto";
    // The route every player shares (see BackroomsRoute), only used in the overworld's component
    private RouteChain routeChain = new RouteChain();

    public RouteChain getRouteChain() {
        return this.routeChain;
    }

    public String getServerLang() {
        return this.serverLang;
    }

    public void setServerLang(String serverLang) {
        this.serverLang = serverLang;
        this.sync();
    }

    @Override
    public void readFromNbt(NbtCompound tag) {
        for (BackroomsLevel level: BackroomsLevels.BACKROOMS_LEVELS) {
            if (this.world.getRegistryKey() == level.getWorldKey()) {
                level.readFromNbt(tag);
            }
        }

        if (tag.containsUuid("activeSkinwalkerTarget")) {
            this.activeSkinwalkerTarget = tag.getUuid("activeSkinwalkerTarget");
        } else {
            this.activeSkinwalkerTarget = null;
        }
        this.done = tag.getBoolean("skinwalkerDone");
        this.serverLang = tag.contains("serverLang") ? tag.getString("serverLang") : "auto";
        this.routeChain = RouteChain.readFromNbt(tag);
    }

    @Override
    public void writeToNbt(NbtCompound tag) {
        for (BackroomsLevel level: BackroomsLevels.BACKROOMS_LEVELS) {
            if (this.world.getRegistryKey() == level.getWorldKey()) {
                level.writeToNbt(tag);
            }
        }

        if (this.activeSkinwalkerTarget != null) {
            tag.putUuid("activeSkinwalkerTarget", this.activeSkinwalkerTarget);
        }
        tag.putBoolean("skinwalkerDone", this.done);
        tag.putString("serverLang", this.serverLang);
        this.routeChain.writeToNbt(tag);
    }

    @Override
    public void serverTick() {
        if (world != null && !world.getPlayers().isEmpty() && BackroomsLevels.isInBackrooms(world.getRegistryKey())) {
            ticks++;

            tickWorldEvents();
            //Start Looking for a player to take and take them when they're not talking and can't be seen
            tickSkinWalkerCapturing();

            shouldReleasePlayer();
        }

        shouldSync();
    }

    private void shouldReleasePlayer() {
        if (this.activeSkinWalkerEntity == null) {
            if (this.getActiveSkinwalkerTarget() != null) {
                ServerPlayerEntity target = (ServerPlayerEntity) this.getActiveSkinwalkerTarget();
                PlayerComponent targetComponent = InitializeComponents.PLAYER.get(target);

                if (targetComponent.hasBeenCaptured() || targetComponent.isBeingCaptured()) {
                    target.changeGameMode(GameMode.SURVIVAL);
                    targetComponent.setHasBeenCaptured(false);
                    targetComponent.setShouldBeMuted(false);
                    targetComponent.sync();
                    SPBRevamped.sendPersonalPlaySoundPacket(target, ModSounds.SKINWALKER_RELEASE, 1.0f, 1.0f);
                }

                this.activeSkinwalkerTarget = nullUUID;
            }

            return;
        }

        SkinWalkerComponent component = InitializeComponents.SKIN_WALKER.get(this.activeSkinWalkerEntity);

        if (!component.shouldBeginRelease()) {
            if (this.getActiveSkinwalkerTarget() != null) {
                ((ServerPlayerEntity) this.getActiveSkinwalkerTarget()).changeGameMode(GameMode.SPECTATOR);
                ((ServerPlayerEntity) this.getActiveSkinwalkerTarget()).setCameraEntity(this.activeSkinWalkerEntity);
            }

            return;
        }

        BackroomsLevels.getLevel(world).ifPresent((backroomsLevel -> {
            if (backroomsLevel instanceof Level0BackroomsLevel level0BackroomsLevel) {
                PlayerComponent targetComponent = InitializeComponents.PLAYER.get(this.getActiveSkinwalkerTarget());
                ServerPlayerEntity target = (ServerPlayerEntity) this.getActiveSkinwalkerTarget();
                tick++;

                if (this.tick == 1) {
                    level0BackroomsLevel.setLightState(BackroomsLevelWithLights.LightState.FLICKER);
                }

                if (this.tick == 80) {
                    level0BackroomsLevel.setLightState(BackroomsLevelWithLights.LightState.OFF);

                    targetComponent.setBeingReleased(true);
                    targetComponent.sync();

                    SPBRevamped.sendPersonalPlaySoundPacket(target, ModSounds.SKINWALKER_RELEASE, 1.0f, 1.0f);

                    target.changeGameMode(targetComponent.getPrevGameMode() != null ? targetComponent.getPrevGameMode() : GameMode.SURVIVAL);
                    target.setCameraEntity(target);

                    for (PlayerEntity player : this.world.getPlayers()) {
                        PlayerComponent playerComponent = InitializeComponents.PLAYER.get(player);
                        playerComponent.setFlashLightOn(false);
                        playerComponent.sync();
                    }
                    this.activeSkinWalkerEntity.discard();
                }

                if (this.tick >= 105) {
                    level0BackroomsLevel.setLightState(BackroomsLevelWithLights.LightState.ON);
                    targetComponent.setBeingReleased(false);
                    targetComponent.setHasBeenCaptured(false);
                    targetComponent.setShouldBeMuted(false);
                    targetComponent.sync();
                    this.activeSkinWalkerEntity = null;
                    //*So the next capture plays the whole release sequence again
                    this.tick = 0;
                }
            } else {
                //*Levels without the light sequence: give the body back right away
                ServerPlayerEntity target = (ServerPlayerEntity) this.getActiveSkinwalkerTarget();
                if (target != null) {
                    PlayerComponent targetComponent = InitializeComponents.PLAYER.get(target);
                    targetComponent.setBeingCaptured(false);
                    targetComponent.setHasBeenCaptured(false);
                    targetComponent.setShouldBeMuted(false);
                    targetComponent.sync();

                    SPBRevamped.sendPersonalPlaySoundPacket(target, ModSounds.SKINWALKER_RELEASE, 1.0f, 1.0f);

                    target.changeGameMode(targetComponent.getPrevGameMode() != null ? targetComponent.getPrevGameMode() : GameMode.SURVIVAL);
                    target.setCameraEntity(target);
                }

                this.activeSkinWalkerEntity.discard();
                this.activeSkinWalkerEntity = null;
            }
        }));
    }

    private void tickSkinWalkerCapturing() {
        if (!(BackroomsLevels.getLevel(world).orElse(BackroomsLevels.OVERWORLD_REPRESENTING_BACKROOMS_LEVEL) instanceof Level0BackroomsLevel level0BackroomsLevel)) {
            return;
        }

        if (level0BackroomsLevel.getIntercomCount() < 2 || world.getPlayers().size() <= 1) {
            return;
        }

        if (done || this.world.getRegistryKey() != BackroomsLevels.LEVEL0_WORLD_KEY) {
            return;
        }

        if(this.activeSkinWalkerEntity != null){
            return;
        }
        //Thank goodness for https://stackoverflow.com/questions/2776176/get-minvalue-of-a-mapkey-double
        Map.Entry<UUID, Float> min = null;
        for (Map.Entry<UUID, Float> entry : BackroomsVoicechatPlugin.speakingTime.entrySet()) {
            PlayerEntity p = this.world.getPlayerByUuid(entry.getKey());
            if (p != null && p.isAlive()) {
                if (min == null || min.getValue() > entry.getValue()) {
                    min = entry;
                }
            }
        }

        if (min != null) {
            PlayerEntity target = this.world.getPlayerByUuid(min.getKey());
            if (target != null && target.isAlive()) {
                this.setActiveSkinwalkerTarget(target.getUuid());
            }
        }

        if (this.getActiveSkinwalkerTarget() == null) {
            return;
        }

        PlayerEntity target = this.getActiveSkinwalkerTarget();
        PlayerComponent targetComponent = InitializeComponents.PLAYER.get(target);

        if (targetComponent.isSpeaking()) {
            return;
        }

        List<PlayerEntity> playerEntityList = target.getWorld().getPlayers(
                TargetPredicate.DEFAULT
                        .ignoreDistanceScalingFactor()
                        .ignoreVisibility()
                        .setBaseMaxDistance(50)
                        .setPredicate(EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR::test),
                target,
                target.getBoundingBox().expand(50));

        boolean seen = false;
        for (PlayerEntity player : playerEntityList) {
            if (player != target) {
                PlayerComponent playerComponent = InitializeComponents.PLAYER.get(player);
                if (playerComponent.canSeeActiveSkinWalkerTarget()) {
                    seen = true;
                    break;
                }
            }
        }

        if (seen) {
            return;
        }
        //Take em
        SkinWalkerEntity skinWalkerEntity = ModEntities.SKIN_WALKER_ENTITY.create(this.world);
        if (skinWalkerEntity == null) {
            return;
        }

        skinWalkerEntity.refreshPositionAndAngles(target.getX(), target.getY(), target.getZ(), target.getYaw(), target.getPitch());
        skinWalkerEntity.setVelocity(target.getVelocity());
        this.world.spawnEntity(skinWalkerEntity);
        this.activeSkinWalkerEntity = skinWalkerEntity;

        targetComponent.setPrevGameMode(((ServerPlayerEntity) target).interactionManager.getGameMode());
        targetComponent.setBeingCaptured(true);
        targetComponent.setHasBeenCaptured(true);
        targetComponent.setShouldBeMuted(true);
        targetComponent.sync();

        ((ServerPlayerEntity) target).changeGameMode(GameMode.SPECTATOR);
        ((ServerPlayerEntity) target).setCameraEntity(skinWalkerEntity);
        this.done = true;
        this.sync();
    }

    private void tickWorldEvents() {
        if (activeEvent == null) {
            this.delay--;
            if (this.delay > 0) {
                return;
            }

            this.delay = 0;

            Optional<BackroomsLevel> currentDimension = BackroomsLevels.getLevel(world);

            if (currentDimension.isEmpty()) {
                return;
            }

            this.activeEvent = currentDimension.get().getRandomEvent(world);
            activeEvent.init(this.world);
            ticks = 0;
            this.delay = currentDimension.get().nextEventDelay();

            return;
        }

        if (activeEvent.duration() <= ticks) {
            activeEvent.finish(this.world);
            if (activeEvent.isDone()) activeEvent = null;
        } else {
            activeEvent.ticks(ticks, this.world);
        }
    }

    private void shouldSync() {
        boolean sync = false;

        //*Only this world's levels: asking another level would clear its flag without syncing its world
        for (BackroomsLevel backroomsLevel : BackroomsLevels.BACKROOMS_LEVELS) {
            if (backroomsLevel.getWorldKey() == this.world.getRegistryKey() && backroomsLevel.shouldSync()) {
                sync = true;
            }
        }

        if (sync){
            this.sync();
        }
    }
}
