package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.levels.BackroomsRoute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The pieces of the levels still to come that the slide goes through, at their real size.
 */
public class SlideSceneTest {
    static final List<String> LEVELS = BackroomsRoute.ROUTE_LEVEL_IDS.stream().filter(id -> !id.equals(BackroomsRoute.FUN_LEVEL_ID)).toList();

    private interface Check {
        void at(SlideScene scene, String level, int x, int y, int z, Piece piece);
    }

    private static void everywhere(Check check) {
        for (String level : LEVELS) {
            SlideScene scene = SlideScene.of(level);
            SlideScene.Plan p = scene.plan();
            for (int x = 0; x < p.length(); x++) {
                for (int y = 0; y < p.height(); y++) {
                    for (int z = 0; z < p.width(); z++) check.at(scene, level, x, y, z, scene.at(x, y, z));
                }
            }
        }
    }

    private static boolean open(Piece piece) {
        return piece.equals(FunMazeLayout.AIR) || piece.id().equals("minecraft:light");
    }

    @Test
    @DisplayName("Every level of the route has its own piece, made of the blocks it is really made of")
    void oneForEachLevel() {
        Map<String, Set<String>> palettes = new HashMap<>();
        everywhere((scene, level, x, y, z, piece) -> palettes.computeIfAbsent(level, k -> new HashSet<>()).add(piece.id().replace("spb-revamped:", "")));
        Map<String, List<String>> known = Map.of(
                "level1", List.of("concrete6", "concrete9", "thin_fluorescent_light"),
                "level2", List.of("big_pipe", "pipe", "small_pipe_set", "thin_fluorescent_light"),
                "poolrooms", List.of("pool_tiles", "minecraft:water", "slope"),
                "inf_grass", List.of("dirt", "power_pole", "wall_text_99", "wall_block", "pool_sky"),
                "level324", List.of("road", "red_dirt", "double_sided_shelf", "red_metal_casing", "window"),
                "level94", List.of("road", "minecraft:grass_block", "stop_sign", "pool_sky"));
        for (String level : LEVELS) {
            assertTrue(palettes.get(level).containsAll(known.get(level)), level + " is made of " + palettes.get(level));
        }
        assertThrows(IllegalArgumentException.class, () -> SlideScene.of("nowhere"));
        assertThrows(IllegalArgumentException.class, () -> SlideScene.plan("nowhere"));
    }

    @Test
    @DisplayName("Closed all round, but for the holes of the tube in the walls it comes in and goes out by")
    void closed() {
        everywhere((scene, level, x, y, z, piece) -> {
            SlideScene.Plan p = scene.plan();
            boolean ends = x == 0 || x == p.length() - 1;
            boolean wall = ends || y == 0 || y == p.height() - 1 || z == 0 || z == p.width() - 1;
            if (wall && open(piece)) {
                assertTrue(ends && SlideScene.inTube(p, x, y, z), level + " is open at " + x + " " + y + " " + z);
            }
        });
    }

    @Test
    @DisplayName("Nothing in the way of the tube, and next to nothing taken away to make room for it")
    void roomForTheTube() {
        everywhere((scene, level, x, y, z, piece) -> {
            if (SlideScene.inTube(scene.plan(), x, y, z)) assertTrue(SlideScene.leavesRoom(piece), level + ": " + piece + " at " + x + " " + y + " " + z);
        });
        // The shelves of the shop are still under it, and the floor of the passage
        SlideScene shop = SlideScene.of("level324");
        int shelves = 0;
        for (int x = 0; x < shop.plan().length(); x++) {
            if (shop.at(x, 5, shop.plan().line()).id().endsWith("double_sided_shelf")) shelves++;
        }
        assertEquals(6, shelves);
        SlideScene passage = SlideScene.of("level2");
        for (int x = 1; x < passage.plan().length() - 1; x++) {
            for (int z = 1; z < passage.plan().width() - 1; z++) {
                assertFalse(open(passage.at(x, 1, z)), "floor at " + x + " " + z);
                assertFalse(open(passage.at(x, 5, z)), "ceiling at " + x + " " + z);
            }
        }
    }

    @Test
    @DisplayName("Water has a floor and sides, so it never runs out of its pool")
    void waterStaysIn() {
        int[] water = {0};
        everywhere((scene, level, x, y, z, piece) -> {
            if (!SlideScene.isWater(piece)) return;
            water[0]++;
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                assertFalse(open(scene.at(x + d[0], y + d[1], z + d[2])), level + " leaks at " + x + " " + y + " " + z);
            }
        });
        assertTrue(water[0] > 500, "the Poolrooms have pools: " + water[0]);
    }

    @Test
    @DisplayName("Every block that stops light is a bit of its column, for the shadows of the lamps")
    void columns() {
        for (String level : LEVELS) {
            SlideScene scene = SlideScene.of(level);
            SlideScene.Plan p = scene.plan();
            assertTrue(p.height() <= Integer.SIZE, level);
            int[] columns = scene.columns(piece -> piece.id().endsWith("concrete6") || piece.id().endsWith("concrete9"));
            assertEquals(p.length() * p.width(), columns.length);
            for (int x = 0; x < p.length(); x++) {
                for (int y = 0; y < p.height(); y++) {
                    for (int z = 0; z < p.width(); z++) {
                        String id = scene.at(x, y, z).id();
                        assertEquals(id.endsWith("concrete6") || id.endsWith("concrete9"), (columns[z * p.length() + x] >> y & 1) == 1, level + " " + x + " " + y + " " + z);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Grass grows on open ground in the three levels that have it, and in no other")
    void grass() {
        for (String level : LEVELS) {
            int layer = SlideScene.grassLayer(level);
            assertEquals(List.of("inf_grass", "level324", "level94").contains(level), layer >= 0, level);
            if (layer < 0) continue;
            SlideScene scene = SlideScene.of(level);
            int open = 0;
            for (int x = 1; x < scene.plan().length() - 1; x++) {
                for (int z = 1; z < scene.plan().width() - 1; z++) {
                    boolean ground = List.of("spb-revamped:dirt", "spb-revamped:red_dirt", "minecraft:grass_block").contains(scene.at(x, layer, z).id());
                    if (ground && open(scene.at(x, layer + 1, z))) open++;
                }
            }
            assertTrue(open > 700, level + ": " + open);
        }
    }

    @Test
    @DisplayName("The levels that are dark have lamps to light them, the others have daylight")
    void darkLevelsHaveLamps() {
        for (String level : LEVELS) {
            int[] lamps = {0};
            SlideScene scene = SlideScene.of(level);
            for (int x = 0; x < scene.plan().length(); x++) {
                for (int y = 0; y < scene.plan().height(); y++) {
                    for (int z = 0; z < scene.plan().width(); z++) if (scene.at(x, y, z).id().endsWith("fluorescent_light")) lamps[0]++;
                }
            }
            assertEquals(List.of("level1", "level2", "level324").contains(level), SlideScene.isDark(level), level);
            if (SlideScene.isDark(level)) assertTrue(lamps[0] >= 10, level + ": " + lamps[0] + " lamps");
        }
    }

    @Test
    @DisplayName("The rider never goes up, and is over the ground everywhere")
    void eyes() {
        for (String level : LEVELS) {
            SlideScene.Plan p = SlideScene.plan(level);
            assertEquals(p.in(), p.eyes(0), 1e-9);
            assertEquals(p.out(), p.eyes(p.length()), 1e-9);
            for (int x = 1; x <= p.length(); x++) assertTrue(p.eyes(x) <= p.eyes(x - 1) + 1e-9, level + " climbs at " + x);
            assertTrue(p.in() + 2 < p.height() && p.out() > 3, level);
        }
    }

    @Test
    @DisplayName("The street of Level 94 has houses on both sides")
    void housesAlongTheStreet() {
        SlideScene town = SlideScene.of("level94");
        int doors = 0;
        for (int x = 0; x < town.plan().length(); x++) {
            assertEquals("spb-revamped:road", x == 0 || x == town.plan().length() - 1 ? "spb-revamped:road" : town.at(x, 2, town.plan().line()).id());
            for (int z = 0; z < town.plan().width(); z++) {
                Piece piece = town.at(x, 3, z);
                if (piece.id().endsWith("_door") && piece.properties().contains("half=lower")) doors++;
            }
        }
        assertTrue(doors >= 4, doors + " doors");
    }
}
