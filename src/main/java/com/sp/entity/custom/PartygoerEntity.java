package com.sp.entity.custom;

import com.sp.init.BackroomsLevels;
import com.sp.init.ModBlocks;
import com.sp.world.fun.*;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The partygoer of Level FUN: a yellow smiling figure holding a balloon.
 * <ul>
 *     <li>In the lobby it follows you around, but never comes closer than 3 blocks.</li>
 *     <li>In the maze it is frozen while the happy music plays. When the music cuts out it runs at the nearest
 *     player, the long way through the corridors, ducking through open doors ({@link DoorPass}). Only when you are out of reach
 *     behind closed doors does it open one.</li>
 * </ul>
 */
public class PartygoerEntity extends PathAwareEntity {
    public enum Mode { LOBBY, MAZE }

    private static final TrackedData<Integer> MODE = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    // The door it is going through, and where to
    private static final TrackedData<Optional<BlockPos>> DOOR = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.OPTIONAL_BLOCK_POS);
    private static final TrackedData<Direction> DOOR_WAY = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.FACING);
    private static final TrackedData<Boolean> GRABBING = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> CATCH_POSE = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    //*Synced so the model can hold its pose too, not only the server its position
    private static final TrackedData<Boolean> FROZEN = DataTracker.registerData(PartygoerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public static final double CATCH_DISTANCE = 1.3;
    /**
     * How far the drawn body goes from the entity's position, in blocks: arms and legs around it, the balloon above.
     */
    public static final double DRAWN_REACH = 1.5, DRAWN_HEIGHT = 4.8;
    private static final double LOBBY_DISTANCE = 3;
    private static final int REPLAN_TICKS = 10;
    private static final double RUN_SPEED = 1.25, DUCK_SPEED = 0.8;

    /**
     * Client only: the pose drawn last frame, which the next one blends from (or keeps, when frozen).
     */
    @Nullable
    public com.sp.entity.client.model.PartygoerPose clientPose;
    private boolean frozen;
    private float frozenYaw;
    private float frozenHeadYaw;
    private float frozenPitch;
    private int replan;
    @Nullable
    private Vec3d waypoint;
    @Nullable
    private java.util.UUID target;

    public PartygoerEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        ((MobNavigation) this.getNavigation()).setCanPathThroughDoors(false);
        ((MobNavigation) this.getNavigation()).setCanEnterOpenDoors(true);
    }

    public static DefaultAttributeContainer.Builder createPartygoerAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 100)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(MODE, Mode.LOBBY.ordinal());
        this.dataTracker.startTracking(DOOR, Optional.empty());
        this.dataTracker.startTracking(DOOR_WAY, Direction.NORTH);
        this.dataTracker.startTracking(GRABBING, false);
        this.dataTracker.startTracking(CATCH_POSE, -1);
        this.dataTracker.startTracking(FROZEN, false);
    }

    public Mode getMode() {
        return Mode.values()[this.dataTracker.get(MODE)];
    }

    public void setMode(Mode mode) {
        this.dataTracker.set(MODE, mode.ordinal());
    }

    /**
     * The door it is going through or about to, or null.
     */
    @Nullable
    public DoorPass getDoorPass() {
        return this.dataTracker.get(DOOR).map(door -> new DoorPass(door, this.dataTracker.get(DOOR_WAY))).orElse(null);
    }

    private void setDoorPass(@Nullable DoorPass pass) {
        this.dataTracker.set(DOOR, Optional.ofNullable(pass).map(DoorPass::door));
        if (pass != null) this.dataTracker.set(DOOR_WAY, pass.way());
    }

    public boolean isGrabbing() {
        return this.dataTracker.get(GRABBING);
    }

    /**
     * The catch being played, or null.
     */
    @Nullable
    public CatchPose getCatchPose() {
        int pose = this.dataTracker.get(CATCH_POSE);
        return pose < 0 ? null : new CatchPose(CatchPose.Side.values()[pose >> 1], (pose & 1) == 1);
    }

    public void setCatchPose(@Nullable CatchPose pose) {
        this.dataTracker.set(GRABBING, pose != null);
        this.dataTracker.set(CATCH_POSE, pose == null ? -1 : pose.side().ordinal() << 1 | (pose.crouching() ? 1 : 0));
    }

    public boolean isFrozen() {
        return this.dataTracker.get(FROZEN);
    }

    // The stride is played by the blocks walked, so its feet stay where they step. Vanilla counts something else, and
    // stops counting above a walking pace
    @Override
    protected void updateLimbs(float posDelta) {
        this.limbAnimator.updateLimbs(posDelta, 1);
    }

    @Override
    public void tick() {
        super.tick();
        // Vanilla only turns the body of a mob that stands still when its head is far to one side
        if (this.isGrabbing()) this.bodyYaw = this.headYaw;
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        if (this.isGrabbing()) {
            this.holdStill();
            return;
        }
        this.keepApart(world);
        if (this.getMode() == Mode.LOBBY) {
            this.tickLobby(world);
        } else {
            this.tickMaze(world);
        }
    }

    private void keepApart(ServerWorld world) {
        List<Vec3d> others = world.getEntitiesByClass(PartygoerEntity.class, this.getBoundingBox().expand(PartygoerSpacing.DISTANCE),
                other -> other != this).stream().map(PartygoerEntity::getPos).toList();
        Vec3d push = PartygoerSpacing.push(this.getPos(), others, this.getId());
        this.addVelocity(push.x, 0, push.z);
    }

    private void tickLobby(ServerWorld world) {
        PlayerEntity player = world.getClosestPlayer(this.getX(), this.getY(), this.getZ(), 16, entity -> !entity.isSpectator());
        if (player == null) {
            this.getNavigation().stop();
            return;
        }
        this.getLookControl().lookAt(player, 30, 30);
        double distance = this.distanceTo(player);
        if (distance < LOBBY_DISTANCE + 0.2 || distance > LOBBY_DISTANCE + 3) {
            Vec3d target = LobbyKeepAway.target(this.getPos(), player.getPos(), LOBBY_DISTANCE);
            this.getNavigation().startMovingTo(target.x, target.y, target.z, 0.7);
        } else {
            this.getNavigation().stop();
        }
    }

    private void tickMaze(ServerWorld world) {
        FunBackroomsLevel fun = (FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL;
        if (fun.phaseAt(world, this.getBlockPos()) == FunMusicCycle.Phase.HAPPY) {
            if (!this.frozen) {
                this.frozen = true;
                this.dataTracker.set(FROZEN, true);
                this.frozenYaw = this.getYaw();
                this.frozenHeadYaw = this.getHeadYaw();
                this.frozenPitch = this.getPitch();
            }
            this.holdStill();
            return;
        }
        this.frozen = false;
        this.dataTracker.set(FROZEN, false);

        FunMazeLayout layout = fun.builder().layout();
        if (layout == null) {
            this.getNavigation().stop();
            return;
        }

        if (--this.replan <= 0 || this.waypoint == null || this.getNavigation().isIdle()) {
            this.replan = REPLAN_TICKS;
            ServerPlayerEntity chosen = this.chooseTarget(world, fun, layout);
            this.target = chosen == null ? null : chosen.getUuid();
            this.waypoint = chosen == null ? null : this.nextWaypoint(world, layout, chosen);
        }
        ServerPlayerEntity target = this.target == null ? null : world.getServer().getPlayerManager().getPlayer(this.target);
        if (target == null || target.getWorld() != world || !fun.round().canSlide(target.getUuid())) {
            this.target = null;
            this.getNavigation().stop();
            return;
        }

        DoorPass pass = this.nextDoorPass(world);
        this.setDoorPass(pass);
        if (pass != null) this.leaveHandprint(world, pass);

        this.getLookControl().lookAt(target, 30, 30);
        // Never through a closed door: it has to see you
        if (this.distanceTo(target) <= CATCH_DISTANCE && this.canSee(target)) {
            fun.catchPlayer(world, target, this);
            return;
        }
        if (this.waypoint != null) {
            this.getNavigation().startMovingTo(this.waypoint.x, this.waypoint.y, this.waypoint.z, pass == null ? RUN_SPEED : DUCK_SPEED);
        }
    }

    @Nullable
    private DoorPass nextDoorPass(ServerWorld world) {
        DoorPass pass = this.getDoorPass();
        if (pass != null) {
            // It changed its mind under the door
            if (this.getVelocity().dotProduct(Vec3d.of(pass.way().getVector())) < -0.03) pass = pass.back();
            float along = pass.along(this.getPos());
            if (along >= DoorPass.UNDER && along <= DoorPass.LENGTH) return pass;
        }
        Path path = this.getNavigation().getCurrentPath();
        if (path == null) return null;
        for (int i = path.getCurrentNodeIndex(); i < path.getLength(); i++) {
            BlockPos node = path.getNodePos(i);
            BlockState state = world.getBlockState(node);
            if (!state.isOf(ModBlocks.PARTY_DOOR) || state.get(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            DoorPass ahead = DoorPass.of(node, state.get(DoorBlock.FACING), this.getPos());
            return ahead.along(this.getPos()) >= DoorPass.SLOW ? ahead : null;
        }
        return null;
    }

    private void leaveHandprint(ServerWorld world, DoorPass pass) {
        float along = pass.along(this.getPos());
        BlockPos at = pass.handprint();
        if (along < DoorPass.TOUCH || along > DoorPass.UNDER || !world.isAir(at)
                || !world.getBlockState(at.offset(pass.way())).isSideSolidFullSquare(world, at.offset(pass.way()), pass.way().getOpposite())) return;
        world.setBlockState(at, ModBlocks.PARTY_HANDPRINT.getDefaultState().with(HorizontalFacingBlock.FACING, pass.way().getOpposite()));
    }

    // The next cell on the way to the target, or a closed door to open when there is no way
    @Nullable
    private Vec3d nextWaypoint(ServerWorld world, FunMazeLayout layout, ServerPlayerEntity target) {
        BlockPos origin = FunWorldBuilder.MAZE_ORIGIN;
        CellPos from = FunMazeLayout.cellAt(this.getBlockPos(), origin);
        CellPos to = FunMazeLayout.cellAt(target.getBlockPos(), origin);
        Predicate<FunMazeLayout.Door> isOpen = this.doorIsOpen(world);

        Optional<List<CellPos>> path = FunMazeNavigator.path(layout, from, to, isOpen);
        if (path.isPresent()) {
            List<CellPos> cells = path.get();
            if (cells.size() <= 2) return target.getPos();
            return Vec3d.ofBottomCenter(FunMazeLayout.blockCenter(cells.get(1), origin));
        }

        Optional<FunMazeLayout.Door> door = FunMazeNavigator.doorToOpen(layout, from, to, isOpen);
        if (door.isEmpty()) return null;
        BlockPos doorPos = FunMazeLayout.doorBlock(door.get(), origin);
        if (this.getBlockPos().getSquaredDistance(doorPos) <= 6.25) {
            BlockState state = world.getBlockState(doorPos);
            if (state.getBlock() instanceof DoorBlock doorBlock) {
                doorBlock.setOpen(this, world, state, doorPos, true);
            }
            return Vec3d.ofBottomCenter(doorPos);
        }
        Optional<List<CellPos>> toDoor = FunMazeNavigator.path(layout, from, door.get().corridorSide(), isOpen);
        if (toDoor.isEmpty()) return null;
        List<CellPos> cells = toDoor.get();
        return Vec3d.ofBottomCenter(FunMazeLayout.blockCenter(cells.size() > 1 ? cells.get(1) : cells.get(0), origin));
    }

    /**
     * The player it can reach the soonest. Behind closed doors a player is safe while anyone else can be reached;
     * only when nobody can does it go for the nearest one, and open a door on the way.
     */
    @Nullable
    private ServerPlayerEntity chooseTarget(ServerWorld world, FunBackroomsLevel fun, FunMazeLayout layout) {
        BlockPos origin = FunWorldBuilder.MAZE_ORIGIN;
        Map<CellPos, ServerPlayerEntity> byCell = new HashMap<>();
        ServerPlayerEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || !fun.round().canSlide(player.getUuid())) continue;
            if (!FunWorldBuilder.insideMaze(player.getBlockPos(), fun.builder().builtPlayers())) continue;
            byCell.putIfAbsent(FunMazeLayout.cellAt(player.getBlockPos(), origin), player);
            double distance = this.squaredDistanceTo(player);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }
        if (byCell.isEmpty()) return null;
        Optional<CellPos> reachable = FunMazeNavigator.nearestReachable(layout, FunMazeLayout.cellAt(this.getBlockPos(), origin),
                List.copyOf(byCell.keySet()), this.doorIsOpen(world));
        return reachable.map(byCell::get).orElse(nearest);
    }

    private Predicate<FunMazeLayout.Door> doorIsOpen(ServerWorld world) {
        return door -> {
            BlockState state = world.getBlockState(FunMazeLayout.doorBlock(door, FunWorldBuilder.MAZE_ORIGIN));
            return state.isOf(ModBlocks.PARTY_DOOR) && state.get(DoorBlock.OPEN);
        };
    }

    private void holdStill() {
        this.getNavigation().stop();
        this.setVelocity(0, this.getVelocity().y, 0);
        if (this.frozen) {
            this.setYaw(this.frozenYaw);
            this.prevYaw = this.frozenYaw;
            this.bodyYaw = this.frozenYaw;
            this.prevBodyYaw = this.frozenYaw;
            this.headYaw = this.frozenHeadYaw;
            this.prevHeadYaw = this.frozenHeadYaw;
            this.setPitch(this.frozenPitch);
            this.prevPitch = this.frozenPitch;
        }
    }

    // Nothing hurts it, not even a player in creative. Only /kill and the void
    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return !damageSource.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // The game stops drawing an entity when this box leaves the view, and the hitbox ends below the head
    @Override
    public Box getVisibilityBoundingBox() {
        return new Box(this.getX() - DRAWN_REACH, this.getY(), this.getZ() - DRAWN_REACH,
                this.getX() + DRAWN_REACH, this.getY() + DRAWN_HEIGHT, this.getZ() + DRAWN_REACH);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(net.minecraft.entity.Entity entity) {
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    // They belong to the party of the moment: the level spawns them again when needed
    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("mode", this.getMode().ordinal());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMode(Mode.values()[nbt.getInt("mode") % Mode.values().length]);
    }
}
