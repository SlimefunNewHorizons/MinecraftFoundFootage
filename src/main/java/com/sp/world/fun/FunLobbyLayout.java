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
 * The FUN lobby: a big children's party hall to rest in before the real level. Papered walls between a wainscot and a
 * painted frieze, candy striped columns, the carpet of an old arcade with a dance floor of polished tiles in the
 * middle. On it a stage with its curtain and the main partygoer; around it long banquet tables laid for guests that
 * never came, arcade machines still playing, a ball pit in one corner, piles of presents in the others. The three
 * slides open in the north wall: steps up to a round mouth with lights all round.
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
    static final Piece CARPET = Piece.of(MOD + "fun_carpet");
    static final Piece WALL = Piece.of(MOD + "fun_wallpaper");
    static final Piece SMILE = Piece.of(MOD + "fun_smile");
    static final Piece WAINSCOT = Piece.of(MOD + "fun_wainscot");
    static final Piece FRIEZE = Piece.of(MOD + "fun_frieze");
    static final Piece CEILING = Piece.of(MOD + "fun_ceiling");
    static final Piece LIGHT = Piece.of(MOD + "fun_light");
    static final Piece CAKE = Piece.of(MOD + "party_cake");
    static final Piece SETTING = Piece.of(MOD + "party_setting");
    static final Piece CONFETTI = Piece.of(MOD + "confetti");
    static final Piece BALLOONS = Piece.of(MOD + "balloon_bunch");
    static final Piece STREAMER = Piece.of(MOD + "streamer");
    static final Piece STAGE = Piece.of(MOD + "party_stage");
    static final Piece SIGN = Piece.of(MOD + "fun_sign", "facing=south");
    static final Piece BALLS = Piece.of(MOD + "ball_pit");
    static final Piece BALL_PIT_RIM = Piece.of(MOD + "ball_pit_rim");
    private static final Piece DARK = Piece.of("minecraft:black_concrete");
    // A column against the wall every so many blocks
    private static final int PILLAR_EVERY = 8;
    // The rows of banquet tables, and where each of the three tables of a row begins
    private static final int[] TABLE_ROWS = {-18, -12, 12, 18};
    private static final int[] TABLE_STARTS = {-14, -3, 8};
    private static final int TABLE_LENGTH = 7;
    private static final int[][] COLUMNS = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}};
    private static final int CURTAIN_HEIGHT = 5;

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
            for (int start : TABLE_STARTS) {
                for (int i = 0; i < TABLE_LENGTH; i++) tables.add(new BlockPos(x, FLOOR_Y + 1, start + i));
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
     * The tile of a column, in the lobby and in the maze: a checker of cream with ochre and blue, each colour running
     * in diagonals.
     */
    public static Piece floorTile(int x, int z) {
        if (Math.floorMod(x + z, 2) == 0) return TILE_WHITE;
        return Math.floorMod(x - z, 4) == 1 ? TILE_YELLOW : TILE_BLUE;
    }

    // Tiles on the dance floor, down the aisle from the door and in front of the slides; carpet everywhere else
    private static Piece floor(int x, int z) {
        boolean tiled = Math.abs(x) <= 10 && Math.abs(z) <= 10 || Math.abs(x) <= 2 || z <= -HALF + 4 && Math.abs(x) <= 17;
        return tiled ? floorTile(x, z) : CARPET;
    }

    /**
     * One of {@code count} looks for a column of blocks, always the same one: decoration that seems strewn about.
     */
    static int strewn(int x, int z, int count) {
        return Math.floorMod((x * 734287 + z * 912931) ^ (x * z * 31), count);
    }

    /**
     * The block of a wall {@code y} above the floor, in a room {@code height} high.
     */
    static Piece wall(int x, int y, int z, int height) {
        if (y == 1) return WAINSCOT;
        if (y == height) return FRIEZE;
        return y == 2 && strewn(x, z, 19) == 0 ? SMILE : WALL;
    }

    static Piece present(int n) {
        return Piece.of(MOD + "present_" + colorName(SlideColor.values()[Math.floorMod(n, 3)]));
    }

    static Piece balloon(int n) {
        return Piece.of(MOD + "balloon_" + colorName(SlideColor.values()[Math.floorMod(n, 3)]));
    }

    static Piece chair(int n, String facing) {
        return Piece.of(MOD + "party_chair_" + colorName(SlideColor.values()[Math.floorMod(n, 3)]), "facing=" + facing);
    }

    static Piece arcade(String facing) {
        return Piece.of(MOD + "arcade_cabinet", "facing=" + facing);
    }

    /**
     * A banquet table, joined or not to the ones north and south of it.
     */
    static Piece table(boolean north, boolean south) {
        return Piece.of(MOD + "party_table", "north=" + north + ",south=" + south);
    }

    static Piece garland(String facing) {
        return Piece.of(MOD + "garland", "facing=" + facing);
    }

    // Block y of something height blocks tall that has a foot and a head of its own
    private static String part(int y, int height) {
        return "part=" + (y == 1 ? "bottom" : y == height ? "top" : "middle");
    }

    private static void writePillar(Sink sink, int x, int z, int height) {
        for (int y = 1; y <= height; y++) put(sink, x, FLOOR_Y + y, z, Piece.of(MOD + "party_pillar", part(y, height)));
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
                sink.set(x, FLOOR_Y, z, floor(x, z));
                // Few lights, far apart: the corners stay dim
                sink.set(x, top, z, !wall && light(x, z) ? LIGHT : CEILING);
                for (int y = 1; y <= HEIGHT; y++) {
                    sink.set(x, FLOOR_Y + y, z, wall ? wall(x, y, z, HEIGHT) : AIR);
                }
            }
        }

        decorate(sink, top);
        writeStage(sink);
        writeTables(sink);
        writeBallPit(sink);
        writeColumns(sink);
        writeCorners(sink);
        writeEntrances(sink);
    }

    // Between the lines of the columns and of the bunting, so nothing hangs or stands in the light
    private static boolean light(int x, int z) {
        return Math.floorMod(x, 9) == 4 && Math.floorMod(z, 9) == 4;
    }

    // Whether a column in front of the north wall would stand in the way of a slide
    private static boolean atSlide(int x) {
        return slideEntrances().values().stream().anyMatch(mouth -> Math.abs(x - mouth.getX()) <= 3);
    }

    private static void put(Sink sink, int x, int y, int z, Piece piece) {
        if (sink.contains(x, z)) sink.set(x, y, z, piece);
    }

    // Confetti here and there, bunting across the ceiling and between the columns, streamers hanging over it all
    private static void decorate(Sink sink, int top) {
        List<BlockPos> clear = new ArrayList<>(partygoerSpots());
        clear.add(spawn());
        for (int x = -HALF; x < HALF; x++) {
            for (int z = -HALF; z < HALF; z++) {
                if (!sink.contains(x, z)) continue;
                boolean dance = Math.abs(x) <= 10 && Math.abs(z) <= 10;
                if (!clear.contains(new BlockPos(x, FLOOR_Y + 1, z)) && strewn(x, z, dance ? 5 : 14) == 0) {
                    sink.set(x, FLOOR_Y + 1, z, CONFETTI);
                }
                if (z == 0 || Math.abs(z) == 9 || Math.abs(z) == 18) {
                    sink.set(x, top - 1, z, garland("north"));
                } else if (x == 0 || Math.abs(x) == 9 || Math.abs(x) == 18) {
                    sink.set(x, top - 1, z, garland("east"));
                } else if (!light(x, z) && strewn(x + 7, z, 17) == 0) {
                    sink.set(x, top - 1, z, STREAMER);
                }
            }
        }
    }

    // A stage of boards with lights along its edge, a velvet curtain between two columns behind it, and the sign over it
    private static void writeStage(Sink sink) {
        BlockBox stage = stage();
        int back = stage.getMinZ() - 1;
        for (int x = stage.getMinX(); x <= stage.getMaxX(); x++) {
            for (int z = stage.getMinZ(); z <= stage.getMaxZ(); z++) {
                put(sink, x, FLOOR_Y + 1, z, STAGE);
                put(sink, x, FLOOR_Y + 2, z, AIR);
            }
            for (int y = 1; y <= CURTAIN_HEIGHT; y++) {
                put(sink, x, FLOOR_Y + y, back, Piece.of(MOD + "party_curtain", "axis=x," + part(y, CURTAIN_HEIGHT)));
            }
        }
        writePillar(sink, stage.getMinX() - 1, back, CURTAIN_HEIGHT);
        writePillar(sink, stage.getMaxX() + 1, back, CURTAIN_HEIGHT);
        put(sink, 0, FLOOR_Y + CURTAIN_HEIGHT + 1, back, SIGN);
        put(sink, stage.getMinX(), FLOOR_Y + 2, stage.getMinZ(), BALLOONS);
        put(sink, stage.getMaxX(), FLOOR_Y + 2, stage.getMinZ(), BALLOONS);
        put(sink, stage.getMinX() + 1, FLOOR_Y + 2, stage.getMinZ(), present(0));
        put(sink, stage.getMaxX() - 1, FLOOR_Y + 2, stage.getMinZ(), present(2));
    }

    // Banquet tables laid for a party: a cake in the middle, a present at each end, a chair in front of every plate
    private static void writeTables(Sink sink) {
        List<BlockPos> tables = tables();
        for (int n = 0; n < tables.size(); n++) {
            BlockPos t = tables.get(n);
            int i = n % TABLE_LENGTH;
            put(sink, t.getX(), t.getY(), t.getZ(), table(i > 0, i < TABLE_LENGTH - 1));
            Piece on = i == TABLE_LENGTH / 2 ? CAKE : i % 2 == 1 ? SETTING : i == 0 || i == TABLE_LENGTH - 1 ? present(n) : AIR;
            put(sink, t.getX(), t.getY() + 1, t.getZ(), on);
            if (i % 2 == 1) {
                put(sink, t.getX() - 1, t.getY(), t.getZ(), chair(n, "east"));
                put(sink, t.getX() + 1, t.getY(), t.getZ(), chair(n + 1, "west"));
            }
        }
    }

    // A ball pit inside a wall of cushions
    private static void writeBallPit(Sink sink) {
        BlockBox pit = ballPit();
        for (int x = pit.getMinX(); x <= pit.getMaxX(); x++) {
            for (int z = pit.getMinZ(); z <= pit.getMaxZ(); z++) {
                boolean rim = x == pit.getMinX() || x == pit.getMaxX() || z == pit.getMinZ() || z == pit.getMaxZ();
                put(sink, x, FLOOR_Y + 1, z, rim ? BALL_PIT_RIM : BALLS);
            }
        }
    }

    // Candy striped columns from the floor to the ceiling: four round the dance floor, with balloons at their feet, and
    // one against the walls every few blocks
    private static void writeColumns(Sink sink) {
        for (int[] c : COLUMNS) {
            writePillar(sink, c[0], c[1], HEIGHT);
            put(sink, c[0] + Integer.signum(c[0]), FLOOR_Y + 1, c[1], BALLOONS);
            put(sink, c[0], FLOOR_Y + 1, c[1] + Integer.signum(c[1]), balloon(c[0] + c[1]));
        }
        BlockBox pit = ballPit();
        for (int k = -3; k <= 3; k++) {
            int at = k * PILLAR_EVERY;
            for (int[] foot : new int[][]{{at, -HALF}, {at, HALF - 1}, {-HALF, at}, {HALF - 1, at}}) {
                if (foot[1] == -HALF && atSlide(foot[0]) || pit.contains(foot[0], FLOOR_Y + 1, foot[1])) continue;
                writePillar(sink, foot[0], foot[1], HEIGHT);
            }
        }
    }

    // Arcade machines along the side walls, between the columns, and a pile of presents with balloons in every corner but
    // the ball pit's
    private static void writeCorners(Sink sink) {
        for (int z = -14; z <= 14; z += 2) {
            if (Math.floorMod(z, PILLAR_EVERY) == 0) continue;
            put(sink, -HALF, FLOOR_Y + 1, z, arcade("east"));
            put(sink, HALF - 1, FLOOR_Y + 1, z, arcade("west"));
        }
        for (int[] corner : new int[][]{{-HALF, -HALF}, {HALF - 1, -HALF}, {HALF - 1, HALF - 1}}) {
            int dx = -Integer.signum(corner[0]), dz = -Integer.signum(corner[1]);
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3 - i; j++) {
                    put(sink, corner[0] + i * dx, FLOOR_Y + 1, corner[1] + j * dz, i + j == 2 ? balloon(i) : present(i + 2 * j));
                }
            }
            put(sink, corner[0], FLOOR_Y + 2, corner[1], BALLOONS);
        }
    }

    private static void writeEntrances(Sink sink) {
        for (Map.Entry<SlideColor, BlockPos> entry : slideEntrances().entrySet()) {
            writeEntrance(sink, entry.getValue(), entry.getKey());
        }
    }

    // Plastic stairs with rails up to a round mouth (walked up: there is no jumping in the Backrooms) in a panel of the
    // same plastic, and behind it a dark tunnel with a round tube, like the one the ride goes on in
    private static void writeEntrance(Sink sink, BlockPos mouth, SlideColor color) {
        int cx = mouth.getX();
        int w = NORTH_WALL_Z;
        Piece solid = plastic(color), step = stairs(color, "north", "bottom");
        for (int x = cx - 1; x <= cx + 1; x++) {
            put(sink, x, FLOOR_Y + 1, w + 2, step);
            put(sink, x, FLOOR_Y + 2, w + 2, AIR);
            put(sink, x, FLOOR_Y + 3, w + 2, AIR);
            put(sink, x, FLOOR_Y + 1, w + 1, solid);
            put(sink, x, FLOOR_Y + 2, w + 1, step);
            put(sink, x, FLOOR_Y + 3, w + 1, AIR);
        }
        // Rails on both sides of the stairs, balloons beside them
        for (int side : new int[]{-1, 1}) {
            put(sink, cx + 2 * side, FLOOR_Y + 1, w + 2, solid);
            put(sink, cx + 2 * side, FLOOR_Y + 1, w + 1, solid);
            put(sink, cx + 2 * side, FLOOR_Y + 2, w + 1, solid);
            put(sink, cx + 3 * side, FLOOR_Y + 1, w + 1, BALLOONS);
        }
        // The panel in the wall, its top corners off, and the mouth in it: a square opening closed down to a round hole
        // by the ring that the block in its middle draws
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 7; y++) {
                boolean opening = Math.abs(x - cx) <= 1 && y >= FLOOR_Y + 3 && y <= FLOOR_Y + 5;
                if (opening) {
                    put(sink, x, y, w, x == cx && y == FLOOR_Y + 4 ? mouthPiece(color) : AIR);
                } else if (Math.abs(x - cx) < 3 || y < FLOOR_Y + 7) {
                    put(sink, x, y, w, solid);
                }
            }
        }
        // The tunnel: no lights in it
        for (int z = w - TUNNEL - 1; z <= w - 1; z++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                for (int y = FLOOR_Y + 2; y <= FLOOR_Y + 6; y++) {
                    boolean inside = Math.abs(x - cx) <= 1 && y >= FLOOR_Y + 3 && y <= FLOOR_Y + 5 && z >= w - TUNNEL;
                    put(sink, x, y, z, inside ? AIR : DARK);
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
     * The moulded plastic of a slide, on its panel and its stairs.
     */
    public static Piece plastic(SlideColor color) {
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
     * A stretch of the round tube behind the mouth, running north into the tunnel.
     */
    public static Piece chutePiece(SlideColor color) {
        return Piece.of(MOD + "slide_chute_" + colorName(color), "facing=north");
    }
}
