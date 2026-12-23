package com.sp.world.fun;

import com.sp.world.levels.RouteChain;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Which levels can be seen from the slide, and where their views go.
 */
public class VistaPlannerTest {
    private static final List<String> ROUTE = List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94", "fun");

    @Test
    @DisplayName("Shows the levels still to come, in route order, never Level 0, FUN or one already crossed")
    void showsRemainingInOrder() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "level2");
        chain.record("level2", "fun");
        assertEquals(List.of("level1", "poolrooms", "inf_grass", "level324", "level94"), VistaPlanner.levelsToShow(chain, ROUTE));
    }

    @Test
    @DisplayName("A level already chosen as the way out of FUN comes first")
    void afterFunFirst() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "fun");
        chain.record("fun", "level94");
        List<String> shown = VistaPlanner.levelsToShow(chain, ROUTE);
        assertEquals("level94", shown.get(0));
        assertEquals(6, shown.size());
        assertFalse(shown.contains("fun"));
    }

    @Test
    @DisplayName("One 32x24x48 view per stop, beside its window, clear of the tube and of each other")
    void slotsBesideTheirStops() {
        assertEquals(6, VistaPlanner.MAX_STATIONS);
        for (SlideColor color : SlideColor.values()) {
            for (int n = 1; n <= 6; n++) {
                SlidePath.Ride ride = SlidePath.ride(color, n);
                List<BlockPos> slots = VistaPlanner.slots(color, n);
                assertEquals(n, slots.size());
                for (int i = 0; i < n; i++) {
                    BlockBox a = VistaPlanner.box(slots.get(i));
                    assertEquals(32, a.getBlockCountX());
                    assertEquals(24, a.getBlockCountY());
                    assertEquals(48, a.getBlockCountZ());
                    SlidePath.Stop stop = ride.stops().get(i);
                    Vec3d mid = ride.points().get((stop.start() + stop.end()) / 2);
                    Vec3d toBox = new Vec3d(a.getCenter().getX() - mid.x, 0, a.getCenter().getZ() - mid.z);
                    assertTrue(toBox.length() >= 20 && toBox.length() <= 40, color + " " + n + " " + i);
                    assertTrue(toBox.normalize().dotProduct(stop.sideVector(ride)) > 0.9, "view on the window side");
                    double drop = mid.y - (a.getMinY() + 4);
                    assertTrue(drop >= 1.5 && drop <= 3.2, "eyes " + drop + " over the floor of the level");
                    double near = Math.min(Math.abs(a.getMinZ() - mid.z), Math.abs(a.getMaxZ() + 1 - mid.z));
                    assertTrue(near <= 6, "the view starts " + near + " blocks away");
                    for (int j = i + 1; j < n; j++) {
                        assertFalse(a.intersects(VistaPlanner.box(slots.get(j))), color + " " + n + " " + i + "/" + j);
                    }
                    for (Vec3d p : ride.points()) {
                        assertFalse(a.expand(2).contains(BlockPos.ofFloored(p)), color + " " + n + " view " + i + " on the tube");
                    }
                }
            }
        }
    }
}
