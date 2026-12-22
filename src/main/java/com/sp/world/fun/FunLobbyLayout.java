package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The FUN lobby: a big children's party hall to rest in before the real level: white walls with painted columns, a
 * checkered tile floor, bunting across the ceiling. A stage in the middle with the main partygoer, long banquet
 * tables, a ball pit in one corner, columns hung with balloons, and the three slide entrances on the north wall:
 * striped arches with steps up to a dark round mouth.
 * The room is {@link #SIZE} wide, centered on x = z = 0, with its floor at {@link #FLOOR_Y}.
 */
public final class FunLobbyLayout {
    public static final int SIZE = 56;
    public static final int HEIGHT = 10;
    public static final int FLOOR_Y = 40;
    private static final int HALF = SIZE / 2;
    private static final int NORTH_WALL_Z = -HALF - 1;
    // The dark tunnel behind each slide mouth, before the ride jumps to the real tube
    private static final int TUNNEL = 10;
    private static final String MOD = "spb-revamped:";

    public static final Piece AIR = Piece.of("minecraft:air");
    static final Piece TILE_WHITE = Piece.of(MOD + "fun_tile_white");
    static final Piece TILE_YELLOW = Piece.of(MOD + "fun_tile_yellow");
    static final Piece TILE_BLUE = Piece.of(MOD + "fun_tile_blue");
    static final Piece WALL = Piece.of(MOD + "fun_wallpaper");
    static final Piece WAINSCOT = Piece.of(MOD + "fun_wainscot");
    static final Piece CEILING = Piece.of(MOD + "fun_ceiling");
    static final Piece LIGHT = Piece.of(MOD + "fun_light");
    // The painted columns that break up the white walls
    static final Piece[] PILLARS = {Piece.of("minecraft:green_concrete"), Piece.of("minecraft:blue_concrete"), Piece.of("minecraft:yellow_concrete"),
            Piece.of("minecraft:red_concrete")};
    // A painted column every so many blocks along a wall
    private static final int PILLAR_EVERY = 8;
    static final Piece TABLE = Piece.of(MOD + "party_table");
    static final Piece CAKE = Piece.of("minecraft:cake");
    static final Piece CANDLE_CAKE = Piece.of("minecraft:candle_cake", "lit=true");
    static final Piece CONFETTI = Piece.of(MOD + "confetti");
    static final Piece[] BALLOONS = {Piece.of(MOD + "balloon_red"), Piece.of(MOD + "balloon_blue"), Piece.of(MOD + "balloon_yellow")};
    static final Piece GARLAND_X = Piece.of(MOD + "garland", "facing=north");
    static final Piece GARLAND_Z = Piece.of(MOD + "garland", "facing=east");
    static final Piece STAGE = Piece.of("minecraft:dark_oak_planks");
    static final Piece CURTAIN = Piece.of("minecraft:red_wool");
    // Presents on the tables and the balls of the pit: faded colours
    static final Piece[] DULL = {Piece.of("minecraft:red_terracotta"), Piece.of("minecraft:yellow_terracotta"), Piece.of("minecraft:cyan_terracotta"),
            Piece.of("minecraft:light_blue_terracotta"), Piece.of("minecraft:lime_terracotta")};
    private static final int[] TABLE_ROWS = {-18, -12, 12, 18};
    private static final int[][] COLUMNS = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}};

    private FunLobbyLayout() {}

    /**
     * Where a player steps to go down each slide: into the round mouth in the north wall, at the top of its steps.
     */
    public static Map<SlideColor, BlockPos> slideEntrances() {
        Map<SlideColor, BlockPos> entrances = new EnumMap<>(SlideColor.class);
        entrances.put(SlideColor.RED, new BlockPos(-12, FLOOR_Y + 3, NORTH_WALL_Z));
        entrances.put(SlideColor.BLUE, new BlockPos(0, FLOOR_Y + 3, NORTH_WALL_Z));
        entrances.put(SlideColor.YELLOW, new BlockPos(12, FLOOR_Y + 3, NORTH_WALL_Z));
        return entrances;
    }

    /**
     * Every block of the long banquet tables.
     */
    public static List<BlockPos> tables() {
        List<BlockPos> tables = new ArrayList<>();
        for (int x : TABLE_ROWS) {
            for (int z = -14; z <= 14; z++) {
                tables.add(new BlockPos(x, FLOOR_Y + 1, z));
            }
        }
        return tables;
    }

    /**
     * The stage in the middle of the room, one block high.
     */
    public static BlockBox stage() {
        return new BlockBox(-3, FLOOR_Y + 1, -3, 3, FLOOR_Y + 1, 3);
    }

    /**
     * The ball pit in the south west corner, its rim included.
     */
    public static BlockBox ballPit() {
        return new BlockBox(-HALF + 1, FLOOR_Y + 1, HALF - 8, -HALF + 8, FLOOR_Y + 1, HALF - 1);
    }

    /**
     * Where the main partygoer stands with its balloon: on the stage.
     */
    public static BlockPos center() {
        return new BlockPos(0, FLOOR_Y + 2, 0);
    }

    /**
     * Where the lobby partygoers stand: the main one on the stage, six around it.
     */
    public static List<BlockPos> partygoerSpots() {
        List<BlockPos> spots = new ArrayList<>();
        spots.add(center());
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(60 * k);
            spots.add(new BlockPos((int) Math.round(6 * Math.cos(a)), FLOOR_Y + 1, (int) Math.round(6 * Math.sin(a))));
        }
        return spots;
    }

    /**
     * Where players appear, at the south end looking at the slides.
     */
    public static BlockPos spawn() {
        return new BlockPos(0, FLOOR_Y + 1, 22);
    }

    public static boolean contains(BlockPos pos) {
        return pos.getX() >= -HALF - 1 && pos.getX() <= HALF && pos.getZ() >= NORTH_WALL_Z - TUNNEL - 1 && pos.getZ() <= HALF
                && pos.getY() >= FLOOR_Y && pos.getY() <= FLOOR_Y + HEIGHT + 1;
    }

    /**
     * The floor tile of a column, in the lobby and in the maze: a checker of white with yellow and blue, each
     * colour running in diagonals.
     */
    public static Piece floorTile(int x, int z) {
        if (Math.floorMod(x + z, 2) == 0) return TILE_WHITE;
        return Math.floorMod(x - z, 4) == 1 ? TILE_YELLOW : TILE_BLUE;
    }

    /**
     * The painted column number {@code n} along a wall: green, blue, yellow, red, and round again.
     */
    public static Piece pillar(int n) {
        return PILLARS[Math.floorMod(n, PILLARS.length)];
    }

    /**
     * Every block {@link #write} may touch.
     */
    public static BlockBox box() {
        return new BlockBox(-HALF - 1, FLOOR_Y, NORTH_WALL_Z - TUNNEL - 1, HALF, FLOOR_Y + HEIGHT + 1, HALF);
    }

    public static void write(Sink sink) {
        int top = FLOOR_Y + HEIGHT + 1;
        for (int x = -HALF - 1; x <= HALF; x++) {
            for (int z = -HALF - 1; z <= HALF; z++) {
                if (!sink.contains(x, z)) continue;
                boolean wall = x == -HALF - 1 || x == HALF || z == -HALF - 1 || z == HALF;
                sink.set(x, FLOOR_Y, z, floorTile(x, z));
                // Few lights, far apart: the corners stay dim
                sink.set(x, top, z, wall || Math.floorMod(x, 9) != 0 || Math.floorMod(z, 9) != 0 ? CEILING : LIGHT);
                // White walls with a painted column every few blocks, never behind the arch of a slide
                int along = z == -HALF - 1 || z == HALF ? x : z;
                boolean pillar = wall && Math.floorMod(along, PILLAR_EVERY) == 0 && !(z == NORTH_WALL_Z && behindArch(x));
                for (int y = FLOOR_Y + 1; y < top; y++) {
                    sink.set(x, y, z, !wall ? AIR : pillar ? pillar(Math.floorDiv(along, PILLAR_EVERY)) : y == FLOOR_Y + 1 ? WAINSCOT : WALL);
                }
            }
        }

        decorate(sink, top);
        writeStage(sink);
        writeTables(sink);
        writeBallPit(sink);
        writeColumns(sink, top);
        writeEntrances(sink);
    }

    // Whether a column of the north wall is covered by the arch of a slide
    private static boolean behindArch(int x) {
        return slideEntrances().values().stream().anyMatch(mouth -> Math.abs(x - mouth.getX()) <= 3);
    }

    private static void put(Sink sink, int x, int y, int z, Piece piece) {
        if (sink.contains(x, z)) sink.set(x, y, z, piece);
    }

    // Confetti all over the floor, garlands along the walls and across the ceiling, balloons in the corners
    private static void decorate(Sink sink, int top) {
        List<BlockPos> clear = new ArrayList<>(partygoerSpots());
        clear.add(spawn());
        for (int x = -HALF; x < HALF; x++) {
            for (int z = -HALF; z < HALF; z++) {
                if (!sink.contains(x, z)) continue;
                BlockPos at = new BlockPos(x, FLOOR_Y + 1, z);
                if (!clear.contains(at) && Math.floorMod(x * 734287 + z * 912931, 9) < 5) {
                    sink.set(x, FLOOR_Y + 1, z, CONFETTI);
                }
                if (z == -HALF || z == HALF - 1 || z == 0) {
                    sink.set(x, top - 1, z, GARLAND_X);
                } else if (x == -HALF || x == HALF - 1 || x == 0) {
                    sink.set(x, top - 1, z, GARLAND_Z);
                }
            }
        }
        // A bunch of balloons in every corner but the ball pit's
        for (int[] corner : new int[][]{{-HALF, -HALF}, {HALF - 1, -HALF}, {HALF - 1, HALF - 1}}) {
            for (int i = 0; i < 3; i++) {
                put(sink, corner[0] + (corner[0] < 0 ? i : -i), FLOOR_Y + 1, corner[1], BALLOONS[i]);
            }
        }
    }

    // A wooden stage with a red curtain behind it
    private static void writeStage(Sink sink) {
        BlockBox stage = stage();
        for (int x = stage.getMinX(); x <= stage.getMaxX(); x++) {
            for (int z = stage.getMinZ(); z <= stage.getMaxZ(); z++) {
                put(sink, x, FLOOR_Y + 1, z, STAGE);
                put(sink, x, FLOOR_Y + 2, z, AIR);
            }
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
                put(sink, x, y, stage.getMinZ() - 1, CURTAIN);
            }
        }
    }

    // Long banquet tables: a cake on every third, a present on every fifth
    private static void writeTables(Sink sink) {
        List<BlockPos> tables = tables();
        for (int i = 0; i < tables.size(); i++) {
            BlockPos t = tables.get(i);
            put(sink, t.getX(), t.getY(), t.getZ(), TABLE);
            Piece on = i % 5 == 0 ? DULL[i % DULL.length] : i % 3 == 0 ? (i % 2 == 0 ? CANDLE_CAKE : CAKE) : AIR;
            put(sink, t.getX(), t.getY() + 1, t.getZ(), on);
        }
    }

    // A ball pit: a low rim, filled with faded coloured balls
    private static void writeBallPit(Sink sink) {
        BlockBox pit = ballPit();
        for (int x = pit.getMinX(); x <= pit.getMaxX(); x++) {
            for (int z = pit.getMinZ(); z <= pit.getMaxZ(); z++) {
                boolean rim = x == pit.getMinX() || x == pit.getMaxX() || z == pit.getMinZ() || z == pit.getMaxZ();
                put(sink, x, FLOOR_Y + 1, z, rim ? PILLARS[1] : DULL[Math.floorMod(x * 31 + z * 17, DULL.length)]);
            }
        }
    }

    // Four columns from the floor to the ceiling, each painted its own colour, a bunch of balloons at the foot of each
    private static void writeColumns(Sink sink, int top) {
        for (int k = 0; k < COLUMNS.length; k++) {
            int[] c = COLUMNS[k];
            for (int y = FLOOR_Y + 1; y < top; y++) {
                put(sink, c[0], y, c[1], pillar(k));
            }
            for (int i = 0; i < 3; i++) {
                put(sink, c[0] + (i - 1), FLOOR_Y + 1, c[1] + (c[1] < 0 ? -1 : 1), BALLOONS[i]);
            }
        }
    }

    private static void writeEntrances(Sink sink) {
        for (Map.Entry<SlideColor, BlockPos> entry : slideEntrances().entrySet()) {
            writeEntrance(sink, entry.getValue(), entry.getKey());
        }
    }

    // A striped plastic arch with a sign, plastic stairs with rails up to a round mouth (walked up: there is no
    // jumping in the Backrooms), and a dark tunnel behind it with the chute of the slide along its floor
    private static void writeEntrance(Sink sink, BlockPos mouth, SlideColor color) {
        int cx = mouth.getX();
        int w = NORTH_WALL_Z;
        Piece solid = entrancePiece(color), stripe = stripePiece(color), step = stairs(color, "north", "bottom");
        for (int x = cx - 1; x <= cx + 1; x++) {
            put(sink, x, FLOOR_Y + 1, w + 2, step);
            put(sink, x, FLOOR_Y + 2, w + 2, AIR);
            put(sink, x, FLOOR_Y + 3, w + 2, AIR);
            put(sink, x, FLOOR_Y + 1, w + 1, solid);
            put(sink, x, FLOOR_Y + 2, w + 1, step);
            put(sink, x, FLOOR_Y + 3, w + 1, AIR);
        }
        // Rails on both sides of the stairs, as high as the step beside them and one more
        for (int x : new int[]{cx - 2, cx + 2}) {
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 2; y++) {
                put(sink, x, y, w + 2, solid);
            }
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
                put(sink, x, y, w + 1, solid);
            }
        }
        // The arch on the face of the wall, the sign above, and the mouth in it: a square opening closed down to a
        // round hole by the ring that the block in its middle draws
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int y = FLOOR_Y + 2; y <= FLOOR_Y + 7; y++) {
                boolean opening = Math.abs(x - cx) <= 1 && y >= FLOOR_Y + 3 && y <= FLOOR_Y + 5;
                if (opening) {
                    put(sink, x, y, w, x == cx && y == FLOOR_Y + 4 ? mouthPiece(color) : AIR);
                } else {
                    put(sink, x, y, w, Math.floorMod(x + y, 2) == 0 ? solid : stripe);
                }
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            put(sink, x, FLOOR_Y + 8, w, Piece.of("minecraft:" + color.name().toLowerCase() + "_glazed_terracotta"));
        }
        // The tunnel: dark, no lights, the chute down its middle
        for (int z = w - TUNNEL - 1; z <= w - 1; z++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                for (int y = FLOOR_Y + 2; y <= FLOOR_Y + 6; y++) {
                    boolean inside = Math.abs(x - cx) <= 1 && y >= FLOOR_Y + 3 && y <= FLOOR_Y + 5 && z >= w - TUNNEL;
                    put(sink, x, y, z, inside ? AIR : solid);
                }
            }
            if (z >= w - TUNNEL) {
                put(sink, cx, FLOOR_Y + 3, z, chutePiece(color));
            }
        }
    }

    private static String colorName(SlideColor color) {
        return color.name().toLowerCase();
    }

    /**
     * The moulded plastic of a slide, on its arch, its stairs and its tube.
     */
    public static Piece entrancePiece(SlideColor color) {
        return Piece.of(MOD + "slide_plastic_" + colorName(color));
    }

    public static Piece stairs(SlideColor color, String facing, String half) {
        return Piece.of(MOD + "slide_stairs_" + colorName(color), "facing=" + facing + ",half=" + half);
    }

    /**
     * The round ring of a slide's mouth, in the middle of its 3x3 opening. Nothing to bump into.
     */
    public static Piece mouthPiece(SlideColor color) {
        return Piece.of(MOD + "slide_mouth_" + colorName(color));
    }

    /**
     * The trough of the slide, running north into the tunnel.
     */
    public static Piece chutePiece(SlideColor color) {
        return Piece.of(MOD + "slide_chute_" + colorName(color), "facing=north");
    }

    /**
     * The second tone of a slide's stripes, on its arch and its tube.
     */
    public static Piece stripePiece(SlideColor color) {
        return Piece.of("minecraft:" + color.name().toLowerCase() + "_terracotta");
    }
}
