package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import com.sp.world.generation.chunk_generator.Level94Layout;
import com.sp.world.generation.chunk_generator.Level94Layout.Facing;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * A piece of a level at its real size, for the tube of a FUN slide to go through: made of the very structures the level
 * is generated from (or, for Level 94, by the code that generates it), inside a box closed all round. The tube comes in
 * through the west wall and goes out through the east one, along the {@link Plan#line} row.
 */
public final class SlideScene {
    /**
     * What the ride has to know of a level, the same on the server and on every client.
     *
     * @param length blocks along the tube, walls included, as are the other two
     * @param line   the row (Z) the middle of the tube runs over
     * @param in     how high over the bottom of the box the rider's eyes come in
     * @param out    how high they go out
     * @param from   where along the box they start to go down from one to the other
     * @param to     and where they are down
     * @param tube   how wide the tube is in there, 1 being its usual size
     */
    public record Plan(int length, int height, int width, int line, double in, double out, double from, double to, double tube) {
        /**
         * How high the rider's eyes are over the bottom of the box, {@code x} blocks into it.
         */
        public double eyes(double x) {
            double t = MathHelper.clamp((x - this.from) / (this.to - this.from), 0, 1);
            return MathHelper.lerp(t * t * (3 - 2 * t), this.in, this.out);
        }
    }

    // How high the middle of the tube is over the eyes, and how thick it is
    public static final double RAISED = 0.3, RADIUS = 1.55;

    private static final Map<String, Plan> PLANS = Map.of(
            // Between two rows of pillars, as high as somebody walking there
            "level1", new Plan(50, 9, 66, 32, 3.7, 3.7, 0, 1, 1),
            // Down the middle of a passage three blocks high, so the tube gets narrower
            "level2", new Plan(47, 7, 9, 4, 3.2, 3.2, 0, 1, 0.84),
            // Halfway up two of the great halls, over the pools and between the columns and their arches
            "poolrooms", new Plan(58, 26, 34, 17, 10.2, 10.2, 0, 1, 0.94),
            // Down to the tips of the grass
            "inf_grass", new Plan(50, 24, 66, 33, 9, 5.2, 4, 40, 1),
            // Over the road, under the canopy, through the window and over the shelves of the shop
            "level324", new Plan(58, 19, 54, 30, 10.2, 7.2, 1, 13, 0.94),
            // From over the roofs down to a street
            "level94", new Plan(66, 28, 66, 33, 14, 4.7, 4, 50, 1));

    // The layer of the ground grass grows on, in the levels that have it
    private static final Map<String, Integer> GRASS = Map.of("inf_grass", 1, "level324", 3, "level94", 2);

    // The levels with no other light than their lamps
    private static final Set<String> DARK = Set.of("level1", "level2", "level324");

    private static final Piece AIR = FunMazeLayout.AIR;
    private static final Piece SKY = mod("pool_sky");
    private static final String WATER = "minecraft:water";

    private final Plan plan;
    private final Piece[][][] blocks;

    public static Plan plan(String level) {
        Plan plan = PLANS.get(level);
        if (plan == null) throw new IllegalArgumentException("Nothing to show of " + level);
        return plan;
    }

    /**
     * The layer of the box whose blocks grass grows on, -1 where there is none.
     */
    public static int grassLayer(String level) {
        return GRASS.getOrDefault(level, -1);
    }

    public static boolean isDark(String level) {
        return DARK.contains(level);
    }

    public static SlideScene of(String level) {
        SlideScene scene = new SlideScene(plan(level));
        switch (level) {
            case "level1" -> scene.warehouse();
            case "level2" -> scene.pipes();
            case "poolrooms" -> scene.pools();
            case "inf_grass" -> scene.field();
            case "level324" -> scene.gasStation();
            case "level94" -> scene.town();
            default -> throw new IllegalArgumentException("Nothing to show of " + level);
        }
        scene.makeWay();
        return scene;
    }

    private SlideScene(Plan plan) {
        this.plan = plan;
        this.blocks = new Piece[plan.length()][plan.height()][plan.width()];
    }

    public Plan plan() {
        return this.plan;
    }

    /**
     * The block at a place counted from the north west bottom corner.
     */
    public Piece at(int x, int y, int z) {
        return this.blocks[x][y][z];
    }

    /**
     * One number for every column of blocks, those of the row Z = 0 first: bit Y is on where there is such a block.
     */
    public int[] columns(Predicate<Piece> which) {
        int[] columns = new int[this.plan.length() * this.plan.width()];
        for (int i = 0; i < columns.length; i++) {
            for (int y = 0; y < this.plan.height(); y++) {
                if (which.test(this.at(i % this.plan.length(), y, i / this.plan.length()))) columns[i] |= 1 << y;
            }
        }
        return columns;
    }

    static boolean isWater(Piece piece) {
        return piece.id().equals(WATER);
    }

    // ------------------------------------------------------------------------------------------------
    // The levels
    // ------------------------------------------------------------------------------------------------

    private void warehouse() {
        this.box(mod("concrete6"));
        this.place("level1/megaroom1", 1, 1, 0, -15);
    }

    // The real passage is two blocks wide: here the one that is free is three, with its pipes on both sides
    private void pipes() {
        this.box(mod("concrete9"));
        String[][] rooms = {{"room2", "room12"}, {"room4", "room13"}, {"room14", "room3"}};
        for (int i = 0; i < rooms.length; i++) {
            // Each room starts with a door frame, left out
            int start = 1 + 15 * i;
            for (int side = 0; side < 2; side++) {
                boolean south = side == 0;
                // The rooms run north to south. Turned so their pipes are at the outer side
                read("level2/" + rooms[i][side]).forEach((x, y, z, piece) -> {
                    if (z == 0 || x == 0) return;
                    int out = this.plan.line() + (south ? x : -x), along = start + (south ? 15 - z : z - 1);
                    this.set(along, y + 1, out, turned(piece, south));
                    // The middle: floor and ceiling as beside it, no lamp
                    if (x == 1 && south) this.set(along, y + 1, this.plan.line(), y == 0 || y == 4 ? piece : AIR);
                });
            }
        }
    }

    private void pools() {
        this.box(mod("pool_tiles"));
        this.place("poolrooms/sky/megaroom_24x32_3", 2, 33, -1, 1);
        this.place("poolrooms/sky/megaroom_32x32_1", 2, 1, -1, 1);
        // Over the lower ceiling of the first hall
        for (int x = 1; x <= 32; x++) {
            for (int z = 1; z <= 32; z++) this.set(x, 24, z, mod("pool_tiles"));
        }
        this.light(5, 14);
    }

    private void field() {
        this.box(SKY);
        this.fill(0, this.plan.length() - 1, 0, 1, 0, this.plan.width() - 1, (x, z) -> mod("dirt"));
        int line = this.plan.line();
        for (int x = 9; x < 50; x += 16) {
            for (int z = line - 28; z < 66; z += 21) this.place("inf_grass/utility_pole", 0, x, 2, z);
        }
        this.place("inf_grass/feature3", 0, 30, 2, line - 14);
        this.place("inf_grass/feature2", 0, 27, 2, line + 7);
        this.light(5, 15);
    }

    private void gasStation() {
        this.box(Piece.of("minecraft:black_concrete"));
        // The road runs north to south, a block away from the station
        this.fill(1, this.plan.length() - 2, 2, 2, 1, this.plan.width() - 2, (x, z) -> mod("concrete11"));
        this.fill(1, this.plan.length() - 2, 3, 3, 1, this.plan.width() - 2, (x, z) -> mod(x >= 7 && x < 15 ? "road" : "red_dirt"));
        this.place("level324/gas_station", 65, 15, -63, 13);
        this.light(5, 11);
    }

    // The two blocks of this world's Level 94, near its spawn, with the most houses along their street
    private void town() {
        this.box(SKY);
        int bestI = 1, bestJ = 2, most = -1;
        for (int region = 0; region < 4; region++) {
            for (int li = 1; li <= Level94Layout.REGION_W - 3; li++) {
                for (int lj = 2; lj <= Level94Layout.REGION_H - 2; lj++) {
                    int i = li - Level94Layout.REGION_W * (region & 1), j = lj - Level94Layout.REGION_H * (region >> 1);
                    if (!Level94Layout.hasStreet(i, j, Facing.EAST) || !Level94Layout.hasStreet(i + 1, j, Facing.EAST)) continue;
                    int houses = 0;
                    for (int block = i; block <= i + 1; block++) {
                        for (int side = 0; side < 2; side++) {
                            if (Level94Layout.lot(block, j, side, 0) != null) houses++;
                            if (Level94Layout.lot(block, j - 1, side, 1) != null) houses++;
                        }
                    }
                    if (houses > most) {
                        most = houses;
                        bestI = i;
                        bestJ = j;
                    }
                }
            }
        }
        int minX = bestI * Level94Layout.GRID + 2, minZ = bestJ * Level94Layout.GRID - this.plan.line() + 1;
        int maxX = minX + this.plan.length() - 3, maxZ = minZ + this.plan.width() - 3;
        Sink sink = new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
            }

            @Override
            public void set(int x, int y, int z, Piece piece) {
                int up = y - Level94Layout.BASE_Y + 2;
                if (this.contains(x, z) && up >= 0 && up < SlideScene.this.plan.height() - 1) SlideScene.this.set(x - minX + 1, up, z - minZ + 1, piece);
            }
        };
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) Level94Blueprint.fillColumn(sink, x, z, Level94Layout.BASE_Y - 2);
        }
        Level94Blueprint.placeFeatures(sink, minX, minZ, maxX, maxZ);
        this.light(5, 15);
    }

    // ------------------------------------------------------------------------------------------------
    // Blocks
    // ------------------------------------------------------------------------------------------------

    private interface Blocks {
        void set(int x, int y, int z, Piece piece);
    }

    private interface Structure {
        void forEach(Blocks blocks);
    }

    private static Piece mod(String name) {
        return Piece.of("spb-revamped:" + name);
    }

    private void set(int x, int y, int z, Piece piece) {
        this.blocks[x][y][z] = piece;
    }

    private void fill(int x0, int x1, int y0, int y1, int z0, int z1, BiFunction<Integer, Integer, Piece> piece) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) this.set(x, y, z, piece.apply(x, z));
            }
        }
    }

    // Walls, floor and ceiling of one block, and nothing inside
    private void box(Piece wall) {
        Plan p = this.plan;
        this.fill(0, p.length() - 1, 0, p.height() - 1, 0, p.width() - 1, (x, z) -> wall);
        this.fill(1, p.length() - 2, 1, p.height() - 2, 1, p.width() - 2, (x, z) -> AIR);
    }

    // A structure of the mod from its layer minY up, moved that far, as much of it as fits between the walls
    private void place(String structure, int minY, int dx, int dy, int dz) {
        read(structure).forEach((x, y, z, piece) -> {
            int atX = x + dx, atY = y + dy, atZ = z + dz;
            if (y < minY || atX < 1 || atY < 1 || atZ < 1 || atX > this.plan.length() - 2 || atY > this.plan.height() - 2 || atZ > this.plan.width() - 2) return;
            this.set(atX, atY, atZ, piece);
        });
    }

    // From the file the game itself reads, without a running game: this is worked out in the tests too
    private static Structure read(String name) {
        NbtCompound nbt;
        try (InputStream in = Objects.requireNonNull(SlideScene.class.getResourceAsStream("/data/spb-revamped/structures/" + name + ".nbt"), name)) {
            nbt = NbtIo.readCompressed(in);
        } catch (IOException e) {
            throw new UncheckedIOException(name, e);
        }
        List<Piece> palette = nbt.getList("palette", NbtElement.COMPOUND_TYPE).stream().map(NbtCompound.class::cast).map(state -> {
            NbtCompound properties = state.getCompound("Properties");
            StringJoiner joined = new StringJoiner(",");
            for (String key : properties.getKeys()) joined.add(key + "=" + properties.getString(key));
            return Piece.of(state.getString("Name"), joined.toString());
        }).toList();
        NbtList blocks = nbt.getList("blocks", NbtElement.COMPOUND_TYPE);
        return each -> {
            for (int i = 0; i < blocks.size(); i++) {
                NbtCompound block = blocks.getCompound(i);
                NbtList at = block.getList("pos", NbtElement.INT_TYPE);
                each.set(at.getInt(0), at.getInt(1), at.getInt(2), palette.get(block.getInt("state")));
            }
        };
    }

    // A quarter turn, clockwise or not, of the way a block faces
    private static Piece turned(Piece piece, boolean clockwise) {
        String properties = piece.properties();
        for (Facing facing : Facing.values()) {
            String faces = "facing=" + facing.id();
            if (properties.contains(faces)) {
                Facing to = clockwise ? facing.clockwise() : facing.clockwise().opposite();
                return Piece.of(piece.id(), properties.replace(faces, "facing=" + to.id()));
            }
        }
        return piece;
    }

    // Lights every few blocks of the air: the FUN dimension has no sky
    private void light(int every, int level) {
        Piece light = Piece.of("minecraft:light", "level=" + level);
        for (int x = 1 + every / 2; x < this.plan.length() - 1; x += every) {
            for (int z = 1 + every / 2; z < this.plan.width() - 1; z += every) {
                for (int y = 4; y < this.plan.height() - 1; y += every) {
                    if (this.at(x, y, z).equals(AIR)) this.set(x, y, z, light);
                }
            }
        }
    }

    /**
     * Whether something at that place would be inside the tube.
     */
    public static boolean inTube(Plan plan, int x, int y, int z) {
        double radius = (RADIUS + 0.03) * plan.tube();
        for (double at = x; at <= x + 1; at += 0.5) {
            double middle = plan.eyes(at) + RAISED;
            double up = middle - MathHelper.clamp(middle, y, y + 1), side = plan.line() + 0.5 - MathHelper.clamp(plan.line() + 0.5, z, z + 1);
            if (Math.hypot(up, side) < radius) return true;
        }
        return false;
    }

    /**
     * Lamps on a ceiling are only an eighth of a block thick: the tube fits under them.
     */
    static boolean leavesRoom(Piece piece) {
        return piece.equals(AIR) || piece.id().equals("minecraft:light") || piece.properties().contains("face=ceiling");
    }

    private void makeWay() {
        for (int x = 0; x < this.plan.length(); x++) {
            for (int y = 0; y < this.plan.height(); y++) {
                for (int z = 0; z < this.plan.width(); z++) {
                    if (inTube(this.plan, x, y, z) && !leavesRoom(this.at(x, y, z))) this.set(x, y, z, AIR);
                }
            }
        }
    }
}
