package com.sp.render.slide;

import com.google.gson.Gson;
import com.sp.world.fun.SlidePath;
import com.sp.world.fun.SlideScene;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import static com.sp.world.fun.SlideScene.RADIUS;

/**
 * The tube of a FUN slide as the rider sees it, along the {@link SlidePath.Ride}: smooth round plastic with a joint and a
 * ring of light every four blocks or so and, in every level it goes through, glass between golden rings, with a gate in
 * the walls where it comes in and goes out. The glass and the gates are sculptures (tools/models/slide), bent along the
 * tube. There is confetti in the air. The lamps are apart from the rest, so they can shine in a dark tube, and so is the
 * glass, which goes over everything else. Only geometry, in the order of
 * {@link com.sp.entity.client.model.PartygoerMesh.Bone#quads}: 8 numbers a corner, places in sixteenths of a block from
 * the {@link #origin()}, one picture for everything but the glass.
 */
public final class SlideTubeMesh {
    // About how many blocks along the tube each piece is, and so the picture before it repeats
    private static final double SEGMENT = 4;
    private static final int SIDES = 28;
    private static final double STEP = 0.4;
    // The tube goes on behind the first point of the ride and past the last one
    private static final double BEFORE = 12, AFTER = 40;
    // Blocks over which the tube gets narrower before a level where it has to
    private static final double NARROWING = 3;
    // The picture: the tube on top, below it a strip of plain colours and one for the sculptures
    private static final float TUBE_V = 0.8F, STRIP_V = 0.85F;
    private static final int CELLS = 8, LAMP = 0, FLANGE = 7;
    private static final Sculpture GLASS = Sculpture.load("glass"), GATE = Sculpture.load("gate");

    private final Vec3d origin;
    private final List<Vec3d> line = new ArrayList<>();
    // How far along the tube each point of the line is
    private final List<Double> along = new ArrayList<>();
    private final List<Glass> glasses = new ArrayList<>();
    // Worked out when the rider comes near, a few at a time: all at once would stop the game for a moment
    private final List<Segment> segments = new ArrayList<>();
    // How far along the tube each segment starts, and the end of the last
    private final List<Double> starts = new ArrayList<>(List.of(0.0));
    private final int firstPoint;

    /**
     * @param glass empty but in the levels
     */
    public record Segment(float[] tube, float[] lamps, float[] glass) {}

    // From a to b along the tube, that wide
    private record Glass(double a, double b, double width) {}

    // What Sculta made: for each corner how far along, left and up of the middle of the tube, and its place in the picture
    private record Sculpture(float[] solid, float[] lamps, float[] glass) {
        static Sculpture load(String name) {
            String path = "/assets/spb-revamped/meshes/slide/" + name + ".json";
            try (Reader in = new InputStreamReader(Objects.requireNonNull(SlideTubeMesh.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
                return new Gson().fromJson(in, Sculpture.class);
            } catch (IOException e) {
                throw new UncheckedIOException(path, e);
            }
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

        for (SlidePath.Stretch level : ride.levels()) {
            // From the inner side of the wall it comes in by to that of the other
            double west = level.box().getMinX() + 1, east = level.box().getMaxX();
            this.glasses.add(new Glass(this.alongAt(west, level.start()), this.alongAt(east, level.end() - 1), level.plan().tube()));
        }
        for (Glass glass : this.glasses) {
            this.divide(glass.a());
            this.divide(glass.b());
        }
        this.divide(this.length());
    }

    // How far along the tube it gets to that x, about that point of the ride
    private double alongAt(double x, int point) {
        int i = this.firstPoint + point;
        while (this.line.get(i).x > x) i--;
        while (this.line.get(i + 1).x < x) i++;
        double a = this.line.get(i).x, b = this.line.get(i + 1).x;
        return MathHelper.lerp((x - a) / (b - a), this.along.get(i), this.along.get(i + 1));
    }

    // Whole pieces from the end of the last to there
    private void divide(double to) {
        double from = this.starts.get(this.starts.size() - 1);
        int pieces = Math.max(1, (int) Math.round((to - from) / SEGMENT));
        for (int i = 1; i <= pieces; i++) {
            this.starts.add(MathHelper.lerp((double) i / pieces, from, to));
            this.segments.add(null);
        }
    }

    private Segment build(int index) {
        double from = this.starts.get(index), to = this.starts.get(index + 1);
        for (Glass glass : this.glasses) {
            if (from >= glass.a() - 1e-6 && to <= glass.b() + 1e-6) {
                return this.glass(from, to, from - glass.a() < 1e-6, glass.b() - to < 1e-6);
            }
        }
        return this.plastic(index, from, to);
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

    public int size() {
        return this.segments.size();
    }

    public Segment segment(int index) {
        Segment segment = this.segments.get(index);
        if (segment == null) this.segments.set(index, segment = this.build(index));
        return segment;
    }

    /**
     * The piece the rider is in at {@code tubeStep} ticks into the ride, and how far through it.
     */
    public double segmentAt(double tubeStep) {
        double at = MathHelper.clamp(this.firstPoint + tubeStep, 0, this.line.size() - 1.001);
        int i = (int) at;
        double s = MathHelper.lerp(at - i, this.along.get(i), this.along.get(i + 1));
        int k = 0;
        while (k < this.segments.size() - 1 && this.starts.get(k + 1) <= s) k++;
        return k + MathHelper.clamp((s - this.starts.get(k)) / (this.starts.get(k + 1) - this.starts.get(k)), 0, 0.999);
    }

    // A place in the tube: its middle there and the ways left and up, square to the way it goes
    private record Frame(Vec3d middle, Vec3d forward, Vec3d left, Vec3d up, double width) {
        Vec3d at(double angle, double radius) {
            return this.middle.add(this.out(angle).multiply(radius * this.width));
        }

        Vec3d beside(double toLeft, double toUp) {
            return this.middle.add(this.left.multiply(toLeft * this.width)).add(this.up.multiply(toUp * this.width));
        }

        Vec3d out(double angle) {
            return this.left.multiply(Math.cos(angle)).add(this.up.multiply(Math.sin(angle)));
        }
    }

    private Frame frame(double s) {
        Vec3d forward = this.point(s + 0.2).subtract(this.point(s - 0.2)).normalize();
        Vec3d left = new Vec3d(0, 1, 0).crossProduct(forward).normalize();
        Vec3d up = forward.crossProduct(left);
        double width = 1;
        for (Glass glass : this.glasses) {
            double away = Math.max(0, Math.max(glass.a() - 1 - s, s - glass.b() - 1)) / NARROWING;
            if (away < 1) width = MathHelper.lerp(away * away * (3 - 2 * away), glass.width(), 1);
        }
        return new Frame(this.point(s).subtract(this.origin).add(0, SlideScene.RAISED, 0), forward, left, up, width);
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

    private Segment plastic(int index, double from, double to) {
        Quads quads = new Quads(), lamps = new Quads();
        int slices = (int) Math.round((to - from) / STEP);
        for (int i = 0; i < slices; i++) {
            double v0 = (double) i / slices, v1 = (i + 1.0) / slices;
            this.band(quads, MathHelper.lerp(v0, from, to), RADIUS, MathHelper.lerp(v1, from, to), RADIUS, (float) v0 * TUBE_V, (float) v1 * TUBE_V, -1);
        }
        // The joint: a flange standing in from the wall, with the light along it
        double in = RADIUS - 0.09, lamp = RADIUS - 0.12;
        this.band(quads, from + 0.02, RADIUS, from + 0.05, in, 0, 0, FLANGE);
        this.band(quads, from + 0.05, in, from + 0.1, in, 0, 0, FLANGE);
        this.band(lamps, from + 0.1, in, from + 0.12, lamp, 0, 0, LAMP);
        this.band(lamps, from + 0.12, lamp, from + 0.22, lamp, 0, 0, LAMP);
        this.band(lamps, from + 0.22, lamp, from + 0.24, in, 0, 0, LAMP);
        this.band(quads, from + 0.24, in, from + 0.29, in, 0, 0, FLANGE);
        this.band(quads, from + 0.29, in, from + 0.32, RADIUS, 0, 0, FLANGE);
        this.confetti(quads, index, from, to);
        return new Segment(quads.toArray(), lamps.toArray(), new float[0]);
    }

    private Segment glass(double from, double to, boolean first, boolean last) {
        Quads quads = new Quads(), lamps = new Quads(), glass = new Quads();
        double stretch = (to - from) / SEGMENT;
        this.bend(quads, GLASS.solid(), from, stretch);
        this.bend(lamps, GLASS.lamps(), from, stretch);
        this.bend(glass, GLASS.glass(), from, stretch);
        for (double gate : new double[]{first ? 1 : 0, last ? -1 : 0}) {
            if (gate == 0) continue;
            this.bend(quads, GATE.solid(), gate > 0 ? from : to, gate);
            this.bend(lamps, GATE.lamps(), gate > 0 ? from : to, gate);
        }
        return new Segment(quads.toArray(), lamps.toArray(), glass.toArray());
    }

    // A sculpture from that place along the tube on; backwards with a negative stretch
    private void bend(Quads quads, float[] d, double from, double stretch) {
        // Many corners are just as far along
        Map<Float, Frame> frames = new HashMap<>();
        Vec3d[] at = new Vec3d[4];
        for (int q = 0; q < d.length; q += 20) {
            for (int c = 0; c < 4; c++) {
                int i = q + c * 5;
                at[c] = frames.computeIfAbsent(d[i], a -> this.frame(from + a * stretch)).beside(d[i + 1], d[i + 2]);
            }
            Vec3d normal = at[2].subtract(at[0]).crossProduct(at[3].subtract(at[1])).normalize();
            for (int c = 0; c < 4; c++) quads.corner(at[c], d[q + c * 5 + 3], d[q + c * 5 + 4], normal);
        }
    }

    // A ring of wall from one place along the tube to another. Plain when it has a cell
    private void band(Quads quads, double s0, double r0, double s1, double r1, float v0, float v1, int cell) {
        Frame f0 = this.frame(s0), f1 = this.frame(s1);
        for (int k = 0; k < SIDES; k++) {
            double a = MathHelper.TAU * k / SIDES, b = MathHelper.TAU * (k + 1) / SIDES;
            if (cell >= 0) {
                quads.plain(cell, f0.at(a, r0), f0.at(b, r0), f1.at(b, r1), f1.at(a, r1), f0.out((a + b) / 2).negate());
                continue;
            }
            quads.corner(f0.at(a, r0), turn(a), v0, f0.out(a).negate());
            quads.corner(f0.at(b, r0), turn(b), v0, f0.out(b).negate());
            quads.corner(f1.at(b, r1), turn(b), v1, f1.out(b).negate());
            quads.corner(f1.at(a, r1), turn(a), v1, f1.out(a).negate());
        }
    }

    private static float turn(double angle) {
        return (float) (angle / MathHelper.TAU);
    }

    // Bits of paper floating in the tube, never where the eyes go through
    private void confetti(Quads quads, int index, double from, double to) {
        Random random = new Random(index * 7919L);
        for (int i = 0; i < 9; i++) {
            Frame f = this.frame(MathHelper.lerp(random.nextDouble(), from, to));
            Vec3d at = f.at(random.nextDouble() * MathHelper.TAU, 0.75 + random.nextDouble() * 0.65);
            Vec3d eyes = f.middle().add(0, -SlideScene.RAISED, 0);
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

        float[] toArray() {
            return java.util.Arrays.copyOf(this.data, this.size);
        }
    }
}
