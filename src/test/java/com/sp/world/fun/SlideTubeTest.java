package com.sp.world.fun;

import com.sp.render.slide.SlideTubeMesh;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tube of a FUN slide around the rider: closed between the stops, with a window at each of them, nothing in the way.
 */
public class SlideTubeTest {
    private static final double NONE = Double.POSITIVE_INFINITY;

    // How far something of the tube is from there that way, looking only at the pieces around that point of the ride
    private static double distance(SlideTubeMesh mesh, int step, Vec3d from, Vec3d way) {
        double nearest = NONE;
        int here = (int) mesh.segmentAt(step);
        for (int i = Math.max(0, here - 1); i <= Math.min(mesh.segments().size() - 1, here + 1); i++) {
            for (float[] d : List.of(mesh.segments().get(i).tube(), mesh.segments().get(i).lamps())) {
                for (int q = 0; q < d.length; q += 32) {
                    Vec3d a = corner(d, q), b = corner(d, q + 8), c = corner(d, q + 16), e = corner(d, q + 24);
                    nearest = Math.min(nearest, Math.min(hit(from, way, a, b, c), hit(from, way, a, c, e)));
                }
            }
        }
        return nearest;
    }

    private static Vec3d corner(float[] d, int at) {
        return new Vec3d(d[at] / 16, d[at + 1] / 16, d[at + 2] / 16);
    }

    // Möller-Trumbore
    private static double hit(Vec3d from, Vec3d way, Vec3d a, Vec3d b, Vec3d c) {
        Vec3d ab = b.subtract(a), ac = c.subtract(a), p = way.crossProduct(ac);
        double det = ab.dotProduct(p);
        if (Math.abs(det) < 1e-12) return NONE;
        Vec3d s = from.subtract(a), q = s.crossProduct(ab);
        double u = s.dotProduct(p) / det, v = way.dotProduct(q) / det, t = ac.dotProduct(q) / det;
        return u < -1e-6 || v < -1e-6 || u + v > 1 + 1e-6 || t < 0 ? NONE : t;
    }

    @Test
    @DisplayName("The tube is closed all round the rider, but for a window at every stop, and never too near the eyes")
    void closedWithWindows() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, 3);
        SlideTubeMesh mesh = new SlideTubeMesh(ride);
        for (int i = 0; i < ride.points().size(); i += 3) {
            Vec3d eyes = ride.points().get(i).subtract(mesh.origin());
            Vec3d forward = ride.points().get(Math.min(i + 1, ride.points().size() - 1)).subtract(ride.points().get(Math.max(0, i - 1))).normalize();
            Vec3d left = new Vec3d(0, 1, 0).crossProduct(forward).normalize(), up = forward.crossProduct(left);
            SlidePath.Stop stop = null;
            boolean near = false;
            for (SlidePath.Stop s : ride.stops()) {
                if (i >= s.start() && i < s.end()) stop = s;
                near |= i >= s.start() - 8 && i < s.end() + 8;
            }
            for (int k = 0; k < 8; k++) {
                double angle = Math.PI * k / 4;
                double wall = distance(mesh, i, eyes, left.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle))));
                boolean window = stop != null && k == (stop.side() > 0 ? 0 : 4);
                if (window) {
                    assertTrue(wall > 3, "something in the window at " + i + ": " + wall);
                } else if (!near || k == 2 || k == 6) {
                    assertTrue(wall < 2.6, "a hole at " + i + ", " + k * 45 + " degrees");
                }
                assertTrue(wall > 0.5, "in the rider's face at " + i + ": " + wall);
            }
        }
        assertEquals(3, ride.stops().size());
    }

    @Test
    @DisplayName("Every corner of the tube is inside its picture, and the tube is quick to build")
    void picturesAndCost() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, VistaPlanner.MAX_STATIONS);
        long took = Long.MAX_VALUE;
        SlideTubeMesh mesh = null;
        for (int round = 0; round < 5; round++) { // the first rounds warm the JIT up
            long start = System.nanoTime();
            mesh = new SlideTubeMesh(ride);
            took = Math.min(took, System.nanoTime() - start);
        }
        int most = 0;
        for (SlideTubeMesh.Segment segment : mesh.segments()) {
            most = Math.max(most, (segment.tube().length + segment.lamps().length) / 32);
            for (float[] d : List.of(segment.tube(), segment.lamps())) {
                for (int i = 0; i < d.length; i += 8) {
                    assertTrue(d[i + 3] >= -1 && d[i + 3] <= 2 && d[i + 4] >= 0 && d[i + 4] <= 1, "u " + d[i + 3] + ", v " + d[i + 4]);
                }
            }
        }
        System.out.println("        tube of " + mesh.segments().size() + " pieces, at most " + most + " quads each, in " + took / 1_000_000 + " ms");
        assertTrue(most < 8000, most + " quads in a piece");
        assertTrue(took < 100_000_000L, took / 1_000_000 + " ms");
    }

    @Test
    @DisplayName("Only levels whose world exists get a stop, six at most, in order")
    void stationsMatchShownLevels() {
        List<String> shown = List.of("level1", "gone", "level2", "poolrooms", "inf_grass", "level324", "level94");
        assertEquals(List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94"),
                FunWorldBuilder.stationLevels(shown, id -> !id.equals("gone")));
        assertEquals(List.of(), FunWorldBuilder.stationLevels(List.of("gone"), id -> !id.equals("gone")));
    }
}
