package com.sp.entity.custom;

import com.sp.init.BackroomsLevels;
import com.sp.init.ModSounds;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.World;

/**
 * A coin floating in the FUN maze. Walking through it adds it to the round's shared counter; it is never an item.
 * Coins are not saved: a round never survives a restart.
 */
public class FunCoinEntity extends Entity {
    public static final double PICKUP_RADIUS = 1.0;

    public FunCoinEntity(EntityType<?> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) return;

        FunBackroomsLevel fun = (FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL;
        for (PlayerEntity player : this.getWorld().getPlayers()) {
            if (player.squaredDistanceTo(this.getPos().add(0, -0.5, 0)) <= PICKUP_RADIUS * PICKUP_RADIUS * 2.25
                    && fun.round().canSlide(player.getUuid())) {
                fun.collectCoin();
                this.getWorld().playSound(null, this.getBlockPos(), ModSounds.FUN_COIN, SoundCategory.PLAYERS, 1.0f, 1.0f);
                this.discard();
                return;
            }
        }
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    protected void initDataTracker() {
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
