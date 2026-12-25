package com.sp.world.fun;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The ride down a FUN slide: through every level still to come, with a dive or a swerve before each, and a spiral and a
 * drop at the end.
 */
public class SlidePathTest {
    private static final List<String> LEVELS = SlideSceneTest.LEVELS;

    @Test
    @DisplayName("12 to 60 seconds of tube, never longer than it has to be")
    void rideLength() {
        for (SlideColor c : SlideColor.values()) {
            for (int n = 0; n <= 6; n++) {
                int size = SlidePath.ride(c, LEVELS.subList(0, n)).points().size();
                assertTrue(size >= 220 && size <= 1200, c + " " + n + ": " + size);
            }
        }
    }

    @Test
    @DisplayName("3 seconds of closed tube before the first level, for the game to load it")
    void timeToLoad() {
        for (String level : LEVELS) {
            int start = SlidePath.ride(SlideColor.RED, List.of(level)).levels().get(0).start();
            assertTrue(start >= 60, level + ": " + start);
        }
    }

    @Test
    @DisplayName("No level left to show: still a full ride")
    void noLevelsStillRides() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, List.of());
        assertTrue(ride.levels().isEmpty());
        assertTrue(ride.points().size() >= 220);
    }

    @Test
    @DisplayName("Never climbs, never stops dead, never too fast, and eases its speed")
    void speedAndDescent() {
        for (SlideColor c : SlideColor.values()) {
            List<Vec3d> p = SlidePath.ride(c, LEVELS).points();
            double last = -1;
            for (int i = 1; i < p.size(); i++) {
                assertTrue(p.get(i).y <= p.get(i - 1).y + 1e-9, c + " climbs at " + i);
                double h = Math.hypot(p.get(i).x - p.get(i - 1).x, p.get(i).z - p.get(i - 1).z);
                assertTrue(h >= 0.1 && h <= 0.95, c + " speed " + h + " at " + i);
                if (last >= 0) assertTrue(Math.abs(h - last) <= 0.04 + 1e-6, c + " jerk at " + i);
                last = h;
            }
        }
    }

    @Test
    @DisplayName("Straight through each level, in order, down its line and at the height its plan says")
    void throughTheLevels() {
        for (SlideColor c : SlideColor.values()) {
            for (int n = 1; n <= 6; n++) {
                SlidePath.Ride ride = SlidePath.ride(c, LEVELS.subList(0, n));
                assertEquals(LEVELS.subList(0, n), ride.levels().stream().map(SlidePath.Stretch::level).toList());
                for (SlidePath.Stretch level : ride.levels()) {
                    BlockBox box = level.box();
                    for (int i = 0; i < ride.ending(); i++) {
                        Vec3d p = ride.points().get(i);
                        boolean inside = p.x >= box.getMinX() && p.x < box.getMaxX() + 1;
                        assertEquals(i >= level.start() && i < level.end(), inside, level.level() + " at " + i);
                        if (!inside) continue;
                        assertEquals(box.getMinZ() + level.plan().line() + 0.5, p.z, 1e-6);
                        assertEquals(box.getMinY() + level.plan().eyes(p.x - box.getMinX()), p.y, 1e-6);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Knows the level the rider is in or on the way to, and how near it is")
    void levelOnTheWay() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, SlideSceneTest.LEVELS);
        for (int i = 0; i < ride.levels().size(); i++) {
            SlidePath.Stretch level = ride.levels().get(i);
            assertEquals(level, ride.levelAt(i == 0 ? 0 : ride.levels().get(i - 1).end()));
            assertEquals(level, ride.levelAt(level.end() - 0.01));
            for (int step = level.start(); step < level.end() - 8; step++) assertEquals(1, ride.nearness(step), 1e-6);
        }
        assertNull(ride.levelAt(ride.levels().get(ride.levels().size() - 1).end()));
        for (double step = 0; step < ride.points().size(); step += 0.25) {
            assertTrue(Math.abs(ride.nearness(step) - ride.nearness(step + 0.25)) < 0.05, "a jump at " + step);
        }
        assertEquals(0, ride.nearness(ride.points().size()), 0);
    }

    @Test
    @DisplayName("Between one level and the next, by turns, a dive or a sharp swerve to one side and the other")
    void divesAndSwerves() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, LEVELS);
        int from = 0, lastSide = 0;
        for (int k = 0; k < ride.levels().size(); k++) {
            double steepest = 0, left = 0, right = 0;
            int side = 0;
            for (int i = from + 1; i < ride.levels().get(k).start(); i++) {
                Vec3d step = ride.points().get(i).subtract(ride.points().get(i - 1));
                steepest = Math.max(steepest, Math.toDegrees(Math.atan2(-step.y, step.horizontalLength())));
                double heading = MathHelper.wrapDegrees(Math.toDegrees(ride.headings().get(i)));
                left = Math.max(left, heading);
                right = Math.max(right, -heading);
                if (side == 0 && Math.abs(heading) > 20) side = heading > 0 ? 1 : -1;
            }
            if (k % 2 == 0) {
                assertTrue(steepest >= 50 && steepest <= 62, "dive before " + k + ": " + steepest);
                assertTrue(left < 1 && right < 1, "straight down before " + k);
            } else {
                assertTrue(left > 50 && right > 50, "swerve before " + k + ": " + left + ", " + right);
                assertNotEquals(lastSide, side, "always to the same side");
                lastSide = side;
            }
            from = ride.levels().get(k).end();
        }
    }

    @Test
    @DisplayName("The way into the maze is the one it always had: a wiggle, a full turn and a steep drop")
    void sameEnding() {
        for (int n = 1; n <= 6; n++) {
            SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, LEVELS.subList(0, n));
            List<Vec3d> p = ride.points();
            assertEquals(ride.levels().get(n - 1).end(), ride.ending());
            Vec3d a = p.get(ride.ending()), z = p.get(p.size() - 1);
            assertEquals(56, a.y - z.y, 1.5);
            assertEquals(120, p.size() - ride.ending(), 12);
        }
    }

    @Test
    @DisplayName("Has a spiral and a steep drop")
    void spiralAndDrop() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.YELLOW, List.of());
        List<Double> h = ride.headings();
        // Signed: the left/right wiggles cancel out, only the spiral adds up
        double maxTurn = 0;
        for (int i = 0; i + 80 < h.size(); i++) {
            double turn = 0;
            for (int k = i + 1; k <= i + 80; k++) turn += MathHelper.wrapDegrees(Math.toDegrees(h.get(k) - h.get(k - 1)));
            maxTurn = Math.max(maxTurn, Math.abs(turn));
        }
        assertTrue(maxTurn >= 300, "no spiral: " + maxTurn);
        List<Vec3d> p = ride.points();
        double steepest = 0;
        for (int i = 0; i + 10 < p.size(); i++) {
            double dy = p.get(i).y - p.get(i + 10).y;
            double dh = 0;
            for (int k = i + 1; k <= i + 10; k++) dh += Math.hypot(p.get(k).x - p.get(k - 1).x, p.get(k).z - p.get(k - 1).z);
            steepest = Math.max(steepest, dy / dh);
        }
        assertTrue(steepest >= 1.0, "no drop: " + steepest);
    }

    @Test
    @DisplayName("The tube never runs into itself")
    void noSelfIntersection() {
        for (SlideColor c : SlideColor.values()) {
            for (int n : new int[]{0, 3, 6}) {
                List<Vec3d> p = SlidePath.ride(c, LEVELS.subList(0, n)).points();
                double[] along = new double[p.size()];
                for (int i = 1; i < p.size(); i++) along[i] = along[i - 1] + p.get(i).distanceTo(p.get(i - 1));
                // Points more than 10 blocks apart along the ride must be more than one tube (5 blocks) apart in space
                for (int i = 0; i < p.size(); i++) {
                    for (int j = i + 1; j < p.size(); j++) {
                        if (along[j] - along[i] > 10) assertTrue(p.get(i).distanceTo(p.get(j)) > 5, c + " " + n + ": " + i + " and " + j);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Nothing of the tube but the stretch through a level is in the box of that level, and no two boxes touch")
    void clearOfTheLevels() {
        for (SlideColor c : SlideColor.values()) {
            SlidePath.Ride ride = SlidePath.ride(c, LEVELS);
            for (int k = 0; k < 6; k++) {
                SlidePath.Stretch level = ride.levels().get(k);
                for (int i = 0; i < ride.points().size(); i++) {
                    if (i >= level.start() - 8 && i < level.end() + 8) continue;
                    assertFalse(level.box().expand(2).contains(BlockPos.ofFloored(ride.points().get(i))), c + " " + level.level() + " on the tube at " + i);
                }
                for (int j = k + 1; j < 6; j++) assertFalse(level.box().intersects(ride.levels().get(j).box()), k + "/" + j);
            }
        }
    }

    @Test
    @DisplayName("Tubes stay in the sky, apart from each other, the lobby and the maze")
    void tubesApart() {
        SlideColor[] colors = SlideColor.values();
        for (int i = 0; i < colors.length; i++) {
            for (Vec3d point : SlidePath.ride(colors[i], LEVELS).points()) {
                assertTrue(point.y >= 20 && point.y <= 300);
                assertFalse(FunLobbyLayout.contains(BlockPos.ofFloored(point)));
                assertFalse(FunWorldBuilder.insideMaze(BlockPos.ofFloored(point), 8));
                for (int j = i + 1; j < colors.length; j++) {
                    for (Vec3d other : SlidePath.ride(colors[j], LEVELS).points()) {
                        assertTrue(point.distanceTo(other) > 16);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("The tube never bends tighter than its own width, not even in a swerve")
    void gentleBends() {
        for (SlideColor color : SlideColor.values()) {
            SlidePath.Ride ride = SlidePath.ride(color, LEVELS);
            for (int i = 1; i < ride.points().size() - 1; i++) {
                double turn = Math.abs(ride.headings().get(i) - ride.headings().get(i - 1));
                turn = Math.min(turn, 2 * Math.PI - turn);
                double moved = ride.points().get(i + 1).subtract(ride.points().get(i - 1)).horizontalLength() / 2;
                assertTrue(turn < 0.02 || moved / turn > 2, "bends within " + moved / turn + " blocks at " + i);
            }
        }
    }
}
