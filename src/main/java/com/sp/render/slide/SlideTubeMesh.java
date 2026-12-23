package com.sp.render.slide;

import com.sp.world.fun.SlidePath;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The tube of a FUN slide as the rider sees it: a smooth round tube along the {@link SlidePath.Ride}, with a joint and a
 * ring of light every {@link #SEGMENT} blocks, a rounded window with bulbs round it at every stop, and confetti in the
 * air. The lamps apart from the rest, so they can shine in a dark tube. Only geometry, in the order of {@link com.sp.entity.client.model.PartygoerMesh.Bone#quads}: 8 numbers a corner,
 * places in sixteenths of a block from the {@link #origin()}, one picture for everything.
 */
public final class SlideTubeMesh {
    /**
     * Blocks along the tube of each piece, and of the picture before it repeats.
     */
    public static final double SEGMENT = 4;
    static final double RADIUS = 1.55;
    // The rider sits: the eyes go a little under the middle of the tube
    private static final double RAISED = 0.3;
    private static final int SIDES = 28;
    private static final double STEP = 0.4, FINE_STEP = 0.1;
    // The tube goes on behind the first point of the ride and past the last one
    private static final double BEFORE = 12, AFTER = 40;
    // Half the height of a window, as an angle, how far it goes on past its stop, and the length of its round ends
    private static final double WINDOW = Math.toRadians(46), WINDOW_MARGIN = 1.6, WINDOW_END = 1.1;
    // The picture: the tube on top, below it a strip of plain colours
    private static final float TUBE_V = 256 / 288F, STRIP_V = 272 / 288F;
    private static final int CELLS = 8, LAMP = 0, GOLD = 1, FLANGE = 7;

    private final Vec3d origin;
    private final List<Vec3d> line = new ArrayList<>();
    // How far along the tube each point of the line is
    private final List<Double> along = new ArrayList<>();
    private final List<Window> windows = new ArrayList<>();
    private final List<Segment> segments = new ArrayList<>();
    private final int firstPoint;

    public record Segment(float[] tube, float[] lamps) {}

    // From a to b along the tube, its middle at that angle
    private record Window(double a, double b, double angle) {
        double halfAngle(double s) {
            double in = Math.min(s - this.a, this.b - s);
            if (in <= 0) return 0;
            double rest = 1 - Math.min(1, in / WINDOW_END);
            return WINDOW * Math.sqrt(1 - rest * rest);
        }
    }

    public SlideTubeMesh(SlidePath.Ride ride) {
        List<Vec3d> points = ride.points();
        Vec3d first = points.get(0), last = points.get(points.size() - 1);
        this.origin = first;
        Vec3d in = points.get(1).subtract(first).normalize(), out = last.subtract(points.get(points.size() - 2)).normalize();
        for (int i = (int) BEFORE; i >= 1; i--) this.append(first.subtract(in.multiply(i)));
        this.firstPoint = this.line.size();
        points.forEach(this::append);
        for (int i = 1; i <= AFTER; i++) this.append(last.add(out.multiply(i)));

        for (SlidePath.Stop stop : ride.stops()) {
            // At the height of the eyes, which are under the middle of the tube
            double angle = stop.side() > 0 ? -Math.asin(RAISED / RADIUS) : Math.PI + Math.asin(RAISED / RADIUS);
            this.windows.add(new Window(this.along.get(this.firstPoint + stop.start()) - WINDOW_MARGIN,
                    this.along.get(this.firstPoint + stop.end()) + WINDOW_MARGIN, angle));
        }
        for (int i = 0; (i + 1) * SEGMENT <= this.length(); i++) this.segments.add(this.build(i));
    }

    private void append(Vec3d point) {
        this.along.add(this.line.isEmpty() ? 0 : this.length() + point.distanceTo(this.line.get(this.line.size() - 1)));
        this.line.add(point);
    }

    private double length() {
        return this.along.get(this.along.size() - 1);
    }

    public Vec3d origin() {
        return this.origin;
    }

    public List<Segment> segments() {
        return this.segments;
    }

    /**
     * The piece the rider is in at {@code tubeStep} ticks into the ride (fractional).
     */
    public double segmentAt(double tubeStep) {
        double at = MathHelper.clamp(this.firstPoint + tubeStep, 0, this.line.size() - 1.001);
        int i = (int) at;
        return MathHelper.lerp(at - i, this.along.get(i), this.along.get(i + 1)) / SEGMENT;
    }

    // A place in the tube: its middle there and the ways left and up, square to the way it goes
    private record Frame(Vec3d middle, Vec3d forward, Vec3d left, Vec3d up) {
        Vec3d at(double angle, double radius) {
            return this.middle.add(this.out(angle).multiply(radius));
        }

        Vec3d out(double angle) {
            return this.left.multiply(Math.cos(angle)).add(this.up.multiply(Math.sin(angle)));
        }
    }

    private Frame frame(double s) {
        Vec3d forward = this.point(s + 0.2).subtract(this.point(s - 0.2)).normalize();
        Vec3d left = new Vec3d(0, 1, 0).crossProduct(forward).normalize();
        Vec3d up = forward.crossProduct(left);
        return new Frame(this.point(s).subtract(this.origin).add(0, RAISED, 0), forward, left, up);
    }

    // Smooth through the points of the line (Catmull-Rom)
    private Vec3d point(double s) {
        s = MathHelper.clamp(s, 0, this.length());
        int low = 0, high = this.along.size() - 1;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (this.along.get(middle) <= s) low = middle;
            else high = middle;
        }
        double t = (s - this.along.get(low)) / Math.max(1e-9, this.along.get(high) - this.along.get(low));
        Vec3d p0 = this.line.get(Math.max(0, low - 1)), p1 = this.line.get(low), p2 = this.line.get(high),
                p3 = this.line.get(Math.min(this.line.size() - 1, high + 1));
        return p1.multiply(2).add(p2.subtract(p0).multiply(t))
                .add(p0.multiply(2).subtract(p1.multiply(5)).add(p2.multiply(4)).subtract(p3).multiply(t * t))
                .add(p1.multiply(3).subtract(p0).subtract(p2.multiply(3)).add(p3).multiply(t * t * t)).multiply(0.5);
    }

    private Segment build(int index) {
        double from = index * SEGMENT, to = from + SEGMENT;
        Window window = null;
        for (Window w : this.windows) {
            if (w.a() < to && w.b() > from) window = w;
        }
        Quads quads = new Quads(), lamps = new Quads();
        int slices = (int) Math.round(SEGMENT / (window == null ? STEP : FINE_STEP));
        for (int i = 0; i < slices; i++) {
            double v0 = (double) i / slices, v1 = (i + 1.0) / slices;
            this.band(quads, window, from + v0 * SEGMENT, RADIUS, from + v1 * SEGMENT, RADIUS, (float) v0 * TUBE_V, (float) v1 * TUBE_V, -1);
        }
        // The joint: a flange standing in from the wall, with the light along it
        double in = RADIUS - 0.09, lamp = RADIUS - 0.12;
        this.band(quads, window, from + 0.02, RADIUS, from + 0.05, in, 0, 0, FLANGE);
        this.band(quads, window, from + 0.05, in, from + 0.1, in, 0, 0, FLANGE);
        this.band(lamps, window, from + 0.1, in, from + 0.12, lamp, 0, 0, LAMP);
        this.band(lamps, window, from + 0.12, lamp, from + 0.22, lamp, 0, 0, LAMP);
        this.band(lamps, window, from + 0.22, lamp, from + 0.24, in, 0, 0, LAMP);
        this.band(quads, window, from + 0.24, in, from + 0.29, in, 0, 0, FLANGE);
        this.band(quads, window, from + 0.29, in, from + 0.32, RADIUS, 0, 0, FLANGE);
        if (window != null) this.windowFrame(quads, lamps, window, from, to);
        this.confetti(quads, index, from);
        return new Segment(quads.toArray(), lamps.toArray());
    }

    // A ring of wall from one place along the tube to another, but for the window. Plain when it has a cell
    private void band(Quads quads, Window window, double s0, double r0, double s1, double r1, float v0, float v1, int cell) {
        Frame f0 = this.frame(s0), f1 = this.frame(s1);
        double middle = window == null ? 0 : window.angle();
        double open0 = window == null ? 0 : window.halfAngle(s0), open1 = window == null ? 0 : window.halfAngle(s1);
        for (int k = 0; k < SIDES; k++) {
            double a = middle + open0 + (MathHelper.TAU - 2 * open0) * k / SIDES, b = middle + open0 + (MathHelper.TAU - 2 * open0) * (k + 1) / SIDES;
            double c = middle + open1 + (MathHelper.TAU - 2 * open1) * (k + 1) / SIDES, d = middle + open1 + (MathHelper.TAU - 2 * open1) * k / SIDES;
            if (cell >= 0) {
                quads.plain(cell, f0.at(a, r0), f0.at(b, r0), f1.at(c, r1), f1.at(d, r1), f0.out((a + b) / 2).negate());
                continue;
            }
            quads.corner(f0.at(a, r0), turn(a), v0, f0.out(a).negate());
            quads.corner(f0.at(b, r0), turn(b), v0, f0.out(b).negate());
            quads.corner(f1.at(c, r1), turn(c), v1, f1.out(c).negate());
            quads.corner(f1.at(d, r1), turn(d), v1, f1.out(d).negate());
        }
    }

    private static float turn(double angle) {
        return (float) (angle / MathHelper.TAU);
    }

    // A golden rail round the edge of the window and bulbs beside it, only the stretch between two places along the tube
    private void windowFrame(Quads quads, Quads lamps, Window window, double from, double to) {
        double start = Math.max(from, window.a()), end = Math.min(to, window.b());
        int steps = (int) Math.ceil((end - start) / FINE_STEP);
        for (int edge = -1; edge <= 1; edge += 2) {
            for (int i = 0; i < steps; i++) {
                double s0 = start + (end - start) * i / steps, s1 = start + (end - start) * (i + 1) / steps;
                double a0 = window.angle() + edge * window.halfAngle(s0), a1 = window.angle() + edge * window.halfAngle(s1);
                Frame f0 = this.frame(s0), f1 = this.frame(s1);
                Vec3d p0 = f0.at(a0, RADIUS - 0.03), p1 = f1.at(a1, RADIUS - 0.03);
                if (p0.squaredDistanceTo(p1) < 1e-8) continue;
                Vec3d along = p1.subtract(p0).normalize(), inward = f0.out(a0).negate(), across = along.crossProduct(inward).normalize();
                for (int k = 0; k < 6; k++) {
                    Vec3d o0 = corner(inward, across, k), o1 = corner(inward, across, k + 1);
                    quads.plain(GOLD, p0.add(o0), p0.add(o1), p1.add(o1), p1.add(o0), o0.add(o1).normalize());
                }
            }
        }
        // The bulbs: evenly along the edge, on the wall just outside the rail
        double spacing = 0.42, walked = 0;
        Vec3d[] last = new Vec3d[2];
        for (double s = window.a(); s < Math.min(to, window.b()); s += 0.02) {
            Frame f = this.frame(s);
            double open = window.halfAngle(s) + 0.13;
            Vec3d top = f.at(window.angle() + open, RADIUS - 0.05);
            if (last[0] != null) walked += top.distanceTo(last[0]);
            last[0] = top;
            if (walked < spacing) continue;
            walked = 0;
            if (s < from) continue;
            lamps.bulb(top);
            lamps.bulb(f.at(window.angle() - open, RADIUS - 0.05));
        }
    }

    private static Vec3d corner(Vec3d inward, Vec3d across, int k) {
        double a = MathHelper.TAU * k / 6;
        return inward.multiply(Math.cos(a) * 0.07).add(across.multiply(Math.sin(a) * 0.07));
    }

    // Bits of paper floating in the tube, never where the eyes go through
    private void confetti(Quads quads, int index, double from) {
        Random random = new Random(index * 7919L);
        for (int i = 0; i < 9; i++) {
            Frame f = this.frame(from + random.nextDouble() * SEGMENT);
            Vec3d at = f.at(random.nextDouble() * MathHelper.TAU, 0.75 + random.nextDouble() * 0.65);
            Vec3d eyes = f.middle().add(0, -RAISED, 0);
            if (at.distanceTo(eyes) < 0.6) continue;
            Vec3d a = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3d b = a.crossProduct(f.forward()).normalize();
            double w = 0.025 + random.nextDouble() * 0.03, h = 0.02 + random.nextDouble() * 0.02;
            a = a.multiply(w);
            b = b.multiply(h);
            quads.plain(2 + random.nextInt(5), at.add(a).add(b), at.subtract(a).add(b), at.subtract(a).subtract(b), at.add(a).subtract(b), f.up());
        }
    }

    // Collects corners into one array
    private static final class Quads {
        private float[] data = new float[1 << 14];
        private int size;

        void corner(Vec3d p, float u, float v, Vec3d normal) {
            if (this.size + 8 > this.data.length) this.data = java.util.Arrays.copyOf(this.data, this.data.length * 2);
            this.data[this.size++] = (float) p.x * 16;
            this.data[this.size++] = (float) p.y * 16;
            this.data[this.size++] = (float) p.z * 16;
            this.data[this.size++] = u;
            this.data[this.size++] = v;
            this.data[this.size++] = (float) normal.x;
            this.data[this.size++] = (float) normal.y;
            this.data[this.size++] = (float) normal.z;
        }

        void plain(int cell, Vec3d a, Vec3d b, Vec3d c, Vec3d d, Vec3d normal) {
            float u = (cell + 0.5F) / CELLS;
            this.corner(a, u, STRIP_V, normal);
            this.corner(b, u, STRIP_V, normal);
            this.corner(c, u, STRIP_V, normal);
            this.corner(d, u, STRIP_V, normal);
        }

        // Round enough for its size: three rings of six
        void bulb(Vec3d middle) {
            double r = 0.055;
            for (int ring = 0; ring < 3; ring++) {
                double y0 = Math.PI * ring / 3 - Math.PI / 2, y1 = Math.PI * (ring + 1) / 3 - Math.PI / 2;
                for (int k = 0; k < 6; k++) {
                    double a = MathHelper.TAU * k / 6, b = MathHelper.TAU * (k + 1) / 6;
                    this.plain(LAMP, middle.add(ball(a, y0, r)), middle.add(ball(b, y0, r)), middle.add(ball(b, y1, r)), middle.add(ball(a, y1, r)), ball(a, 0, 1));
                }
            }
        }

        private static Vec3d ball(double a, double y, double r) {
            return new Vec3d(Math.cos(a) * Math.cos(y) * r, Math.sin(y) * r, Math.sin(a) * Math.cos(y) * r);
        }

        float[] toArray() {
            return java.util.Arrays.copyOf(this.data, this.size);
        }
    }
}
