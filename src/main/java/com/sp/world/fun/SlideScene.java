package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import com.sp.world.generation.chunk_generator.Level94Layout.Facing;
import com.sp.world.generation.chunk_generator.Level94Layout.House;
import com.sp.world.generation.chunk_generator.Level94Layout.Quirk;
import com.sp.world.generation.chunk_generator.Level94Layout.StopSign;

import static com.sp.world.fun.VistaPlanner.*;

/**
 * What can be seen through a window of a FUN slide: a stage set for each level, like those of a ghost train. The rider
 * has three seconds, so each one shows what everybody remembers of that level, made of its own blocks, with its number
 * in big figures if it has one.
 * <p>
 * Laid out as the rider sees it: {@code u} from left to right, {@code y} up from the bottom, {@code d} away from the
 * window. The eyes are 2 to 3 blocks over the floor, at {@link #FLOOR}, in front of the middle.
 */
public final class SlideScene {
    static final Piece WATER = Piece.of("minecraft:water");
    private static final int FLOOR = 3;
    private static final int LAST_U = SIZE_X - 1, LAST_Y = SIZE_Y - 1, LAST_D = SIZE_Z - 1;

    private static final Piece AIR = FunMazeLayout.AIR;
    private static final Piece BLACK = Piece.of("minecraft:black_concrete");
    private static final Piece WHITE = Piece.of("minecraft:white_concrete");
    private static final Piece RED = Piece.of("minecraft:red_concrete");
    private static final Piece YELLOW = Piece.of("minecraft:yellow_concrete");
    private static final Piece SKY = Piece.of("minecraft:blue_ice");
    private static final Piece GRASS = Piece.of("minecraft:grass_block");

    private final Piece[][][] blocks = new Piece[SIZE_X][SIZE_Y][SIZE_Z];
    private final boolean north;
    private final Facing near, right;

    /**
     * @param north whether the window looks north
     */
    public static SlideScene of(String level, boolean north) {
        SlideScene scene = new SlideScene(north);
        switch (level) {
            case "level1" -> scene.warehouse();
            case "level2" -> scene.pipes();
            case "poolrooms" -> scene.pool();
            case "inf_grass" -> scene.field();
            case "level324" -> scene.gasStation();
            case "level94" -> scene.town();
            default -> throw new IllegalArgumentException("Nothing to show of " + level);
        }
        return scene;
    }

    private SlideScene(boolean north) {
        this.north = north;
        this.near = north ? Facing.SOUTH : Facing.NORTH;
        this.right = north ? Facing.EAST : Facing.WEST;
    }

    /**
     * The block at a place counted from the north west bottom corner.
     */
    public Piece at(int x, int y, int z) {
        return this.blocks[x][y][z];
    }

    // ------------------------------------------------------------------------------------------------
    // The levels
    // ------------------------------------------------------------------------------------------------

    // A concrete hall on thick pillars, crates, rows of tubes on the ceiling
    private void warehouse() {
        this.fill(0, LAST_U, 0, LAST_Y, 0, LAST_D, mod("concrete6"));
        this.fill(0, LAST_U, FLOOR, FLOOR, 0, LAST_D, mod("concrete9"));
        this.fill(1, 30, 4, 13, 0, 25, AIR);
        this.light(1, 30, 0, 25, 11);
        for (int d = 4; d <= 20; d += 8) {
            for (int u : new int[]{5, 25}) {
                this.fill(u, u + 1, 4, 13, d, d + 1, mod("concrete11"));
                this.fill(u, u + 1, 4, 4, d, d + 1, YELLOW);
                this.fill(u, u + 1, 5, 5, d, d + 1, BLACK);
            }
        }
        for (int d = 1; d <= 25; d += 3) {
            this.tube(11, 13, d);
            this.tube(20, 13, d);
        }
        Piece crate = mod("wooden_crate");
        this.fill(19, 23, 4, 4, 17, 20, crate);
        this.fill(20, 23, 5, 5, 18, 20, crate);
        this.fill(21, 22, 6, 6, 19, 20, crate);
        this.fill(8, 9, 4, 5, 14, 15, crate);
        this.fill(8, 8, 6, 6, 15, 15, crate);
        this.number("1", 15, 6, 26, YELLOW);
    }

    // A dim passage with pipes along the walls and the ceiling
    private void pipes() {
        this.fill(0, LAST_U, 0, LAST_Y, 0, LAST_D, mod("bricks"));
        this.fill(9, 22, FLOOR, FLOOR, 0, 27, mod("concrete7"));
        this.fill(9, 22, 4, 13, 0, 27, AIR);
        this.light(9, 22, 0, 27, 12);
        for (int d = 0; d <= 27; d++) {
            boolean joint = d % 5 == 2;
            for (int u : new int[]{9, 22}) {
                this.set(u, 5, d, pipe(joint ? "pipe_middle" : "pipe"));
                this.set(u, 7, d, pipe(joint ? "pipe_middle" : "pipe"));
                this.set(u, 9, d, pipe(joint ? "big_pipe_middle" : "big_pipe"));
            }
            for (int u : new int[]{11, 13, 18, 20}) this.set(u, 13, d, pipe(joint ? "big_pipe_middle" : "big_pipe"));
            if (d % 7 == 3) this.tube(15, 13, d);
        }
        this.number("2", 15, 5, 28, Piece.of("minecraft:orange_concrete"));
    }

    // White tiles, still blue water and round arches under a skylight
    private void pool() {
        Piece tiles = mod("pool_tiles");
        this.fill(0, LAST_U, 0, LAST_Y, 0, LAST_D, tiles);
        this.fill(1, 30, 4, 14, 0, 25, AIR);
        this.fill(4, 27, 1, FLOOR, 1, 21, WATER);
        for (int u : new int[]{8, 22}) {
            for (int d : new int[]{8, 17}) this.fill(u, u + 1, 1, 14, d, d + 1, tiles);
        }
        for (int middle : new int[]{5, 15, 25}) {
            for (int u = middle - 2; u <= middle + 3; u++) {
                int height = 7 + (int) Math.round(3 * Math.sqrt(1 - Math.pow((u - middle - 0.5) / 3, 2)));
                this.fill(u, u, 4, height, 26, 38, AIR);
            }
        }
        this.light(1, 30, 0, 38, 14);
        this.fill(10, 21, 15, 15, 5, 20, mod("pool_sky"));
        this.fill(10, 21, 16, 16, 5, 20, SKY);
    }

    // Grass to the horizon under a clear sky, and a line of poles that goes nowhere
    private void field() {
        this.outside(SKY);
        this.clouds();
        for (int u = 0; u <= LAST_U; u++) {
            for (int d = 0; d <= LAST_D; d++) {
                int top = FLOOR + (int) Math.round(Math.max(0, d - 22) / 9.0 + 0.4 * Math.sin(u * 0.35 + d * 0.2));
                this.fill(u, u, 0, top, d, d, mod("dirt"));
                this.set(u, top, d, GRASS);
                int plant = Math.floorMod(u * 73 + d * 179 + u * d * 31, 10);
                if (plant < 5) {
                    this.set(u, top + 1, d, Piece.of("minecraft:grass"));
                } else if (plant < 8 && d > 6) {
                    this.set(u, top + 1, d, Piece.of("minecraft:tall_grass", "half=lower"));
                    this.set(u, top + 2, d, Piece.of("minecraft:tall_grass", "half=upper"));
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            this.fill(24 - 3 * i, 24 - 3 * i, 4, 13, 7 + 10 * i, 7 + 10 * i, mod("power_pole"));
            this.set(24 - 3 * i, 14, 7 + 10 * i, mod("power_pole_top"));
        }
    }

    // A lit gas station by the road in the middle of the night
    private void gasStation() {
        this.outside(BLACK);
        Piece plastic = mod("none_reflective_plastic");
        this.fill(0, LAST_U, 0, FLOOR, 0, LAST_D, mod("red_dirt"));
        this.fill(0, LAST_U, FLOOR, FLOOR, 3, 8, mod("road"));
        this.fill(2, 29, FLOOR, FLOOR, 10, 27, mod("concrete5"));
        // The canopy, its posts and the pumps between them
        this.fill(4, 27, 17, 18, 11, 20, RED);
        this.fill(5, 26, 17, 17, 12, 19, plastic);
        this.light(3, 28, 9, 27, 13);
        for (int u : new int[]{8, 22}) {
            this.fill(u, u, 4, 16, 15, 15, mod("pillar", "facing=" + this.right.opposite().id()));
            this.fill(u + 1, u + 1, 4, 16, 15, 15, mod("pillar", "facing=" + this.right.id()));
        }
        for (int u : new int[]{12, 18}) {
            this.fill(u, u + 1, 4, 4, 15, 15, RED);
            this.fill(u, u + 1, 5, 5, 15, 15, WHITE);
            this.fill(u, u + 1, 6, 6, 15, 15, RED);
        }
        for (int u = 7; u <= 25; u += 6) {
            for (int d : new int[]{13, 18}) this.set(u, 16, d, mod("tiny_fluorescent_light"));
        }
        // The shop, lit inside
        this.fill(3, 28, 4, 10, 28, 37, plastic);
        this.fill(4, 27, 4, 8, 29, 36, AIR);
        this.fill(4, 27, FLOOR, FLOOR, 29, 36, mod("floor_tiling"));
        this.light(4, 27, 29, 36, 15);
        for (int u : new int[]{5, 9, 19, 23}) this.fill(u, u + 3, 5, 7, 28, 28, Piece.of("minecraft:glass"));
        this.fill(15, 16, 4, 7, 28, 28, AIR);
        for (int u = 6; u <= 24; u += 3) {
            if (u == 15) continue;
            for (int y = 4; y <= 6; y++) this.set(u, y, 32, mod("double_sided_shelf", "facing=" + this.right.id() + ",stuff=" + (u + y) % 5));
        }
        this.fill(3, 28, 10, 10, 27, 27, RED);
        this.fill(5, 26, 11, 19, 28, 28, WHITE);
        this.number("324", 15, 12, 28, RED);
        this.fill(5, 26, 11, 19, 26, 26, light(15), AIR);
        for (int d : new int[]{1, 30}) {
            this.fill(30, 30, 4, 13, d, d, mod("power_pole"));
            this.set(30, 14, d, mod("power_pole_top"));
        }
    }

    // A street of a cartoon town: a STOP sign, houses of every color, round green hills and a paper sun
    private void town() {
        this.outside(SKY);
        this.clouds();
        for (int u = 24; u <= 29; u++) {
            for (int y = 16; y <= 21; y++) {
                if (Math.hypot(u - 26.5, y - 18.5) < 3) this.set(u, y, LAST_D, YELLOW);
            }
        }
        for (int u = 0; u <= LAST_U; u++) {
            for (int d = 0; d <= LAST_D; d++) {
                double hills = Math.max(dome(u, d, 6, 46, 13, 9), Math.max(dome(u, d, 26, 47, 12, 7), dome(u, d, 16, 47, 9, 5)));
                int top = FLOOR + (int) Math.round(hills);
                this.fill(u, u, 0, top, d, d, mod("dirt"));
                this.set(u, top, d, GRASS);
            }
        }
        this.house(9, 13, this.right, 1, 1);
        this.house(9, 26, this.right, 3, 0);
        this.house(22, 13, this.right.opposite(), 2, 0);
        this.house(22, 26, this.right.opposite(), 0, 1);
        this.fill(11, 20, FLOOR, FLOOR, 0, 36, mod("concrete9"));
        this.fill(12, 19, FLOOR, FLOOR, 0, 36, mod("road"));
        for (int d = 1; d <= 34; d += 4) this.fill(15, 16, FLOOR, FLOOR, d, d + 1, YELLOW);
        Level94Blueprint.placeStopSign(this.sink(), new StopSign(this.x(21), this.z(6), FLOOR + 1, 2, this.near, -1));

        // The sign over the end of the street
        this.fill(9, 9, 4, 8, 37, 37, Piece.of("minecraft:oak_log"));
        this.fill(22, 22, 4, 8, 37, 37, Piece.of("minecraft:oak_log"));
        this.fill(8, 23, 9, 17, 37, 37, WHITE);
        this.number("94", 15, 10, 37, RED);
    }

    // ------------------------------------------------------------------------------------------------
    // Things in them
    // ------------------------------------------------------------------------------------------------

    private static Piece mod(String name) {
        return Piece.of("spb-revamped:" + name);
    }

    private static Piece mod(String name, String properties) {
        return Piece.of("spb-revamped:" + name, properties);
    }

    private static Piece light(int level) {
        return Piece.of("minecraft:light", "level=" + level);
    }

    // Away from the rider
    private Piece pipe(String name) {
        return mod(name, "facing=" + this.near.id());
    }

    private void tube(int u, int y, int d) {
        this.set(u, y, d, mod("thin_fluorescent_light", "face=ceiling,facing=" + this.near.id()));
    }

    // An open place that ends in a backdrop, full of light if it is the sky
    private void outside(Piece backdrop) {
        this.fill(0, LAST_U, 0, LAST_Y, 0, LAST_D, backdrop);
        this.fill(1, LAST_U - 1, FLOOR + 1, LAST_Y - 1, 0, LAST_D - 1, AIR);
        if (backdrop == SKY) this.light(1, LAST_U - 1, 0, LAST_D - 1, 15);
    }

    private void clouds() {
        for (int[] cloud : new int[][]{{5, 15}, {13, 19}, {21, 13}}) {
            this.fill(cloud[0] - 3, cloud[0] + 3, cloud[1], cloud[1], LAST_D, LAST_D, WHITE);
            this.fill(cloud[0] - 2, cloud[0] + 1, cloud[1] + 1, cloud[1] + 1, LAST_D, LAST_D, WHITE);
        }
    }

    // Lights every few blocks of the air between those walls: the FUN dimension has no sky
    private void light(int u0, int u1, int d0, int d1, int level) {
        for (int u = u0 + 2; u <= u1; u += 5) {
            for (int d = d0 + 2; d <= d1; d += 5) {
                for (int y = 5; y < LAST_Y; y += 5) this.fill(u, u, y, y, d, d, light(level), AIR);
            }
        }
    }

    private static double dome(int u, int d, int atU, int atD, double radius, double height) {
        double r = Math.hypot(u - atU, d - atD) / radius;
        return r >= 1 ? 0 : height * Math.sqrt(1 - r * r);
    }

    private void house(int u, int d, Facing facing, int style, int roof) {
        Level94Blueprint.placeHouse(this.sink(), new House(this.x(u), this.z(d), facing, FLOOR, false, style, roof, Quirk.NONE));
    }

    // Figures five blocks wide and seven high with a gap between them, around u, from y up, painted on what is at d
    private void number(String figures, int middle, int y, int d, Piece paint) {
        int u = middle - (6 * figures.length() - 1) / 2;
        for (char figure : figures.toCharArray()) {
            String[] rows = switch (figure) {
                case '1' -> new String[]{"  #  ", " ##  ", "# #  ", "  #  ", "  #  ", "  #  ", "#####"};
                case '2' -> new String[]{" ### ", "#   #", "    #", "   # ", "  #  ", " #   ", "#####"};
                case '3' -> new String[]{"#### ", "    #", "    #", " ### ", "    #", "    #", "#### "};
                case '4' -> new String[]{"#  # ", "#  # ", "#  # ", "#####", "   # ", "   # ", "   # "};
                case '9' -> new String[]{" ### ", "#   #", "#   #", " ####", "    #", "    #", " ### "};
                default -> throw new IllegalArgumentException("No figure " + figure);
            };
            for (int row = 0; row < 7; row++) {
                for (int column = 0; column < 5; column++) {
                    if (rows[row].charAt(column) == '#') this.set(u + column, y + 6 - row, d, paint);
                }
            }
            u += 6;
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Blocks
    // ------------------------------------------------------------------------------------------------

    private int x(int u) {
        return this.north ? u : LAST_U - u;
    }

    private int z(int d) {
        return this.north ? LAST_D - d : d;
    }

    private void set(int u, int y, int d, Piece piece) {
        this.blocks[this.x(u)][y][this.z(d)] = piece;
    }

    private void fill(int u0, int u1, int y0, int y1, int d0, int d1, Piece piece) {
        this.fill(u0, u1, y0, y1, d0, d1, piece, null);
    }

    // Only where {@code old} is, if there is one
    private void fill(int u0, int u1, int y0, int y1, int d0, int d1, Piece piece, Piece old) {
        for (int u = u0; u <= u1; u++) {
            for (int y = y0; y <= y1; y++) {
                for (int d = d0; d <= d1; d++) {
                    if (old == null || this.blocks[this.x(u)][y][this.z(d)].equals(old)) this.set(u, y, d, piece);
                }
            }
        }
    }

    // For the parts of Level 94 that build themselves, in the blocks of this set. Not what they dig and pave: that
    // follows the ground of the real level
    private Sink sink() {
        return new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return x >= 0 && x < SIZE_X && z >= 0 && z < SIZE_Z;
            }

            @Override
            public void set(int x, int y, int z, Piece piece) {
                if (piece.equals(AIR) || piece.id().equals("minecraft:dirt_path")) return;
                if (this.contains(x, z) && y >= 0 && y < SIZE_Y) SlideScene.this.blocks[x][y][z] = piece;
            }
        };
    }
}
