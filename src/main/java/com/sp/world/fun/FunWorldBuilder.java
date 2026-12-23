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
import net.minecraft.block.FallingBlock;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.Vec3d;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    static final Piece GLASS = Piece.of("minecraft:glass");
    static final Piece LAMP = Piece.of("minecraft:shroomlight");
    static final Piece VISTA_LIGHT = Piece.of("minecraft:light", "level=15");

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
    // The tubes are in the queue (or already built) since the last clear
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
     * Queues the three slide tubes and the views of the levels still to come beside their stops, unless the ones
     * for those levels already stand or are on their way. They only change with the route, so they go up when the
     * first player arrives in the lobby, not again for every round: a round only waits for its maze.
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

    // The tubes and their views, for the levels whose world exists
    private void queueSlides(ServerWorld world, List<String> levels) {
        this.shownLevels = List.copyOf(levels);
        this.slidesQueued = true;
        for (SlideColor color : SlideColor.values()) queueTube(this.queue, color, SlidePath.ride(color, levels.size()));
        // Level by level: the three slides copy the same piece of it, loaded once
        for (int i = 0; i < levels.size(); i++) {
            BackroomsLevel level = BackroomsLevels.getById(levels.get(i)).orElseThrow();
            for (SlideColor color : SlideColor.values()) {
                this.queueVista(world.getServer().getWorld(level.getWorldKey()), level.vistaAnchor(world.getSeed()),
                        VistaPlanner.slots(color, levels.size()).get(i));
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

    static void queueTube(FunBuildQueue queue, SlideColor color, SlidePath.Ride ride) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Vec3d point : ride.points()) {
            minX = Math.min(minX, (int) Math.floor(point.x) - 4);
            minZ = Math.min(minZ, (int) Math.floor(point.z) - 4);
            maxX = Math.max(maxX, (int) Math.floor(point.x) + 4);
            maxZ = Math.max(maxZ, (int) Math.floor(point.z) + 4);
        }
        // writeTube looks at the whole ride on every call, and the queue calls the writer once per 16x16 area: run it
        // once, for the first area, and hand its blocks out to the rest
        Map<BlockPos, Piece> blocks = new HashMap<>();
        queue.addLayout(sink -> {
            if (blocks.isEmpty()) {
                writeTube(new Sink() {
                    @Override
                    public boolean contains(int x, int z) {
                        return true;
                    }

                    @Override
                    public void set(int x, int y, int z, Piece piece) {
                        blocks.put(new BlockPos(x, y, z), piece);
                    }
                }, color, ride);
            }
            blocks.forEach((pos, piece) -> sink.set(pos.getX(), pos.getY(), pos.getZ(), piece));
        }, minX, minZ, maxX, maxZ);
    }

    /**
     * The tube of a slide: an octagon around the ride, 3 wide inside, in two-tone spiral stripes of its colour,
     * dim lamps in the floor (none in the dark first stretch) and glass on the window side at every stop.
     */
    public static void writeTube(Sink sink, SlideColor color, SlidePath.Ride ride) {
        Piece solid = FunLobbyLayout.entrancePiece(color), stripe = FunLobbyLayout.stripePiece(color);
        List<Vec3d> points = ride.points();
        // Every block near the ride is decided by one slice only: the one whose plane it is closest to. Its place
        // in that slice (across s, up u, measured from the exact point) says inside, wall or nothing. The wall band
        // is a whole block thick, so every line out of the tube meets a wall block: no holes, whatever the curve.
        Map<BlockPos, double[]> nearest = new HashMap<>();
        for (int i = 0; i < points.size(); i++) {
            Vec3d p = points.get(i);
            double a = ride.headings().get(i), cos = Math.cos(a), sin = Math.sin(a);
            BlockPos c = BlockPos.ofFloored(p);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dy = -3; dy <= 3; dy++) {
                        double vx = c.getX() + dx + 0.5 - p.x, vy = c.getY() + dy + 0.5 - p.y, vz = c.getZ() + dz + 0.5 - p.z;
                        double along = Math.abs(vx * cos + vz * sin), s = vx * sin - vz * cos;
                        if (along > 1.5 || Math.abs(s) > 3 || Math.abs(vy) > 3) continue;
                        BlockPos at = new BlockPos(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                        double[] best = nearest.get(at);
                        if (best == null || along < best[0]) nearest.put(at, new double[]{along, s, vy, i});
                    }
                }
            }
        }
        for (Map.Entry<BlockPos, double[]> entry : nearest.entrySet()) {
            double s = entry.getValue()[1], u = entry.getValue()[2];
            int i = (int) entry.getValue()[3];
            boolean inside = Math.abs(s) <= 1.5 && Math.abs(u) <= 1.5 && Math.abs(s) + Math.abs(u) <= 2.6;
            boolean wall = !inside && Math.abs(s) <= 2.6 && Math.abs(u) <= 2.5 && Math.abs(s) + Math.abs(u) <= 3.7;
            if (!inside && !wall) continue;
            BlockPos at = entry.getKey();
            if (inside) {
                sink.set(at.getX(), at.getY(), at.getZ(), FunMazeLayout.AIR);
                continue;
            }
            int window = 0;
            for (SlidePath.Stop stop : ride.stops()) {
                if (i >= stop.start() - 3 && i < stop.end() + 3) window = stop.side();
            }
            Piece piece;
            if (window != 0 && s * window >= 1.5 && Math.abs(u) <= 1.5) {
                piece = GLASS;
            } else if (u < -1.5 && Math.abs(s) < 0.7 && i >= 10 && i % 20 == 0) {
                piece = LAMP;
            } else {
                int octant = (int) Math.round(Math.atan2(u, s) / (Math.PI / 4));
                piece = Math.floorMod(i / 6 + octant, 2) == 0 ? solid : stripe;
            }
            sink.set(at.getX(), at.getY(), at.getZ(), piece);
        }
    }

    // A copy of a piece of another level, read from its own dimension while the queue works through it, lit from
    // inside: the FUN dimension has no sky, so without lights the copy would be dark. It writes its whole box, air
    // included, so it also wipes whatever view stood there before
    private void queueVista(ServerWorld source, BlockPos anchor, BlockPos slot) {
        BlockPos from = anchor.add(-VistaPlanner.SIZE_X / 2, -4, -VistaPlanner.SIZE_Z / 2);
        BlockPos.Mutable read = new BlockPos.Mutable();
        this.queue.addLayout(sink -> {
            for (int dx = 0; dx < VistaPlanner.SIZE_X; dx++) {
                for (int dz = 0; dz < VistaPlanner.SIZE_Z; dz++) {
                    int x = slot.getX() + dx;
                    int z = slot.getZ() + dz;
                    if (!sink.contains(x, z)) continue;
                    for (int dy = 0; dy < VistaPlanner.SIZE_Y; dy++) {
                        BlockState state = source.getBlockState(read.set(from.getX() + dx, from.getY() + dy, from.getZ() + dz));
                        if (!state.isAir() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof FallingBlock)) {
                            sink.set(x, slot.getY() + dy, z, PieceStates.toPiece(state));
                        } else {
                            sink.set(x, slot.getY() + dy, z, dx % 6 == 3 && dz % 6 == 3 && (dy == 3 || dy == 9) ? VISTA_LIGHT : FunMazeLayout.AIR);
                        }
                    }
                }
            }
        }, slot.getX(), slot.getZ(), slot.getX() + VistaPlanner.SIZE_X - 1, slot.getZ() + VistaPlanner.SIZE_Z - 1,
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
