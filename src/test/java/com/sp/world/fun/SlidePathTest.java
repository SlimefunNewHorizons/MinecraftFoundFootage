package com.sp.world.fun;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The ride down a FUN slide: wiggles, a stop at every view, a spiral and a drop at the end.
 */
public class SlidePathTest {

    @Test
    @DisplayName("12 to 29 seconds of tube, under 30 s with the entry")
    void rideLength() {
        for (SlideColor c : SlideColor.values()) {
            for (int n = 0; n <= 6; n++) {
                int size = SlidePath.ride(c, n).points().size();
                assertTrue(size >= 220 && size + SlidePath.ENTRY_TICKS <= 600, c + " " + n + ": " + size);
            }
        }
    }

    @Test
    @DisplayName("No stations: still a full ride, with no stops")
    void noStationsStillRides() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, 0);
        assertTrue(ride.stops().isEmpty());
        assertTrue(ride.points().size() >= 220);
    }

    @Test
    @DisplayName("Never climbs, never stops dead, never too fast, and eases its speed")
    void speedAndDescent() {
        for (SlideColor c : SlideColor.values()) {
            List<Vec3d> p = SlidePath.ride(c, 6).points();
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
    @DisplayName("One flat, slow stop of 2.4 s per station, sides alternating")
    void stops() {
        for (int n = 1; n <= 6; n++) {
            SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, n);
            assertEquals(n, ride.stops().size());
            for (int k = 0; k < n; k++) {
                SlidePath.Stop s = ride.stops().get(k);
                assertEquals(48, s.end() - s.start());
                assertEquals(k % 2 == 0 ? 1 : -1, s.side());
                int mid = (s.start() + s.end()) / 2;
                assertEquals(ride.points().get(s.start()).y, ride.points().get(s.end() - 1).y, 1e-9);
                Vec3d a = ride.points().get(mid), b = ride.points().get(mid + 1);
                assertTrue(Math.hypot(b.x - a.x, b.z - a.z) <= 0.2);
            }
        }
    }

    @Test
    @DisplayName("Has a spiral and a steep drop")
    void spiralAndDrop() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.YELLOW, 0);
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
                List<Vec3d> p = SlidePath.ride(c, n).points();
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
    @DisplayName("Before the spiral the tube keeps within 2.5 blocks of its line, so it never enters a view")
    void staysOnItsLine() {
        for (SlideColor c : SlideColor.values()) {
            for (int n = 0; n <= 6; n++) {
                SlidePath.Ride ride = SlidePath.ride(c, n);
                int lastStopEnd = ride.stops().isEmpty() ? 0 : ride.stops().get(n - 1).end();
                double lineZ = SlidePath.tubeStart(c).getZ() + 0.5;
                for (int i = 0; i < lastStopEnd; i++) {
                    assertTrue(Math.abs(ride.points().get(i).z - lineZ) <= 2.5 + 1e-6, c + " " + n + " at " + i);
                    if (i > 0) assertTrue(ride.points().get(i).x > ride.points().get(i - 1).x, "goes +X at " + i);
                }
            }
        }
    }

    @Test
    @DisplayName("Tubes stay in the sky, apart from each other, the lobby and the maze")
    void tubesApart() {
        SlideColor[] colors = SlideColor.values();
        for (int i = 0; i < colors.length; i++) {
            for (Vec3d point : SlidePath.ride(colors[i], 6).points()) {
                assertTrue(point.y >= 20 && point.y <= 340);
                assertFalse(FunLobbyLayout.contains(BlockPos.ofFloored(point)));
                assertFalse(FunWorldBuilder.insideMaze(BlockPos.ofFloored(point), 8));
                for (int j = i + 1; j < colors.length; j++) {
                    for (Vec3d other : SlidePath.ride(colors[j], 6).points()) {
                        assertTrue(point.distanceTo(other) > 16);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("The tube never bends tighter than its own width, not even leaving a stop")
    void gentleBends() {
        for (SlideColor color : SlideColor.values()) {
            SlidePath.Ride ride = SlidePath.ride(color, 3);
            for (int i = 1; i < ride.points().size() - 1; i++) {
                double turn = Math.abs(ride.headings().get(i) - ride.headings().get(i - 1));
                turn = Math.min(turn, 2 * Math.PI - turn);
                double moved = ride.points().get(i + 1).subtract(ride.points().get(i - 1)).horizontalLength() / 2;
                assertTrue(turn < 0.02 || moved / turn > 2, "bends within " + moved / turn + " blocks at " + i);
            }
        }
    }
}
