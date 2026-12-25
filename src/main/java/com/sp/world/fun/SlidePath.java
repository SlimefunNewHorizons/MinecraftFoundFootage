package com.sp.world.fun;

import net.minecraft.util.math.BlockBox;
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
 * The tube heads +X and goes right through a piece of every level still to come (see {@link SlideScene}). Between one
 * and the next it dives or swerves, by turns, and is always back on its line for the next. After the last comes a
 * spiral and a steep drop. Each color has its own tube, far from the lobby, the maze and the others.
 */
public final class SlidePath {
    /**
     * Ticks of the ride inside the lobby, into the dark mouth of the slide, before the real tube.
     */
    public static final int ENTRY_TICKS = 20;
    private static final int DARK_TICKS = 45;
    private static final double CRUISE_LENGTH = 11.5;
    private static final int DROP_TICKS = 32;
    private static final double WIGGLE = 2.5;
    private static final double SPIRAL_RADIUS = 6;
    private static final double MAX_SPEED_CHANGE = 0.04;
    // Blocks along and down a dive, about 55 degrees at its steepest
    private static final double DIVE_LENGTH = 15, DIVE_DROP = 14;
    // Blocks of tube of a swerve, how far it turns to each side (radians) and how much it goes down
    private static final double SWERVE_LENGTH = 26, SWERVE_TURN = 1.05, SWERVE_DROP = 4;
    // Dives and swerves of a ride with no level left to show
    private static final int LEAST_CHANGES = 4;
    private static final Map<String, Ride> RIDES = new HashMap<>();

    /**
     * A level the tube goes through: points {@code start} (inclusive) to {@code end} (exclusive), inside the box whose
     * north west bottom corner is {@code corner}.
     */
    public record Stretch(String level, int start, int end, BlockPos corner) {
        public SlideScene.Plan plan() {
            return SlideScene.plan(this.level);
        }

        public BlockBox box() {
            SlideScene.Plan p = this.plan();
            return BlockBox.create(this.corner, this.corner.add(p.length() - 1, p.height() - 1, p.width() - 1));
        }
    }

    /**
     * @param headings the way the tube heads at each point, in radians around +X
     * @param ending   the point where what follows the last level starts: a wiggle, the spiral and the drop
     */
    public record Ride(List<Vec3d> points, List<Double> headings, List<Stretch> levels, int ending) {
        /**
         * The level the tube is in there or, between two, the one it goes to; null after the last.
         */
        public Stretch levelAt(double step) {
            for (Stretch level : this.levels) {
                if (step < level.end()) return level;
            }
            return null;
        }

        /**
         * How much of the air of that level there is, 0 to 1: none far from it, so its fog never comes or goes at once.
         */
        public float nearness(double step) {
            Stretch level = this.levelAt(step);
            return level == null ? 0 : (float) MathHelper.clamp(Math.min((step - level.start() + 25) / 15, (level.end() - step) / 8), 0, 1);
        }
    }

    private SlidePath() {}

    /**
     * Not where the tubes were before they went through the levels: worlds from then still have the old views there.
     */
    public static BlockPos tubeStart(SlideColor color) {
        return new BlockPos(-8000, 250, color.ordinal() * 600);
    }

    /**
     * The ride of a tube through these levels, in that order.
     */
    public static synchronized Ride ride(SlideColor color, List<String> levels) {
        return RIDES.computeIfAbsent(color + "/" + String.join(",", levels), key -> build(color, levels));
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

    private static Ride build(SlideColor color, List<String> levels) {
        Builder b = new Builder(Vec3d.ofBottomCenter(tubeStart(color)));
        b.straight(DARK_TICKS, 0.4, 0.1);

        for (int i = 0; i < (levels.isEmpty() ? LEAST_CHANGES : levels.size()); i++) {
            String level = levels.isEmpty() ? null : levels.get(i);
            boolean dive = i % 2 == 0;
            double drop = dive ? DIVE_DROP : SWERVE_DROP;
            if (level != null) {
                // A little more, so the box of the level is on whole blocks
                double eyes = SlideScene.plan(level).in(), bottom = Math.floor(b.at.y - drop - eyes);
                drop = b.at.y - eyes - bottom;
            }
            if (dive) b.dive(drop);
            else b.swerve(i % 4 == 1 ? 1 : -1, drop);
            if (level != null) b.level(level);
        }

        int ending = b.points.size();
        b.cruise(1);
        b.spiral(1);
        b.straight(DROP_TICKS, 0.9, 1.2);
        return new Ride(List.copyOf(b.points), List.copyOf(b.headings), List.copyOf(b.levels), ending);
    }

    // Walks the tube one tick at a time, easing the speed towards each stretch's own
    private static final class Builder {
        final List<Vec3d> points = new ArrayList<>();
        final List<Double> headings = new ArrayList<>();
        final List<Stretch> levels = new ArrayList<>();
        final double line;
        Vec3d at;
        double speed = 0.4;
        double heading = 0;

        Builder(Vec3d start) {
            this.at = start;
            this.line = start.z;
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
            // By length, not by time: slower, the tube must not turn any sharper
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

        // Down by drop: over the edge, a steep stretch and level again
        void dive(double drop) {
            for (double x = 0; x < DIVE_LENGTH; x += this.speed) {
                this.ease(0.65);
                this.step(this.speed, drop * (eased((x + this.speed) / DIVE_LENGTH) - eased(x / DIVE_LENGTH)), 0);
            }
        }

        // Sharply to one side, to the other and back to the line
        void swerve(int side, double drop) {
            for (double s = 0; s < SWERVE_LENGTH; s += this.speed) {
                this.ease(0.6);
                double a = -side * SWERVE_TURN * Math.sin(MathHelper.TAU * Math.min(1, (s + this.speed / 2) / SWERVE_LENGTH));
                this.step(Math.cos(a) * this.speed, drop * (eased((s + this.speed) / SWERVE_LENGTH) - eased(s / SWERVE_LENGTH)), Math.sin(a) * this.speed);
            }
        }

        // From 0 to 1 at an even pace, but for the first and the last third
        private static double eased(double t) {
            double ramp = 0.32, top = 1 / (1 - ramp);
            t = MathHelper.clamp(t, 0, 1);
            if (t > 0.5) return 1 - eased(1 - t);
            return t < ramp ? top * t * t / (2 * ramp) : top * (t - ramp / 2);
        }

        // Through a level: its box starts at the next whole block
        void level(String level) {
            SlideScene.Plan plan = SlideScene.plan(level);
            int x = (int) Math.ceil(this.at.x);
            double bottom = Math.rint(this.at.y - plan.in());
            BlockPos corner = new BlockPos(x, (int) bottom, (int) Math.floor(this.line) - plan.line());
            while (this.at.x < x) this.through(plan, x, bottom);
            int start = this.points.size();
            while (this.at.x < x + plan.length()) this.through(plan, x, bottom);
            this.levels.add(new Stretch(level, start, this.points.size(), corner));
        }

        private void through(SlideScene.Plan plan, int x, double bottom) {
            this.ease(0.6);
            this.step(this.speed, this.at.y - bottom - plan.eyes(this.at.x + this.speed - x), this.line - this.at.z);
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
