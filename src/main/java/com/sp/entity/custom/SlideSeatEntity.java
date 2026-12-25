package com.sp.entity.custom;

import com.sp.SPBRevamped;
import com.sp.init.BackroomsLevels;
import com.sp.init.ModSounds;
import com.sp.world.fun.FunLobbyLayout;
import com.sp.world.fun.SlideColor;
import com.sp.world.fun.SlidePath;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * What a player rides down a FUN slide: an invisible seat. It first goes {@link SlidePath#ENTRY_TICKS} ticks into
 * the dark mouth of the slide in the lobby, then jumps (under a short black screen) to the real tube, which starts
 * just as dark, follows the {@link SlidePath.Ride} one point per tick and, at the bottom, drops the rider somewhere in
 * the maze. Colour, step and the levels shown are synced, so the client works out the same ride for its camera.
 * <p>
 * The ride points are where the rider's eyes go: the middle of the tube, the only place sure to be air. On the client
 * the seat follows the path itself, a point per tick, instead of the position packets, which come in unevenly and make
 * the ride stutter; the rider's look turns and tilts with the tube.
 */
public class SlideSeatEntity extends Entity {
    public static final int TELEPORT_BLACK_TICKS = 6;
    /**
     * Height of a standing player's eyes over their feet.
     */
    public static final double EYE = 1.62;
    // Players sit 0.35 under their seat (PlayerEntity#getHeightOffset): this puts their eyes on the seat itself
    private static final double MOUNT_OFFSET = -(EYE - 0.35);
    // A turn bigger than this in one tick is the jump to the tube, not a curve
    private static final float MAX_FOLLOW_TURN = 30;
    // Between the levels the tube goes over the edge of a dive at once; the last stretch is gentler
    private static final float MAX_TILT_CHANGE = 6, LAST_TILT_CHANGE = 2.5F;
    private static final float MAX_FOV_BOOST = 0.15F;
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(SlideSeatEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> STEP = DataTracker.registerData(SlideSeatEntity.class, TrackedDataHandlerRegistry.INTEGER);
    // The ids of the levels the tube goes through, joined by commas, in order
    private static final TrackedData<String> LEVELS = DataTracker.registerData(SlideSeatEntity.class, TrackedDataHandlerRegistry.STRING);

    // The player entity itself, not its UUID: after a respawn the UUID belongs to a new entity that must stay off
    @Nullable
    private ServerPlayerEntity rider;
    private boolean preview;

    // Client: the point of the ride shown this tick (-1 before the first), and the look turns still to hand to the rider
    private int shown = -1;
    private float tilt;
    private float pendingYaw;
    private float pendingPitch;
    private float fovBoost;
    private float prevFovBoost;

    public SlideSeatEntity(EntityType<?> type, World world) {
        super(type, world);
        this.setNoGravity(true);
        this.noClip = true;
    }

    public void start(SlideColor color, ServerPlayerEntity player, List<String> levels) {
        this.dataTracker.set(COLOR, color.ordinal());
        this.dataTracker.set(STEP, 0);
        this.dataTracker.set(LEVELS, String.join(",", levels));
        this.rider = player;
    }

    /**
     * A preview ride (the /animation command) ends back in the lobby, not in the maze.
     */
    public void setPreview(boolean preview) {
        this.preview = preview;
    }

    public SlideColor color() {
        return SlideColor.values()[this.dataTracker.get(COLOR)];
    }

    public int step() {
        return this.dataTracker.get(STEP);
    }

    public List<String> levels() {
        String levels = this.dataTracker.get(LEVELS);
        return levels.isEmpty() ? List.of() : Arrays.asList(levels.split(","));
    }

    public SlidePath.Ride ride() {
        return SlidePath.ride(this.color(), this.levels());
    }

    /**
     * Client: how far into the tube the camera is this frame, in ticks (negative while still in the lobby).
     */
    public double tubeStep(float tickDelta) {
        return Math.max(0, this.shown) - 1 + tickDelta - SlidePath.ENTRY_TICKS;
    }

    /**
     * Client: how much wider the view gets with the speed, 0 to {@link #MAX_FOV_BOOST}.
     */
    public float fovBoost(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.prevFovBoost, this.fovBoost);
    }

    private int length() {
        return SlidePath.ENTRY_TICKS + this.ride().points().size();
    }

    // Where the eyes are at step i of the whole ride: the entry in the lobby, then the tube
    private Vec3d point(int i) {
        return i < SlidePath.ENTRY_TICKS ? SlidePath.entry(this.color()).get(i) : this.ride().points().get(i - SlidePath.ENTRY_TICKS);
    }

    private float yawAt(int i) {
        return i < SlidePath.ENTRY_TICKS ? 180 : (float) Math.toDegrees(this.ride().headings().get(i - SlidePath.ENTRY_TICKS)) - 90.0F;
    }

    // Degrees down the slope from step i to the next, within the same stretch (lobby or tube)
    private float slopeAt(int i) {
        int last = i < SlidePath.ENTRY_TICKS ? SlidePath.ENTRY_TICKS - 1 : this.length() - 1;
        int a = Math.min(i, last - 1);
        Vec3d from = this.point(a), to = this.point(a + 1);
        return (float) Math.toDegrees(Math.atan2(from.y - to.y, Math.hypot(to.x - from.x, to.z - from.z)));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            this.clientTick();
            return;
        }
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        ServerPlayerEntity player = this.rider;
        // Gone, dead or somewhere else: the ride is over
        if (player == null || player.isRemoved() || !player.isAlive() || player.getWorld() != world) {
            this.discard();
            return;
        }
        int step = this.step();
        // No getting off halfway down
        if (player.getVehicle() != this && step > 0) {
            player.startRiding(this, true);
        }

        if (step < SlidePath.ENTRY_TICKS) {
            Vec3d p = SlidePath.entry(this.color()).get(step);
            this.refreshPositionAndAngles(p.x, p.y, p.z, 180, 0);
        } else {
            int k = step - SlidePath.ENTRY_TICKS;
            SlidePath.Ride ride = this.ride();
            if (k >= ride.points().size()) {
                this.finish(world, player);
                return;
            }
            Vec3d p = ride.points().get(k);
            float yaw = this.yawAt(step);
            if (k == 0) {
                // From the dark mouth in the lobby to the just as dark start of the real tube, far away
                SPBRevamped.sendBlackScreenPacket(player, TELEPORT_BLACK_TICKS, false, false);
                this.removeAllPassengers();
                this.refreshPositionAndAngles(p.x, p.y, p.z, yaw, 0);
                player.teleport(world, p.x, p.y - EYE, p.z, yaw, 0);
                player.startRiding(this, true);
            } else {
                this.refreshPositionAndAngles(p.x, p.y, p.z, yaw, 0);
            }
            // The rumble of the slide starts again on the way out of every level, and dies down in the next
            if (k == 0 || ride.levels().stream().anyMatch(level -> level.end() == k)) {
                SPBRevamped.sendPersonalPlaySoundPacket(player, ModSounds.FUN_SLIDE, 1.0f, 1.0f);
            }
        }
        player.fallDistance = 0;
        this.dataTracker.set(STEP, step + 1);
    }

    private void clientTick() {
        int length = this.length();
        // The server has placed the seat at the point before its step
        int target = MathHelper.clamp(this.step() - 1, 0, length - 1);
        if (this.shown < 0 || Math.abs(this.shown - target) > 3) {
            this.shown = target;
        } else {
            this.shown = Math.min(length - 1, this.shown + 1);
        }
        // Never into the tube before the server has moved the rider there
        if (this.shown >= SlidePath.ENTRY_TICKS && target < SlidePath.ENTRY_TICKS) {
            this.shown = SlidePath.ENTRY_TICKS - 1;
        }

        Vec3d p = this.point(this.shown);
        float yaw = this.yawAt(this.shown);
        float turn = MathHelper.wrapDegrees(yaw - this.getYaw());
        this.setPosition(p.x, p.y, p.z);
        this.setYaw(yaw);
        this.prevYaw = yaw;
        if (Math.abs(turn) < MAX_FOLLOW_TURN) {
            this.pendingYaw += turn;
        }
        // The look tilts down the drops and back up, a little at a time
        float most = this.shown - SlidePath.ENTRY_TICKS < this.ride().ending() ? MAX_TILT_CHANGE : LAST_TILT_CHANGE;
        float tilt = this.tilt + MathHelper.clamp(this.slopeAt(this.shown) - this.tilt, -most, most);
        this.pendingPitch += tilt - this.tilt;
        this.tilt = tilt;

        // Faster means a wider view
        double speed = this.shown == 0 || this.shown == SlidePath.ENTRY_TICKS ? 0 : this.point(this.shown).distanceTo(this.point(this.shown - 1));
        float boost = (float) MathHelper.clamp((speed - 0.3) / 0.9, 0, 1) * MAX_FOV_BOOST;
        this.prevFovBoost = this.fovBoost;
        this.fovBoost += (boost - this.fovBoost) * 0.15F;
    }

    // Ignored on the client, which follows the path itself (see clientTick)
    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps, boolean interpolate) {
        if (!this.getWorld().isClient()) {
            super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, interpolationSteps, interpolate);
        }
    }

    // After the rider's own tick, like a boat does, so the turn is smoothed over the frame like any other
    @Override
    protected void updatePassengerPosition(Entity passenger, PositionUpdater positionUpdater) {
        super.updatePassengerPosition(passenger, positionUpdater);
        if (this.getWorld().isClient() && passenger instanceof PlayerEntity player && player.isMainPlayer()) {
            player.setYaw(player.getYaw() + this.pendingYaw);
            player.setHeadYaw(player.getYaw());
            player.setPitch(MathHelper.clamp(player.getPitch() + this.pendingPitch, -90, 90));
            this.pendingYaw = 0;
            this.pendingPitch = 0;
        }
    }

    private void finish(ServerWorld world, ServerPlayerEntity player) {
        this.removeAllPassengers();
        this.discard();
        SPBRevamped.sendBlackScreenPacket(player, 10, false, false);
        if (this.preview) {
            Vec3d spawn = Vec3d.ofBottomCenter(FunLobbyLayout.spawn());
            player.teleport(world, spawn.x, spawn.y, spawn.z, 180, 0);
        } else {
            ((FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL).enterMaze(world, player);
        }
        player.fallDistance = 0;
    }

    @Override
    public double getMountedHeightOffset() {
        return MOUNT_OFFSET;
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(COLOR, 0);
        this.dataTracker.startTracking(STEP, 0);
        this.dataTracker.startTracking(LEVELS, "");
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
