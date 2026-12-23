package com.sp.world.levels.custom;

import com.sp.SPBRevamped;
import com.sp.entity.custom.FunCoinEntity;
import com.sp.cca_stuff.InitializeComponents;
import com.sp.entity.custom.PartygoerEntity;
import com.sp.entity.custom.SlideSeatEntity;
import com.sp.util.TickScheduler;
import com.sp.init.BackroomsLevels;
import com.sp.init.ModEntities;
import com.sp.init.ModSounds;
import com.sp.world.fun.*;
import com.sp.world.generation.chunk_generator.FunChunkGenerator;
import com.sp.world.levels.BackroomsLevel;
import com.sp.world.levels.RouteChain;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Level FUN: a party lobby, three slides and a maze of doors rebuilt from scratch every round, where the partygoers
 * only move while the happy music is off. The group has to collect coins to get out.
 * <p>
 * The round lives only on the server and only in memory; the NBT just carries what the clients draw (the coin
 * counter) and how big the maze in the world is, so it can be cleared after a restart. In singleplayer the client
 * and the server share this object, so reading the NBT never touches the round.
 */
public class FunBackroomsLevel extends BackroomsLevel {
    private static final int MESSAGE_COOLDOWN = 60;
    private static final int LOBBY_PARTYGOERS = 7;
    /**
     * How long the catch animation plays before the player is dead.
     */
    public static final int CATCH_TICKS = 50;

    private FunRound round = new FunRound();
    private FunWorldBuilder builder = new FunWorldBuilder();
    private FunRound.View view = new FunRound.View(FunRound.Phase.WAITING, 0, 0);
    private int savedBuiltPlayers;
    private boolean cleanupPending;
    @Nullable
    private FunMusicCycle musicCycle;
    @Nullable
    private FunMusicCycle clientCycle;
    private int laughCooldown = 400;
    private final Map<UUID, Integer> messageCooldowns = new HashMap<>();
    private final Set<UUID> catching = new HashSet<>();

    public FunBackroomsLevel() {
        super("fun", FunChunkGenerator.CODEC, spawn(), BackroomsLevels.FUN_WORLD_KEY);

        // With every coin collected the whole group leaves, to where the route says (see BackroomsRoute)
        this.registerTransition((world, playerComponent, from) -> {
            List<LevelTransition> transitions = new ArrayList<>();
            if (!world.isClient() && this.round.isComplete() && this.round.isParticipant(playerComponent.player.getUuid())
                    && !playerComponent.isFunDead()) {
                transitions.add(new LevelTransition(40, (teleport, tick) -> {
                    if (!teleport.playerComponent().player.getWorld().isClient() && tick == 20) {
                        SPBRevamped.sendBlackScreenPacket((ServerPlayerEntity) teleport.playerComponent().player, 30, true, false);
                    }
                }, new CrossDimensionTeleport(playerComponent, BackroomsLevels.LEVEL1_BACKROOMS_LEVEL.getSafeSpawnPos(), this,
                        BackroomsLevels.LEVEL1_BACKROOMS_LEVEL), (teleport, tick) -> {}));
            }
            return transitions;
        }, "fun -> coins");
    }

    private static Vec3d spawn() {
        BlockPos spawn = FunLobbyLayout.spawn();
        return new Vec3d(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
    }

    public FunRound round() {
        return this.round;
    }

    public FunWorldBuilder builder() {
        return this.builder;
    }

    /**
     * The round as the client knows it (synced).
     */
    public FunRound.View view() {
        return this.view;
    }

    /**
     * The music of the running round on the server, or null when no round runs (then the party plays).
     */
    @Nullable
    public FunMusicCycle musicCycle() {
        return this.musicCycle;
    }

    /**
     * The same music as the client works it out from the synced seed and start.
     */
    @Nullable
    public FunMusicCycle clientCycle() {
        return this.clientCycle;
    }

    public FunMusicCycle.Phase phaseAt(ServerWorld world, BlockPos pos) {
        return this.musicCycle == null ? FunMusicCycle.Phase.HAPPY : this.musicCycle.phaseAt(world.getTime(), pos);
    }

    public void collectCoin() {
        this.round.collectCoin();
        this.justChanged();
    }

    /**
     * A new server (or a new world in the same game): no round, and whatever maze the world still has gets cleared.
     */
    public void onServerStarted() {
        this.round = new FunRound();
        this.builder = new FunWorldBuilder();
        this.builder.forgetLayout(this.savedBuiltPlayers);
        this.cleanupPending = true;
        this.messageCooldowns.clear();
        this.catching.clear();
    }

    public static void tick(ServerWorld world) {
        if (world.getRegistryKey() == BackroomsLevels.FUN_WORLD_KEY) {
            ((FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL).serverTick(world);
        }
    }

    private void serverTick(ServerWorld world) {
        if (this.cleanupPending) {
            this.cleanupPending = false;
            this.builder.clear();
            this.builder.rebuildLobby();
            this.savedBuiltPlayers = 0;
            this.justChanged();
        }
        if (world.getTime() % 20 == 0) {
            this.sweepToLobby(world);
            // The slides go up while the first players cross the lobby, so no round has to wait for them
            if (this.round.phase() == FunRound.Phase.WAITING && !world.getPlayers().isEmpty()) {
                this.builder.prepareSlides(world, routeChain(world));
            }
        }

        this.builder.tick(world);
        this.messageCooldowns.replaceAll((uuid, ticks) -> ticks - 1);
        FunDeath.tick(world);
        if (!world.getPlayers().isEmpty()) {
            this.spawnLobbyPartygoers(world);
        }

        if (this.round.phase() != FunRound.Phase.WAITING) {
            for (UUID uuid : this.round.alive()) {
                ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(uuid);
                if (player == null || player.getWorld() != world) {
                    this.round.leave(uuid);
                }
            }
        }

        switch (this.round.phase()) {
            case BUILDING -> {
                if (this.builder.ready()) {
                    this.round.buildFinished();
                    this.musicCycle = new FunMusicCycle(this.round.seed() ^ 0x5EED_F00DL, world.getTime());
                    this.spawnCoins(world);
                    this.spawnMazePartygoers(world);
                    this.justChanged();
                }
            }
            case RUNNING -> {
                if (this.round.allDead()) {
                    this.restart(world);
                } else if (this.round.isComplete()) {
                    // The dead come back to leave with the group
                    for (UUID uuid : this.round.participants()) {
                        this.round.revive(uuid);
                    }
                }
            }
            default -> {}
        }

        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            if (!player.isSpectator()) {
                this.checkSlides(world, player);
            }
        }

        // Somewhere in the party, someone giggles
        if (--this.laughCooldown <= 0) {
            this.laughCooldown = 400 + world.getRandom().nextInt(600);
            List<BlockPos> tables = FunLobbyLayout.tables();
            BlockPos at = tables.get(world.getRandom().nextInt(tables.size()));
            world.playSound(null, at, ModSounds.FUN_LAUGH, SoundCategory.AMBIENT, 0.5f, 0.9f + world.getRandom().nextFloat() * 0.2f);
        }
    }

    private void checkSlides(ServerWorld world, ServerPlayerEntity player) {
        if (!this.atSlideEntrance(player.getBlockPos())) return;

        if (this.round.phase() == FunRound.Phase.WAITING) {
            List<UUID> players = world.getPlayers().stream().filter(p -> !p.isSpectator()).map(Entity::getUuid).toList();
            if (this.round.start(players, world.getRandom().nextLong())) {
                this.builder.startRound(world, this.round.seed(), this.round.participants().size(), routeChain(world));
                this.justChanged();
            }
        }

        if (this.round.canSlide(player.getUuid())) {
            this.startRide(world, player);
        } else if (this.round.phase() == FunRound.Phase.BUILDING) {
            this.message(player, "spb-revamped.fun.slide.preparing");
        } else if (!this.round.isParticipant(player.getUuid())) {
            this.message(player, "spb-revamped.fun.slide.wait");
        }
    }

    private boolean atSlideEntrance(BlockPos pos) {
        return this.slideAt(pos) != null;
    }

    @Nullable
    private SlideColor slideAt(BlockPos pos) {
        for (Map.Entry<SlideColor, BlockPos> entry : FunLobbyLayout.slideEntrances().entrySet()) {
            BlockPos entrance = entry.getValue();
            if (Math.abs(pos.getX() - entrance.getX()) <= 1 && Math.abs(pos.getZ() - entrance.getZ()) <= 1
                    && pos.getY() >= entrance.getY() && pos.getY() <= entrance.getY() + 2) {
                return entry.getKey();
            }
        }
        return null;
    }

    // Down the slide of the entrance the player stepped in
    private void startRide(ServerWorld world, ServerPlayerEntity player) {
        SlideColor color = this.slideAt(player.getBlockPos());
        if (color == null || player.hasVehicle()) return;
        this.seat(world, player, color, false);
    }

    /**
     * Sits {@code player} at the mouth of a slide and sends them down it. In preview (the /animation command) the
     * ride ends back in the lobby instead of in the maze, and the round is not touched.
     */
    public void seat(ServerWorld world, ServerPlayerEntity player, SlideColor color, boolean preview) {
        SlideSeatEntity seat = ModEntities.SLIDE_SEAT.create(world);
        if (seat == null) return;
        Vec3d start = SlidePath.entry(color).get(0);
        seat.refreshPositionAndAngles(start.x, start.y, start.z, 180, 0);
        seat.start(color, player, this.builder.shownLevels());
        seat.setPreview(preview);
        world.spawnEntity(seat);
        // The ride points are where the rider's eyes go
        player.teleport(world, start.x, start.y - SlideSeatEntity.EYE, start.z, 180, 0);
        player.startRiding(seat, true);
    }

    /**
     * Whether the slide tubes stand in the world, so a preview ride can start. Queues them when missing.
     */
    public boolean slidesReady(ServerWorld world) {
        return this.builder.prepareSlides(world, routeChain(world));
    }

    private static RouteChain routeChain(ServerWorld world) {
        return InitializeComponents.EVENTS.get(world.getServer().getOverworld()).getRouteChain();
    }

    // Back from a disconnect or a restart, outside a round that went on or ended without them: to the lobby
    private void sweepToLobby(ServerWorld world) {
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            boolean left = player.isSpectator() || player.isCreative();
            boolean dead = InitializeComponents.PLAYER.get(player).isFunDead();
            if (FunLobbySweep.sendToLobby(left, dead, this.round.canSlide(player.getUuid()), player.getVehicle() instanceof SlideSeatEntity,
                    FunLobbyLayout.contains(player.getBlockPos()))) {
                this.sendToLobby(player);
            }
        }
    }

    /**
     * Drops the player somewhere in the maze. (The slide ride itself comes on top of this.)
     */
    public void enterMaze(ServerWorld world, ServerPlayerEntity player) {
        FunMazeLayout layout = this.builder.layout();
        // The round ended during the ride: no maze to land in, and the bottom of the tube is open to the void
        if (layout == null) {
            this.sendToLobby(player);
            return;
        }
        BlockPos spot = FunMazeLayout.blockCenter(layout.randomSpawn(new Random(world.getRandom().nextLong())), FunWorldBuilder.MAZE_ORIGIN);
        player.teleport(world, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, player.getYaw(), player.getPitch());
        player.fallDistance = 0;
    }

    public void sendToLobby(ServerPlayerEntity player) {
        Vec3d spawn = this.getSpawnPos();
        player.teleport((ServerWorld) player.getWorld(), spawn.x, spawn.y, spawn.z, 180, 0);
        player.fallDistance = 0;
    }

    /**
     * A partygoer reached a player while the chase music plays: the catch animation, then the player is dead.
     */
    public void catchPlayer(ServerWorld world, ServerPlayerEntity player, PartygoerEntity partygoer) {
        if (!this.round.canSlide(player.getUuid()) || !this.catching.add(player.getUuid())) return;
        CatchPose pose = CatchPose.classify(player.getYaw(), player.getPos(), partygoer.getPos(), player.isSneaking());
        partygoer.setCatchPose(pose);
        // Face to face: it ran at them, but it may have come round a corner
        partygoer.setHeadYaw((float) (MathHelper.atan2(player.getZ() - partygoer.getZ(), player.getX() - partygoer.getX()) * MathHelper.DEGREES_PER_RADIAN) - 90);
        partygoer.setYaw(partygoer.getHeadYaw());
        SPBRevamped.sendFunCatchPacket(player, partygoer.getId(), pose);
        TickScheduler.SERVER.schedule(CATCH_TICKS, () -> {
            partygoer.setCatchPose(null);
            this.catching.remove(player.getUuid());
            if (player.getWorld() == world && !player.isRemoved()) {
                SPBRevamped.sendBlackScreenPacket(player, 20, false, false);
                FunDeath.onCaught(world, player);
            }
        });
    }

    private void spawnLobbyPartygoers(ServerWorld world) {
        int count = 0;
        for (Entity entity : world.iterateEntities()) {
            if (entity instanceof PartygoerEntity partygoer && partygoer.getMode() == PartygoerEntity.Mode.LOBBY) count++;
        }
        List<BlockPos> spots = FunLobbyLayout.partygoerSpots();
        // In a chunk still loading they would not be counted, and another seven would come next tick
        if (count >= LOBBY_PARTYGOERS || !spots.stream().allMatch(world::shouldTickEntity)) return;
        for (int i = count; i < LOBBY_PARTYGOERS; i++) {
            this.spawnPartygoer(world, Vec3d.ofBottomCenter(spots.get(i % spots.size())), PartygoerEntity.Mode.LOBBY);
        }
    }

    private void spawnMazePartygoers(ServerWorld world) {
        FunMazeLayout layout = this.builder.layout();
        if (layout == null) return;
        Random random = new Random(this.round.seed() ^ 0xBA11_00L);
        // Never two in the same cell
        Set<CellPos> cells = new HashSet<>();
        while (cells.size() < FunMazeLayout.entitiesForPlayers(this.round.participants().size())) {
            CellPos cell = layout.randomSpawn(random);
            if (!cells.add(cell)) continue;
            this.spawnPartygoer(world, Vec3d.ofBottomCenter(FunMazeLayout.blockCenter(cell, FunWorldBuilder.MAZE_ORIGIN)), PartygoerEntity.Mode.MAZE);
        }
    }

    private void spawnPartygoer(ServerWorld world, Vec3d pos, PartygoerEntity.Mode mode) {
        PartygoerEntity partygoer = ModEntities.PARTYGOER.create(world);
        if (partygoer == null) return;
        partygoer.setMode(mode);
        partygoer.refreshPositionAndAngles(pos.x, pos.y, pos.z, world.getRandom().nextFloat() * 360, 0);
        world.spawnEntity(partygoer);
    }

    private void spawnCoins(ServerWorld world) {
        FunMazeLayout layout = this.builder.layout();
        if (layout == null) return;
        for (CellPos spot : layout.coinSpots()) {
            FunCoinEntity coin = ModEntities.FUN_COIN.create(world);
            if (coin == null) continue;
            BlockPos center = FunMazeLayout.blockCenter(spot, FunWorldBuilder.MAZE_ORIGIN);
            coin.setPosition(center.getX() + 0.5, center.getY() + 0.75, center.getZ() + 0.5);
            world.spawnEntity(coin);
        }
    }

    /**
     * Everyone is dead: back to the lobby, and the next round builds a new maze from scratch.
     */
    public void restart(ServerWorld world) {
        for (UUID uuid : this.round.participants()) {
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(uuid);
            if (player != null && player.getWorld() == world) {
                SPBRevamped.sendBlackScreenPacket(player, 40, true, false);
                FunDeath.restore(player);
                this.sendToLobby(player);
            }
        }
        this.endRound(world);
    }

    public void endRound(ServerWorld world) {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : world.iterateEntities()) {
            if (entity instanceof FunCoinEntity || entity instanceof PartygoerEntity partygoer && partygoer.getMode() == PartygoerEntity.Mode.MAZE) {
                gone.add(entity);
            }
        }
        gone.forEach(Entity::discard);
        this.builder.clear();
        this.round.reset();
        this.musicCycle = null;
        this.justChanged();
    }

    private void message(ServerPlayerEntity player, String key) {
        if (this.messageCooldowns.getOrDefault(player.getUuid(), 0) > 0) return;
        this.messageCooldowns.put(player.getUuid(), MESSAGE_COOLDOWN);
        player.sendMessage(Text.translatable(key).formatted(Formatting.YELLOW), true);
    }

    // Falling out of the maze is a death like any other, never a way out
    @Override
    public int getFallOutY() {
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean rendersSky() {
        return false;
    }

    @Override
    public boolean rendersClouds() {
        return false;
    }

    // A bright party: the lights in the ceiling light the room like they would anywhere else
    @Override
    public boolean hasVanillaLighting() {
        return true;
    }

    @Override
    public int nextEventDelay() {
        return 1200;
    }

    @Override
    public void writeToNbt(NbtCompound nbt) {
        this.round.writeToNbt(nbt);
        nbt.putInt("funBuiltPlayers", this.builder.builtPlayers());
        nbt.putBoolean("funMusicOn", this.musicCycle != null);
        if (this.musicCycle != null) {
            nbt.putLong("funMusicSeed", this.musicCycle.seed());
            nbt.putLong("funMusicStart", this.musicCycle.startTick());
        }
    }

    @Override
    public void readFromNbt(NbtCompound nbt) {
        this.view = FunRound.View.of(nbt);
        this.savedBuiltPlayers = nbt.getInt("funBuiltPlayers");
        if (!nbt.getBoolean("funMusicOn")) {
            this.clientCycle = null;
        } else if (this.clientCycle == null || this.clientCycle.seed() != nbt.getLong("funMusicSeed")
                || this.clientCycle.startTick() != nbt.getLong("funMusicStart")) {
            this.clientCycle = new FunMusicCycle(nbt.getLong("funMusicSeed"), nbt.getLong("funMusicStart"));
        }
    }

    @Override
    public void transitionOut(CrossDimensionTeleport crossDimensionTeleport) {
    }

    @Override
    public void transitionIn(CrossDimensionTeleport crossDimensionTeleport) {
        crossDimensionTeleport.playerComponent().player.fallDistance = 0;
    }
}
