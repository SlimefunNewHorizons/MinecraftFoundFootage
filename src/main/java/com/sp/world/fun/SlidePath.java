package com.sp.world.fun;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ride down a FUN slide, one point per tick, worked out the same on the server and on every client.
 * <p>
 * The tube always heads +X, wiggling left and right within 2.5 blocks of its line, and stops in front of each view,
 * which sits beside it (±Z): nothing of the tube ever runs into a view. After the last view comes a spiral, to the
 * side away from that view, and a steep drop. Each color has its own tube, far from the lobby, the maze and the others.
 */
public final class SlidePath {
    /**
     * Ticks of the ride inside the lobby, into the dark mouth of the slide, before the real tube.
     */
    public static final int ENTRY_TICKS = 20;
    public static final int STOP_TICKS = 48;
    private static final int DARK_TICKS = 10;
    private static final double CRUISE_LENGTH = 11.5;
    private static final int DROP_TICKS = 32;
    private static final double WIGGLE = 2.5;
    private static final double SPIRAL_RADIUS = 6;
    private static final double MAX_SPEED_CHANGE = 0.04;
    private static final Map<String, Ride> RIDES = new HashMap<>();

    /**
     * Where the ride stops in front of a view: points {@code start} (inclusive) to {@code end} (exclusive), with the
     * window on the left of the way the tube heads ({@code side} +1) or on its right (-1).
     */
    public record Stop(int start, int end, int side) {
        /**
         * Horizontal unit vector from the tube to the window, at the middle of the stop.
         */
        public Vec3d sideVector(Ride ride) {
            double a = ride.headings().get((this.start + this.end) / 2);
            return new Vec3d(Math.sin(a), 0, -Math.cos(a)).multiply(this.side);
        }
    }

    /**
     * @param headings the way the tube heads at each point, in radians around +X
     */
    public record Ride(List<Vec3d> points, List<Double> headings, List<Stop> stops) {}

    private SlidePath() {}

    public static BlockPos tubeStart(SlideColor color) {
        return new BlockPos(-4000, 200, color.ordinal() * 600);
    }

    /**
     * The ride of a tube with {@code stations} views (0 to 6).
     */
    public static synchronized Ride ride(SlideColor color, int stations) {
        return RIDES.computeIfAbsent(color + "/" + stations, key -> build(color, stations));
    }

    /**
     * From the top step, through the slide's mouth in the lobby into its dark tunnel, before the ride jumps to the
     * real tube. Like every ride point it is where the rider's eyes go, here halfway up the tunnel: a slow push off
     * that picks up speed, and a small dip at the end, as if tipping over the edge.
     */
    public static List<Vec3d> entry(SlideColor color) {
        BlockPos mouth = FunLobbyLayout.slideEntrances().get(color);
        Vec3d at = new Vec3d(mouth.getX() + 0.5, mouth.getY() + 1.5, mouth.getZ() + 1.2);
        List<Vec3d> points = new ArrayList<>(ENTRY_TICKS);
        double speed = 0.08;
        for (int i = 0; i < ENTRY_TICKS; i++) {
            points.add(at);
            speed = Math.min(0.5, speed + 0.03);
            at = at.add(0, i >= ENTRY_TICKS - 8 ? -0.06 : 0, -speed);
        }
        return points;
    }

    private static Ride build(SlideColor color, int stations) {
        Builder b = new Builder(Vec3d.ofBottomCenter(tubeStart(color)));
        b.straight(DARK_TICKS, 0.4, 0.1);

        int cruises = Math.max(stations + 1, 6);
        int nextStop = 0;
        for (int c = 1; c <= cruises; c++) {
            b.cruise(c % 2 == 1 ? 1 : -1);
            // Stop k goes right after cruise number (k + 1) * C / (n + 1)
            while (nextStop < stations && (nextStop + 1) * cruises / (stations + 1) == c) {
                b.stop(nextStop % 2 == 0 ? 1 : -1);
                nextStop++;
            }
        }

        int lastSide = stations == 0 ? -1 : ((stations - 1) % 2 == 0 ? 1 : -1);
        b.spiral(-lastSide);
        b.straight(DROP_TICKS, 0.9, 1.2);
        return new Ride(List.copyOf(b.points), List.copyOf(b.headings), List.copyOf(b.stops));
    }

    // Walks the tube one tick at a time, easing the speed towards each stretch's own
    private static final class Builder {
        final List<Vec3d> points = new ArrayList<>();
        final List<Double> headings = new ArrayList<>();
        final List<Stop> stops = new ArrayList<>();
        Vec3d at;
        double speed = 0.4;
        double heading = 0;

        Builder(Vec3d start) {
            this.at = start;
        }

        private void ease(double target) {
            this.speed += MathHelper.clamp(target - this.speed, -MAX_SPEED_CHANGE, MAX_SPEED_CHANGE);
        }

        // One tick: the point is where the tick starts, then the tube moves on
        private void step(double dx, double dy, double dz) {
            this.points.add(this.at);
            this.heading = Math.atan2(dz, dx);
            this.headings.add(this.heading);
            this.at = this.at.add(dx, -dy, dz);
        }

        void straight(int ticks, double target, double slope) {
            for (int i = 0; i < ticks; i++) {
                this.ease(target);
                this.step(this.speed, this.speed * slope, 0);
            }
        }

        // A bump to one side and back to the line, so the tube curves left then right (or the other way)
        void cruise(int sign) {
            // By length, not by time: leaving a stop slowly, the tube must not turn any sharper
            for (double x = 0; x < CRUISE_LENGTH; ) {
                this.ease(0.6);
                double dx = this.speed;
                for (int k = 0; k < 4; k++) dx *= this.speed / Math.hypot(dx, bump(x + dx) - bump(x));
                this.step(dx, this.speed * 0.35, sign * (bump(x + dx) - bump(x)));
                x += dx;
            }
        }

        private static double bump(double x) {
            return WIGGLE * (1 - Math.cos(MathHelper.TAU * Math.min(1, x / CRUISE_LENGTH))) / 2;
        }

        void stop(int side) {
            int start = this.points.size();
            for (int i = 0; i < STOP_TICKS; i++) {
                this.ease(0.12);
                this.step(this.speed, 0, 0);
            }
            this.stops.add(new Stop(start, start + STOP_TICKS, side));
        }

        // A full turn around a vertical axis to that side (+1 left, -1 right), back heading +X at the end
        void spiral(int side) {
            double turned = 0;
            double a = 0;
            // Steps as long as the speed, so the speed eases smoothly in and out of the spiral; the last one may
            // turn a few degrees past the full circle
            while (turned < MathHelper.TAU) {
                this.ease(0.55);
                double turn = this.speed / SPIRAL_RADIUS;
                // Turning left is the heading going down (left of (cos a, sin a) is (sin a, -cos a))
                double mid = a - side * turn / 2;
                this.step(Math.cos(mid) * this.speed, this.speed * 0.5, Math.sin(mid) * this.speed);
                a -= side * turn;
                turned += turn;
            }
        }
    }
}
