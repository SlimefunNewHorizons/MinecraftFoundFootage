package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tube of a FUN slide: round, striped, closed between the stops and with a window at each of them.
 */
public class SlideTubeTest {
    static Map<BlockPos, Piece> tube(SlideColor c, SlidePath.Ride ride) {
        Map<BlockPos, Piece> b = new HashMap<>();
        FunWorldBuilder.writeTube(new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return true;
            }

            @Override
            public void set(int x, int y, int z, Piece p) {
                b.put(new BlockPos(x, y, z), p);
            }
        }, c, ride);
        return b;
    }

    // A wall within that many blocks straight down (step -1) or up (step 1) from the inside
    static boolean closedWithin(Map<BlockPos, Piece> b, BlockPos from, int step, int blocks) {
        for (int k = 1; k <= blocks; k++) {
            Piece p = b.get(from.up(k * step));
            if (p != null && !p.equals(FunLobbyLayout.AIR)) return true;
        }
        return false;
    }

    @Test
    @DisplayName("Air along the whole ride, closed walls between stops, glass at every stop")
    void closedWithWindows() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, 3);
        Map<BlockPos, Piece> b = tube(SlideColor.RED, ride);
        Set<Integer> windowed = new HashSet<>();
        for (SlidePath.Stop s : ride.stops()) {
            for (int i = s.start() - 3; i < s.end() + 3; i++) windowed.add(i);
        }
        Piece glass = Piece.of("minecraft:glass");
        for (int i = 0; i < ride.points().size(); i++) {
            BlockPos c = BlockPos.ofFloored(ride.points().get(i));
            assertEquals(FunLobbyLayout.AIR, b.get(c), "inside " + i);
            // Where the ride crosses a whole block the inside steps down one, so the floor is 2 or 3 below
            assertTrue(closedWithin(b, c, -1, 4), "floor " + i);
            assertTrue(closedWithin(b, c, 1, 4), "roof " + i);
            // Outside a stop: more than 2 blocks from every point with a window (points crowd as the slide brakes)
            Vec3d here = ride.points().get(i);
            boolean nearWindow = windowed.stream().anyMatch(k -> k >= 0 && k < ride.points().size() && ride.points().get(k).distanceTo(here) < 2.0);
            if (!nearWindow) {
                double a = ride.headings().get(i);
                BlockPos left = BlockPos.ofFloored(ride.points().get(i).add(Math.sin(a) * 2, 0, -Math.cos(a) * 2));
                assertNotEquals(glass, b.get(left), "window outside a stop at " + i);
            }
        }
        for (SlidePath.Stop s : ride.stops()) {
            Vec3d mid = ride.points().get((s.start() + s.end()) / 2);
            assertEquals(glass, b.get(BlockPos.ofFloored(mid.add(s.sideVector(ride).multiply(2)))), "window at stop");
        }
        assertTrue(b.containsValue(FunLobbyLayout.entrancePiece(SlideColor.RED)) && b.containsValue(FunLobbyLayout.stripePiece(SlideColor.RED)), "two-tone stripes");
    }

    @Test
    @DisplayName("Only levels whose world exists get a stop, six at most, in order")
    void stationsMatchShownLevels() {
        List<String> shown = List.of("level1", "gone", "level2", "poolrooms", "inf_grass", "level324", "level94");
        assertEquals(List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94"),
                FunWorldBuilder.stationLevels(shown, id -> !id.equals("gone")));
        assertEquals(List.of(), FunWorldBuilder.stationLevels(List.of("gone"), id -> !id.equals("gone")));
    }

    @Test
    @DisplayName("Building a tube never stalls the server: no build tick over half a server tick (25 ms)")
    void buildsWithoutLag() {
        for (int round = 0; round < 2; round++) { // the first round warms the JIT up
            long slowest = 0;
            for (SlideColor color : SlideColor.values()) {
                FunBuildQueue queue = new FunBuildQueue();
                FunWorldBuilder.queueTube(queue, color, SlidePath.ride(color, VistaPlanner.MAX_STATIONS));
                Sink none = new Sink() {
                    @Override
                    public boolean contains(int x, int z) {
                        return true;
                    }

                    @Override
                    public void set(int x, int y, int z, Piece p) {}
                };
                while (!queue.isDone()) {
                    long start = System.nanoTime();
                    queue.tick(none, FunWorldBuilder.BLOCKS_PER_TICK);
                    slowest = Math.max(slowest, System.nanoTime() - start);
                }
            }
            System.out.println("        slowest tube build tick: " + slowest / 1_000_000 + " ms");
            if (round == 1) assertTrue(slowest < 25_000_000L, "slowest tick " + slowest / 1_000_000 + " ms");
        }
    }
}
