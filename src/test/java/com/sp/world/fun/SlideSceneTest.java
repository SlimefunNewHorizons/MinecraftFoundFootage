package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.levels.BackroomsRoute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.sp.world.fun.VistaPlanner.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * The stage sets behind the windows of the slide, one for each level still to come.
 */
public class SlideSceneTest {
    private static final List<String> LEVELS = BackroomsRoute.ROUTE_LEVEL_IDS.stream().filter(id -> !id.equals(BackroomsRoute.FUN_LEVEL_ID)).toList();

    private static boolean open(Piece piece) {
        return piece.equals(FunMazeLayout.AIR) || piece.id().equals("minecraft:light");
    }

    @Test
    @DisplayName("Every level of the route has its own set, open at the window at the height of the rider's eyes")
    void oneForEachLevel() {
        Set<Set<String>> palettes = new HashSet<>();
        for (String level : LEVELS) {
            SlideScene scene = SlideScene.of(level, false);
            Set<String> palette = new HashSet<>();
            for (int x = 0; x < SIZE_X; x++) {
                for (int y = 0; y < SIZE_Y; y++) {
                    for (int z = 0; z < SIZE_Z; z++) {
                        Piece piece = scene.at(x, y, z);
                        palette.add(piece.id());
                        if (x >= 10 && x <= 21 && y >= 5 && y <= 8 && z <= 5) assertTrue(open(piece), level + " blocks the window with " + piece);
                    }
                }
            }
            assertTrue(palette.size() >= 6, level + " is made of " + palette);
            assertTrue(palettes.add(palette), level + " looks like another");
        }
        assertThrows(IllegalArgumentException.class, () -> SlideScene.of("nowhere", false));
    }

    @Test
    @DisplayName("From a window on the other side of the tube it looks the same, not mirrored: the numbers can be read")
    void sameFromBothSides() {
        for (String level : LEVELS) {
            SlideScene south = SlideScene.of(level, false), north = SlideScene.of(level, true);
            for (int x = 0; x < SIZE_X; x++) {
                for (int y = 0; y < SIZE_Y; y++) {
                    for (int z = 0; z < SIZE_Z; z++) {
                        assertEquals(south.at(x, y, z).id(), north.at(SIZE_X - 1 - x, y, SIZE_Z - 1 - z).id(), level + " " + x + " " + y + " " + z);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Water has a floor and sides, so it never runs out of its pool")
    void waterStaysIn() {
        int water = 0;
        for (String level : LEVELS) {
            for (boolean north : new boolean[]{false, true}) {
                SlideScene scene = SlideScene.of(level, north);
                for (int x = 0; x < SIZE_X; x++) {
                    for (int y = 0; y < SIZE_Y; y++) {
                        for (int z = 0; z < SIZE_Z; z++) {
                            if (!scene.at(x, y, z).equals(SlideScene.WATER)) continue;
                            water++;
                            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                                assertFalse(open(scene.at(x + d[0], y + d[1], z + d[2])), level + " leaks at " + x + " " + y + " " + z);
                            }
                        }
                    }
                }
            }
        }
        assertTrue(water > 100, "the Poolrooms have a pool");
    }
}
