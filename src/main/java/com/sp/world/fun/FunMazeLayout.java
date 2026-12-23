package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * The maze of Level FUN, a new one every round. A grid of cells, {@link #CELL} blocks each (3 of floor and 1 of
 * wall), sized by the players of the round. Most cells are corridors, carved as a maze with a few loops, all
 * connected to each other without any door. The rest are safe rooms of 2x2 to 3x3 cells that never touch each other;
 * the only way into a room is through one of its doors, which always connect a corridor to a room.
 */
public final class FunMazeLayout {
    public static final int CELL = 6;
    public static final int CORRIDOR_HEIGHT = 6;
    /**
     * The open party halls are taller than the corridors.
     */
    public static final int HALL_HEIGHT = 10;
    private static final int MAX_PLAYERS = 8;
    private static final int CORRIDOR = -1;
    private static final String MOD = "spb-revamped:";

    static final Piece AIR = FunLobbyLayout.AIR;
    static final Piece POST = Piece.of(MOD + "fun_post");
    static final Piece TABLE = FunLobbyLayout.table(false, false);
    static final Piece SNACK = Piece.of(MOD + "snack_plate");

    /**
     * A door between a corridor cell and the cell of a room next to it.
     */
    public record Door(CellPos corridorSide, CellPos roomSide, int room) {}

    private final int cells;
    private final long seed;
    private final int[][] kind;
    // eastOpen[x][z]: no wall between (x, z) and (x + 1, z); southOpen[x][z]: between (x, z) and (x, z + 1)
    private final boolean[][] eastOpen;
    private final boolean[][] southOpen;
    private final List<Door> doors = new ArrayList<>();
    private final List<CellPos> coinSpots = new ArrayList<>();
    private final List<CellPos> snackSpots = new ArrayList<>();
    // Open party halls: corridor cells with no walls between them and a taller ceiling
    private final boolean[][] hall;
    private int roomCount;
    private int hallCount;

    private FunMazeLayout(int cells, long seed) {
        this.cells = cells;
        this.seed = seed;
        this.kind = new int[cells][cells];
        this.eastOpen = new boolean[cells][cells];
        this.southOpen = new boolean[cells][cells];
        this.hall = new boolean[cells][cells];
    }

    public static int sizeForPlayers(int players) {
        return 144 + 60 * (Math.max(1, Math.min(players, MAX_PLAYERS)) - 1);
    }

    public static int coinsForPlayers(int players) {
        return 5 * players;
    }

    public static int entitiesForPlayers(int players) {
        return Math.min(4, 1 + (players - 1) / 2);
    }

    public static FunMazeLayout generate(long seed, int players) {
        FunMazeLayout maze = new FunMazeLayout(sizeForPlayers(players) / CELL, seed);
        Random random = new Random(seed * 0x9E3779B97F4A7C15L + players);
        for (int[] row : maze.kind) Arrays.fill(row, CORRIDOR);
        maze.placeHalls(random, 1 + Math.max(1, Math.min(players, MAX_PLAYERS)));
        maze.placeRooms(random);
        maze.carveCorridors(random);
        maze.placeDoors(random);
        maze.placeSnacks(random);
        maze.placeCoins(random, coinsForPlayers(players));
        return maze;
    }

    public int cellsPerSide() {
        return this.cells;
    }

    public int roomCount() {
        return this.roomCount;
    }

    public int hallCount() {
        return this.hallCount;
    }

    public boolean isHall(CellPos cell) {
        return this.inside(cell) && this.hall[cell.x()][cell.z()];
    }

    public boolean inside(CellPos cell) {
        return cell.x() >= 0 && cell.z() >= 0 && cell.x() < this.cells && cell.z() < this.cells;
    }

    public boolean isCorridor(CellPos cell) {
        return this.inside(cell) && this.kind[cell.x()][cell.z()] == CORRIDOR;
    }

    public OptionalInt roomAt(CellPos cell) {
        return this.inside(cell) && this.kind[cell.x()][cell.z()] >= 0 ? OptionalInt.of(this.kind[cell.x()][cell.z()]) : OptionalInt.empty();
    }

    public List<Door> doors() {
        return Collections.unmodifiableList(this.doors);
    }

    public List<CellPos> coinSpots() {
        return Collections.unmodifiableList(this.coinSpots);
    }

    public List<CellPos> snackSpots() {
        return Collections.unmodifiableList(this.snackSpots);
    }

    /**
     * The cells next to {@code cell} with no wall in between: corridor to corridor, or inside one room. Doors are
     * not included.
     */
    public Set<CellPos> openNeighbors(CellPos cell) {
        Set<CellPos> neighbors = new LinkedHashSet<>();
        int x = cell.x();
        int z = cell.z();
        if (!this.inside(cell)) return neighbors;
        if (x + 1 < this.cells && this.eastOpen[x][z]) neighbors.add(new CellPos(x + 1, z));
        if (x > 0 && this.eastOpen[x - 1][z]) neighbors.add(new CellPos(x - 1, z));
        if (z + 1 < this.cells && this.southOpen[x][z]) neighbors.add(new CellPos(x, z + 1));
        if (z > 0 && this.southOpen[x][z - 1]) neighbors.add(new CellPos(x, z - 1));
        return neighbors;
    }

    /**
     * The corridor cells reachable from {@code cell} in one step without going through a door.
     */
    public Set<CellPos> corridorNeighbors(CellPos cell) {
        Set<CellPos> neighbors = new LinkedHashSet<>();
        if (!this.isCorridor(cell)) return neighbors;
        for (CellPos next : this.openNeighbors(cell)) {
            if (this.isCorridor(next)) neighbors.add(next);
        }
        return neighbors;
    }

    /**
     * A corridor cell to drop a player in, never on a coin or right next to one.
     */
    public CellPos randomSpawn(Random random) {
        List<CellPos> corridors = new ArrayList<>();
        for (int x = 0; x < this.cells; x++) {
            for (int z = 0; z < this.cells; z++) {
                CellPos cell = new CellPos(x, z);
                if (this.isCorridor(cell) && this.coinSpots.stream().allMatch(coin -> coin.distance(cell) >= 2)) {
                    corridors.add(cell);
                }
            }
        }
        return corridors.get(random.nextInt(corridors.size()));
    }

    /**
     * The block in the middle of a cell, at floor level + 1 (where something standing in it is).
     */
    public static BlockPos blockCenter(CellPos cell, BlockPos origin) {
        return origin.add(cell.x() * CELL + CELL / 2, 1, cell.z() * CELL + CELL / 2);
    }

    public static CellPos cellAt(BlockPos pos, BlockPos origin) {
        return new CellPos(Math.floorDiv(pos.getX() - origin.getX(), CELL), Math.floorDiv(pos.getZ() - origin.getZ(), CELL));
    }

    /**
     * How many blocks the maze spans along x and z, walls included.
     */
    public int blockSize() {
        return this.cells * CELL + 1;
    }

    // ------------------------------------------------------------------------------------------------
    // Generation
    // ------------------------------------------------------------------------------------------------

    // Square halls of 3x3 or 4x4 cells, away from the outer wall and from each other, all their inner walls open
    private void placeHalls(Random random, int wanted) {
        for (int attempt = 0; attempt < 400 * wanted && this.hallCount < wanted; attempt++) {
            int size = 3 + random.nextInt(2);
            if (size + 2 > this.cells) break;
            int x0 = 1 + random.nextInt(this.cells - size - 1);
            int z0 = 1 + random.nextInt(this.cells - size - 1);
            boolean free = true;
            for (int x = x0 - 1; x <= x0 + size && free; x++) {
                for (int z = z0 - 1; z <= z0 + size && free; z++) {
                    if (x >= this.cells || z >= this.cells || this.hall[x][z]) free = false;
                }
            }
            if (!free) continue;
            for (int x = x0; x < x0 + size; x++) {
                for (int z = z0; z < z0 + size; z++) {
                    this.hall[x][z] = true;
                    if (x + 1 < x0 + size) this.eastOpen[x][z] = true;
                    if (z + 1 < z0 + size) this.southOpen[x][z] = true;
                }
            }
            this.hallCount++;
        }
    }

    // Rooms never touch each other, a hall nor the outer wall, so the corridors around them stay connected
    private void placeRooms(Random random) {
        int attempts = this.cells * this.cells / 3;
        for (int attempt = 0; attempt < attempts; attempt++) {
            int w = 2 + random.nextInt(2);
            int d = 2 + random.nextInt(2);
            int x0 = 1 + random.nextInt(this.cells - w - 1);
            int z0 = 1 + random.nextInt(this.cells - d - 1);
            if (x0 + w >= this.cells || z0 + d >= this.cells) continue;
            if (!this.freeAround(x0, z0, w, d)) continue;

            int room = this.roomCount++;
            for (int x = x0; x < x0 + w; x++) {
                for (int z = z0; z < z0 + d; z++) {
                    this.kind[x][z] = room;
                    if (x + 1 < x0 + w) this.eastOpen[x][z] = true;
                    if (z + 1 < z0 + d) this.southOpen[x][z] = true;
                }
            }
            if (this.roomCount >= this.cells * this.cells / 20) break;
        }
    }

    private boolean freeAround(int x0, int z0, int w, int d) {
        for (int x = x0 - 1; x <= x0 + w; x++) {
            for (int z = z0 - 1; z <= z0 + d; z++) {
                if (this.kind[x][z] != CORRIDOR || this.hall[x][z]) return false;
            }
        }
        return true;
    }

    // A randomized depth first maze over the corridor cells, then a few extra openings so there is more than one way
    private void carveCorridors(Random random) {
        CellPos start = null;
        for (int x = 0; x < this.cells && start == null; x++) {
            for (int z = 0; z < this.cells && start == null; z++) {
                if (this.kind[x][z] == CORRIDOR) start = new CellPos(x, z);
            }
        }

        boolean[][] visited = new boolean[this.cells][this.cells];
        Deque<CellPos> stack = new ArrayDeque<>();
        stack.push(start);
        visited[start.x()][start.z()] = true;
        while (!stack.isEmpty()) {
            CellPos cell = stack.peek();
            List<CellPos> options = new ArrayList<>();
            for (CellPos next : this.gridNeighbors(cell)) {
                if (this.kind[next.x()][next.z()] == CORRIDOR && !visited[next.x()][next.z()]) options.add(next);
            }
            if (options.isEmpty()) {
                stack.pop();
                continue;
            }
            CellPos next = options.get(random.nextInt(options.size()));
            this.open(cell, next);
            visited[next.x()][next.z()] = true;
            stack.push(next);
        }

        for (int x = 0; x < this.cells; x++) {
            for (int z = 0; z < this.cells; z++) {
                if (this.kind[x][z] != CORRIDOR) continue;
                CellPos cell = new CellPos(x, z);
                if (x + 1 < this.cells && this.kind[x + 1][z] == CORRIDOR && random.nextInt(4) == 0) this.open(cell, new CellPos(x + 1, z));
                if (z + 1 < this.cells && this.kind[x][z + 1] == CORRIDOR && random.nextInt(4) == 0) this.open(cell, new CellPos(x, z + 1));
            }
        }
        // Dead ends are claustrophobic: open each one into another corridor next to it, where there is one
        for (int x = 0; x < this.cells; x++) {
            for (int z = 0; z < this.cells; z++) {
                CellPos cell = new CellPos(x, z);
                if (!this.isCorridor(cell) || this.corridorNeighbors(cell).size() != 1) continue;
                List<CellPos> options = new ArrayList<>();
                for (CellPos next : this.gridNeighbors(cell)) {
                    if (this.isCorridor(next) && !this.openNeighbors(cell).contains(next)) options.add(next);
                }
                if (!options.isEmpty()) this.open(cell, options.get(random.nextInt(options.size())));
            }
        }
    }

    private void placeDoors(Random random) {
        for (int room = 0; room < this.roomCount; room++) {
            List<Door> options = new ArrayList<>();
            for (int x = 0; x < this.cells; x++) {
                for (int z = 0; z < this.cells; z++) {
                    if (this.kind[x][z] != room) continue;
                    CellPos cell = new CellPos(x, z);
                    for (CellPos next : this.gridNeighbors(cell)) {
                        if (this.kind[next.x()][next.z()] == CORRIDOR) options.add(new Door(next, cell, room));
                    }
                }
            }
            Collections.shuffle(options, random);
            int count = Math.min(options.size(), 2 + random.nextInt(3));
            this.doors.addAll(options.subList(0, count));
        }
    }

    private void placeSnacks(Random random) {
        for (int room = 0; room < this.roomCount; room++) {
            List<CellPos> roomCells = new ArrayList<>();
            for (int x = 0; x < this.cells; x++) {
                for (int z = 0; z < this.cells; z++) {
                    if (this.kind[x][z] == room) roomCells.add(new CellPos(x, z));
                }
            }
            Collections.shuffle(roomCells, random);
            this.snackSpots.addAll(roomCells.subList(0, Math.min(roomCells.size(), 1 + random.nextInt(2))));
        }
    }

    // Spread out: each new coin goes to the corridor cell farthest from every coin placed so far
    private void placeCoins(Random random, int count) {
        List<CellPos> corridors = new ArrayList<>();
        for (int x = 0; x < this.cells; x++) {
            for (int z = 0; z < this.cells; z++) {
                if (this.kind[x][z] == CORRIDOR) corridors.add(new CellPos(x, z));
            }
        }
        this.coinSpots.add(corridors.get(random.nextInt(corridors.size())));
        while (this.coinSpots.size() < count) {
            CellPos best = null;
            int bestDistance = -1;
            for (CellPos cell : corridors) {
                int nearest = Integer.MAX_VALUE;
                for (CellPos coin : this.coinSpots) nearest = Math.min(nearest, coin.distance(cell));
                if (nearest > bestDistance) {
                    bestDistance = nearest;
                    best = cell;
                }
            }
            this.coinSpots.add(best);
        }
    }

    private List<CellPos> gridNeighbors(CellPos cell) {
        List<CellPos> neighbors = new ArrayList<>(4);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            CellPos next = new CellPos(cell.x() + d[0], cell.z() + d[1]);
            if (this.inside(next)) neighbors.add(next);
        }
        return neighbors;
    }

    private void open(CellPos a, CellPos b) {
        if (a.x() != b.x()) this.eastOpen[Math.min(a.x(), b.x())][a.z()] = true;
        else this.southOpen[a.x()][Math.min(a.z(), b.z())] = true;
    }

    // ------------------------------------------------------------------------------------------------
    // Blocks
    // ------------------------------------------------------------------------------------------------

    /**
     * Writes the maze with its north west corner at {@code origin} (the floor is at origin y). Half of the doors
     * start open.
     */
    public void write(Sink sink, BlockPos origin) {
        int size = this.blockSize();
        for (int bx = 0; bx < size; bx++) {
            for (int bz = 0; bz < size; bz++) {
                int x = origin.getX() + bx;
                int z = origin.getZ() + bz;
                if (!sink.contains(x, z)) continue;
                boolean wall = this.isWall(bx, bz);
                // A column is tall when every cell it touches is a hall; where a hall meets a corridor, the wall
                // above the corridor's ceiling closes off the hall's taller room
                int touching = 0, halls = 0;
                for (int[] d : new int[][]{{0, 0}, {-1, 0}, {0, -1}, {-1, -1}}) {
                    boolean onLineX = bx % CELL == 0, onLineZ = bz % CELL == 0;
                    if ((d[0] != 0 && !onLineX) || (d[1] != 0 && !onLineZ)) continue;
                    CellPos cell = new CellPos(Math.floorDiv(bx + d[0], CELL), Math.floorDiv(bz + d[1], CELL));
                    if (!this.inside(cell)) continue;
                    touching++;
                    if (this.isHall(cell)) halls++;
                }
                boolean tall = touching > 0 && halls == touching;
                int top = (tall ? HALL_HEIGHT : CORRIDOR_HEIGHT) + 1;
                // Tiles in the halls and in the safe rooms, carpet in the corridors
                CellPos cell = new CellPos(bx / CELL, bz / CELL);
                boolean tiled = tall || !wall && this.roomAt(cell).isPresent();
                sink.set(x, origin.getY(), z, tiled ? FunLobbyLayout.floorTile(x, z) : FunLobbyLayout.CARPET);
                boolean light = !wall && bx % CELL == CELL / 2 && bz % CELL == CELL / 2 && ((bx / CELL) + (bz / CELL)) % 3 == 0;
                sink.set(x, origin.getY() + top, z, light ? FunLobbyLayout.LIGHT : FunLobbyLayout.CEILING);
                // Where two lines of wall meet stands a post
                boolean post = bx % CELL == 0 && bz % CELL == 0;
                for (int y = 1; y < top; y++) {
                    sink.set(x, origin.getY() + y, z, !wall ? AIR : post && y < top - 1 ? POST : FunLobbyLayout.wall(x, y, z, top - 1));
                }
                if (halls > 0 && !tall) {
                    for (int y = top + 1; y <= HALL_HEIGHT + 1; y++) {
                        sink.set(x, origin.getY() + y, z, y == HALL_HEIGHT ? FunLobbyLayout.FRIEZE : FunLobbyLayout.WALL);
                    }
                }
                if (wall) continue;
                int strewn = FunLobbyLayout.strewn(x + (int) this.seed, z, 46);
                if (strewn < 2) sink.set(x, origin.getY() + 1, z, FunLobbyLayout.CONFETTI);
                if (strewn == 5 && !light) sink.set(x, origin.getY() + top - 1, z, FunLobbyLayout.STREAMER);
                // Left behind in the corners where two walls meet: a balloon, or in the safe rooms something better
                if (bx % CELL == 1 && bz % CELL == 1 && this.isWall(bx - 1, bz) && this.isWall(bx, bz - 1)) {
                    if (this.roomAt(cell).isPresent()) {
                        sink.set(x, origin.getY() + 1, z, strewn % 2 == 0 ? FunLobbyLayout.arcade("south") : FunLobbyLayout.present(strewn));
                    } else if (strewn % 3 == 0) {
                        sink.set(x, origin.getY() + 1, z, FunLobbyLayout.balloon(strewn / 3));
                    }
                }
            }
        }
        // The halls: a party table with a cake or a present, or a bunch of balloons, in a corner of each cell (never in
        // the middle, where players appear and coins float), bunting hanging from the high ceiling
        for (int cx = 0; cx < this.cells; cx++) {
            for (int cz = 0; cz < this.cells; cz++) {
                if (!this.hall[cx][cz]) continue;
                int x = origin.getX() + cx * CELL + 1, z = origin.getZ() + cz * CELL + 1;
                // Each block checked on its own: the build queue writes one 16x16 area at a time
                if (sink.contains(x, z)) {
                    boolean table = (cx + cz) % 2 == 0;
                    sink.set(x, origin.getY() + 1, z, table ? TABLE : FunLobbyLayout.BALLOONS);
                    if (table) sink.set(x, origin.getY() + 2, z, cx % 2 == 0 ? FunLobbyLayout.CAKE : FunLobbyLayout.present(cx + cz));
                }
                for (int k = 1; k < CELL; k++) {
                    if (sink.contains(origin.getX() + cx * CELL + k, origin.getZ() + cz * CELL + CELL / 2)) {
                        sink.set(origin.getX() + cx * CELL + k, origin.getY() + HALL_HEIGHT, origin.getZ() + cz * CELL + CELL / 2, FunLobbyLayout.garland("north"));
                    }
                }
            }
        }

        Random random = new Random(this.seed);
        for (Door door : this.doors) {
            this.writeDoor(sink, origin, door, random.nextBoolean());
        }
        for (CellPos snack : this.snackSpots) {
            BlockPos center = blockCenter(snack, origin);
            for (int side = -1; side <= 1; side += 2) {
                if (!sink.contains(center.getX() + side, center.getZ())) continue;
                sink.set(center.getX() + side, center.getY(), center.getZ(), FunLobbyLayout.chair(snack.x() + side, side < 0 ? "east" : "west"));
            }
            if (!sink.contains(center.getX(), center.getZ())) continue;
            sink.set(center.getX(), center.getY(), center.getZ(), TABLE);
            sink.set(center.getX(), center.getY() + 1, center.getZ(), SNACK);
        }
    }

    // A wall block unless it is inside a cell or an opening between two connected cells
    private boolean isWall(int bx, int bz) {
        boolean wallX = bx % CELL == 0;
        boolean wallZ = bz % CELL == 0;
        int cx = bx / CELL;
        int cz = bz / CELL;
        if (wallX && wallZ) return true;
        if (wallX) {
            return cx == 0 || cx >= this.cells || cz >= this.cells || !this.eastOpen[cx - 1][cz];
        }
        if (wallZ) {
            return cz == 0 || cz >= this.cells || cx >= this.cells || !this.southOpen[cx][cz - 1];
        }
        return false;
    }

    /**
     * The lower block of a door: in the middle of the 3 wide wall between its two cells.
     */
    public static BlockPos doorBlock(Door door, BlockPos origin) {
        CellPos a = door.corridorSide();
        CellPos b = door.roomSide();
        if (a.x() != b.x()) {
            return origin.add(Math.max(a.x(), b.x()) * CELL, 1, a.z() * CELL + CELL / 2);
        }
        return origin.add(a.x() * CELL + CELL / 2, 1, Math.max(a.z(), b.z()) * CELL);
    }

    private void writeDoor(Sink sink, BlockPos origin, Door door, boolean open) {
        CellPos a = door.corridorSide();
        CellPos b = door.roomSide();
        String facing = a.x() != b.x() ? (b.x() > a.x() ? "east" : "west") : (b.z() > a.z() ? "south" : "north");
        BlockPos pos = doorBlock(door, origin);
        int x = pos.getX();
        int z = pos.getZ();
        if (!sink.contains(x, z)) return;
        String state = "facing=" + facing + ",hinge=left,open=" + open;
        sink.set(x, origin.getY() + 1, z, Piece.of(MOD + "party_door", state + ",half=lower"));
        sink.set(x, origin.getY() + 2, z, Piece.of(MOD + "party_door", state + ",half=upper"));
    }
}
