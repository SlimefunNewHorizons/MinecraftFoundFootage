package com.sp.world.fun;

import com.sp.world.generation.PieceStates;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import com.sp.init.BackroomsLevels;
import com.sp.world.levels.BackroomsLevel;
import com.sp.world.levels.BackroomsRoute;
import com.sp.world.levels.RouteChain;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Builds the maze of the round in the FUN dimension (and clears the previous one) through a {@link FunBuildQueue},
 * {@link #BLOCKS_PER_TICK} blocks per tick.
 */
public class FunWorldBuilder {
    public static final int BLOCKS_PER_TICK = 8000;
    /**
     * North west corner of the maze, at floor level. Far from the lobby at 0, 0.
     */
    public static final BlockPos MAZE_ORIGIN = new BlockPos(2000, 40, 2000);
    static final Piece VISTA_LIGHT = Piece.of("minecraft:light", "level=15");
    // What closes a view, so the ones next to it do not show: the sky of its level, or the dark
    private static final Piece VISTA_SKY = Piece.of("minecraft:blue_ice");
    private static final Piece VISTA_DARK = Piece.of("minecraft:black_concrete");

    // Keeps a chunk loaded while its area is copied, for this many ticks after the last time it was asked for
    private static final ChunkTicketType<ChunkPos> BUILDING = ChunkTicketType.create("spb_fun_building",
            Comparator.comparingLong(ChunkPos::toLong), 40);

    private final FunBuildQueue queue = new FunBuildQueue();
    @Nullable
    private FunMazeLayout layout;
    // Players of the maze standing in the world, so the next clear removes exactly that area (0: none)
    private int builtPlayers;

    /**
     * The levels still to come that get a stop and a view along the slides this round (empty before the first).
     */
    private List<String> shownLevels = List.of();
    // The views are in the queue (or already built) since the last clear
    private boolean slidesQueued;

    /**
     * Queues what a round needs: a new maze for these players, behind whatever is still in the queue (the removal
     * of the last maze, the slides). The slides are only queued when they do not stand yet (see
     * {@link #prepareSlides}).
     */
    public void startRound(ServerWorld world, long seed, int players, RouteChain chain) {
        this.prepareSlides(world, chain);
        this.startMaze(seed, players);
    }

    /**
     * Queues the views of the levels still to come beside the stops of the three slides, unless the ones for those
     * levels already stand or are on their way. The tubes themselves are only drawn, on each computer (see
     * SlideTubeRenderer). The views only change with the route, so they go up when the first player arrives in the
     * lobby, not again for every round: a round only waits for its maze.
     *
     * @return whether everything queued is in the world.
     */
    public boolean prepareSlides(ServerWorld world, RouteChain chain) {
        List<String> levels = stationLevels(VistaPlanner.levelsToShow(chain, BackroomsRoute.ROUTE_LEVEL_IDS),
                id -> BackroomsLevels.getById(id).map(l -> world.getServer().getWorld(l.getWorldKey()) != null).orElse(false));
        if (!this.slidesQueued || !levels.equals(this.shownLevels)) {
            this.queueSlides(world, levels);
        }
        return this.queue.isDone();
    }

    // The views, for the levels whose world exists
    private void queueSlides(ServerWorld world, List<String> levels) {
        this.shownLevels = List.copyOf(levels);
        this.slidesQueued = true;
        // Level by level: the three slides copy the same piece of it, loaded once
        for (int i = 0; i < levels.size(); i++) {
            BackroomsLevel level = BackroomsLevels.getById(levels.get(i)).orElseThrow();
            for (SlideColor color : SlideColor.values()) {
                BlockPos slot = VistaPlanner.slots(color, levels.size()).get(i);
                boolean north = slot.getZ() < SlidePath.tubeStart(color).getZ();
                this.queueVista(world.getServer().getWorld(level.getWorldKey()), level.vistaAnchor(world.getSeed(), north), slot,
                        north, level.rendersSky() ? VISTA_SKY : VISTA_DARK);
            }
        }
    }

    /**
     * The levels of {@code shown} whose world exists, in order, at most {@link VistaPlanner#MAX_STATIONS}: a stop
     * never opens onto an empty view.
     */
    public static List<String> stationLevels(List<String> shown, Predicate<String> exists) {
        return shown.stream().filter(exists).limit(VistaPlanner.MAX_STATIONS).toList();
    }

    public List<String> shownLevels() {
        return this.shownLevels;
    }

    void startMaze(long seed, int players) {
        FunMazeLayout maze = FunMazeLayout.generate(seed, players);
        this.layout = maze;
        this.builtPlayers = players;
        BlockPos origin = MAZE_ORIGIN;
        this.queue.addLayout(sink -> maze.write(sink, origin), origin.getX(), origin.getZ(),
                origin.getX() + maze.blockSize() - 1, origin.getZ() + maze.blockSize() - 1);
    }

    // A copy of a piece of another level, read from its own dimension while the queue works through it, lit from
    // inside: the FUN dimension has no sky, so without lights the copy would be dark. It writes its whole box, air
    // included, so it also wipes whatever view stood there before, and closes it with {@code end} but for the side of the tube
    private void queueVista(ServerWorld source, BlockPos anchor, BlockPos slot, boolean northOfTube, Piece end) {
        BlockPos from = anchor.add(-VistaPlanner.SIZE_X / 2, -4, -VistaPlanner.SIZE_Z / 2);
        BlockPos.Mutable read = new BlockPos.Mutable();
        int minZ = northOfTube ? -1 : 0, maxZ = northOfTube ? VistaPlanner.SIZE_Z - 1 : VistaPlanner.SIZE_Z;
        this.queue.addLayout(sink -> {
            for (int dx = -1; dx <= VistaPlanner.SIZE_X; dx++) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    int x = slot.getX() + dx;
                    int z = slot.getZ() + dz;
                    if (!sink.contains(x, z)) continue;
                    boolean side = dx < 0 || dx == VistaPlanner.SIZE_X || dz < 0 || dz == VistaPlanner.SIZE_Z;
                    for (int dy = -1; dy <= VistaPlanner.SIZE_Y; dy++) {
                        if (side || dy < 0 || dy == VistaPlanner.SIZE_Y) {
                            sink.set(x, slot.getY() + dy, z, end);
                            continue;
                        }
                        BlockState state = source.getBlockState(read.set(from.getX() + dx, from.getY() + dy, from.getZ() + dz));
                        // Purple wool only marks, under the floor, where the rooms of a level go
                        if (!state.isAir() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof FallingBlock) && !state.isOf(Blocks.PURPLE_WOOL)) {
                            sink.set(x, slot.getY() + dy, z, PieceStates.toPiece(state));
                        } else {
                            sink.set(x, slot.getY() + dy, z, dx % 6 == 3 && dz % 6 == 3 && (dy == 3 || dy == 9) ? VISTA_LIGHT : FunMazeLayout.AIR);
                        }
                    }
                }
            }
        }, slot.getX() - 1, slot.getZ() + minZ, slot.getX() + VistaPlanner.SIZE_X, slot.getZ() + maxZ,
                (x, z) -> loaded(source, x - slot.getX() + from.getX(), z - slot.getZ() + from.getZ()));
    }

    // Whether the chunks under the 16x16 area from (x, z) are there. Asks for the missing ones, which then load on the
    // side: touching a block of a chunk that is not there stops the whole server until it is generated
    private static boolean loaded(ServerWorld world, int x, int z) {
        boolean all = true;
        for (int chunkX = x >> 4; chunkX <= (x + 15) >> 4; chunkX++) {
            for (int chunkZ = z >> 4; chunkZ <= (z + 15) >> 4; chunkZ++) {
                ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                world.getChunkManager().addTicket(BUILDING, pos, 0, pos);
                all &= world.getChunkManager().getWorldChunk(chunkX, chunkZ) != null;
            }
        }
        return all;
    }

    /**
     * Queues the whole lobby again: a world generated before it changed keeps the old one otherwise. Blocks that are
     * already right cost nothing.
     */
    public void rebuildLobby() {
        BlockBox box = FunLobbyLayout.box();
        this.queue.addLayout(FunLobbyLayout::write, box.getMinX(), box.getMinZ(), box.getMaxX(), box.getMaxZ());
    }

    /**
     * Queues the removal of the maze in the world, if there is one.
     */
    public void clear() {
        // Slides still waiting in the queue are lost with it; the ones already standing stay for the next round
        if (!this.queue.isDone()) this.slidesQueued = false;
        this.queue.clear();
        if (this.builtPlayers > 0) {
            int size = FunMazeLayout.sizeForPlayers(this.builtPlayers);
            this.queue.clearBox(MAZE_ORIGIN, MAZE_ORIGIN.add(size, FunMazeLayout.HALL_HEIGHT + 1, size));
        }
        this.layout = null;
        this.builtPlayers = 0;
    }

    /**
     * After a restart the maze in the world is not known any more, only how big it was.
     */
    public void forgetLayout(int builtPlayers) {
        this.layout = null;
        this.builtPlayers = builtPlayers;
    }

    public void tick(ServerWorld world) {
        if (this.queue.isDone()) return;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        this.queue.tick(new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return true;
            }

            @Override
            public boolean ready(int x, int z) {
                return loaded(world, x, z);
            }

            @Override
            public void set(int x, int y, int z, Piece piece) {
                world.setBlockState(mutable.set(x, y, z), PieceStates.resolve(piece), Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
            }
        }, BLOCKS_PER_TICK);
    }

    public boolean ready() {
        return this.layout != null && this.queue.isDone();
    }

    public boolean idle() {
        return this.queue.isDone();
    }

    @Nullable
    public FunMazeLayout layout() {
        return this.layout;
    }

    public int builtPlayers() {
        return this.builtPlayers;
    }

    public static boolean insideMaze(BlockPos pos, int players) {
        int size = FunMazeLayout.sizeForPlayers(players);
        return pos.getX() >= MAZE_ORIGIN.getX() && pos.getX() <= MAZE_ORIGIN.getX() + size
                && pos.getZ() >= MAZE_ORIGIN.getZ() && pos.getZ() <= MAZE_ORIGIN.getZ() + size
                && pos.getY() >= MAZE_ORIGIN.getY() - 8 && pos.getY() <= MAZE_ORIGIN.getY() + FunMazeLayout.HALL_HEIGHT + 8;
    }
}
