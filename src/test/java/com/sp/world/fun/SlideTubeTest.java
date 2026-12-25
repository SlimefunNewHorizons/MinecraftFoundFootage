package com.sp.world.fun;

import com.sp.render.slide.SlideTubeMesh;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tube of a FUN slide around the rider: plastic between the levels and glass in them, closed all round, with nothing in the way.
 */
public class SlideTubeTest {
    private static final double NONE = Double.POSITIVE_INFINITY;

    // How far something of the tube is from there that way, looking only at the pieces around that point of the ride
    private static double distance(SlideTubeMesh mesh, int step, Vec3d from, Vec3d way) {
        double nearest = NONE;
        int here = (int) mesh.segmentAt(step);
        for (int i = Math.max(0, here - 1); i <= Math.min(mesh.size() - 1, here + 1); i++) {
            SlideTubeMesh.Segment segment = mesh.segment(i);
            for (float[] d : List.of(segment.tube(), segment.lamps(), segment.glass())) {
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
    @DisplayName("Closed all round the rider, by glass in the levels and by plastic everywhere else, and never too near the eyes")
    void closedAllRound() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, SlideSceneTest.LEVELS);
        SlideTubeMesh mesh = new SlideTubeMesh(ride);
        for (int i = 0; i < ride.points().size(); i += 3) {
            Vec3d eyes = ride.points().get(i).subtract(mesh.origin());
            Vec3d forward = ride.points().get(Math.min(i + 1, ride.points().size() - 1)).subtract(ride.points().get(Math.max(0, i - 1))).normalize();
            Vec3d left = new Vec3d(0, 1, 0).crossProduct(forward).normalize(), up = forward.crossProduct(left);
            double x = ride.points().get(i).x;
            boolean inside = false;
            for (SlidePath.Stretch level : ride.levels()) inside |= x > level.box().getMinX() + 1 && x < level.box().getMaxX();
            assertEquals(inside, mesh.segment((int) mesh.segmentAt(i)).glass().length > 0, "glass at " + i);
            for (int k = 0; k < 8; k++) {
                double angle = Math.PI * k / 4;
                double wall = distance(mesh, i, eyes, left.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle))));
                assertTrue(wall < 2.6, "a hole at " + i + ", " + k * 45 + " degrees");
                assertTrue(wall > 0.5, "in the rider's face at " + i + ": " + wall);
            }
        }
    }

    @Test
    @DisplayName("The pieces follow one another without a gap, and the rider goes through all of them in turn")
    void inTurn() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.YELLOW, SlideSceneTest.LEVELS);
        SlideTubeMesh mesh = new SlideTubeMesh(ride);
        double last = mesh.segmentAt(0);
        for (double t = 0.25; t < ride.points().size() - 1; t += 0.25) {
            double at = mesh.segmentAt(t);
            assertTrue(at > last && at - last < 0.4, "from " + last + " to " + at + " at " + t);
            last = at;
        }
    }

    @Test
    @DisplayName("Every corner of the tube is inside its picture, and the tube is quick to build")
    void picturesAndCost() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, SlideSceneTest.LEVELS);
        long whole = Long.MAX_VALUE;
        SlideTubeMesh mesh = null;
        for (int round = 0; round < 5; round++) { // the first rounds warm the JIT up
            long start = System.nanoTime();
            mesh = new SlideTubeMesh(ride);
            for (int i = 0; i < mesh.size(); i++) mesh.segment(i);
            whole = Math.min(whole, System.nanoTime() - start);
        }
        int most = 0;
        for (int k = 0; k < mesh.size(); k++) {
            SlideTubeMesh.Segment segment = mesh.segment(k);
            most = Math.max(most, (segment.tube().length + segment.lamps().length + segment.glass().length) / 32);
            for (float[] d : List.of(segment.tube(), segment.lamps(), segment.glass())) {
                for (int i = 0; i < d.length; i += 8) {
                    assertTrue(d[i + 3] >= -1 && d[i + 3] <= 2 && d[i + 4] >= 0 && d[i + 4] <= 1, "u " + d[i + 3] + ", v " + d[i + 4]);
                }
            }
        }
        // The game works them out one by one, on the way
        double each = whole / 1e6 / mesh.size();
        System.out.println("        tube of " + mesh.size() + " pieces, at most " + most + " quads each, in " + each + " ms each");
        assertTrue(most < 8000, most + " quads in a piece");
        assertTrue(each < 3, each + " ms a piece");
    }

    @Test
    @DisplayName("Only levels whose world exists, six at most, in order")
    void stationsMatchShownLevels() {
        List<String> shown = List.of("level1", "gone", "level2", "poolrooms", "inf_grass", "level324", "level94");
        assertEquals(List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94"),
                FunWorldBuilder.stationLevels(shown, id -> !id.equals("gone")));
        assertEquals(List.of(), FunWorldBuilder.stationLevels(List.of("gone"), id -> !id.equals("gone")));
    }
}
