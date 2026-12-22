package com.sp.world.fun;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The rider's camera on the way down a FUN slide, worked out from the {@link SlidePath.Ride} alone (the same on
 * every client): it banks into the curves, bumps a little on the fast stretches, and at every stop turns to the
 * window to look at the view, letting go again before the slide moves on.
 */
public final class SlideCamera {
    // Degrees of roll per radian of turn per tick: the wiggles and the spiral bank about 9 degrees
    private static final float ROLL_PER_TURN = 100;
    private static final float MAX_ROLL = 12;
    private static final int ROLL_AVERAGE = 4;
    private static final float MAX_ROLL_CHANGE = 1.4F;
    // Ticks the look takes to turn to the window, and back
    private static final float LOOK_TICKS = 10;

    /**
     * @param roll      degrees around the view direction
     * @param bump      degrees of pitch, small bumps on the fast stretches
     * @param lookWeight how much the view is turned to the window, 0 to 1
     * @param lookYaw   Minecraft yaw towards the window
     * @param lookPitch Minecraft pitch towards the window (a little down)
     * @param stop      the stop being looked from, -1 if none
     */
    public record View(float roll, float bump, float lookWeight, float lookYaw, float lookPitch, int stop) {
        static final View NONE = new View(0, 0, 0, 0, 0, -1);
    }

    private SlideCamera() {}

    /**
     * The camera at {@code tubeStep} ticks into the tube (fractional, with the frame's tick delta).
     */
    public static View at(SlidePath.Ride ride, double tubeStep) {
        int size = ride.points().size();
        if (tubeStep < 0 || tubeStep >= size) return View.NONE;
        int i = (int) tubeStep;
        float[] rolls = rolls(ride);
        float roll = MathHelper.lerp((float) (tubeStep - i), rolls[i], rolls[Math.min(size - 1, i + 1)]);

        // Bumps when going fast
        Vec3d a = ride.points().get(i), b = ride.points().get(Math.min(size - 1, i + 1));
        double speed = Math.hypot(b.x - a.x, b.z - a.z);
        float bump = (float) (Math.sin(tubeStep * 1.7) * 1.5 * MathHelper.clamp((speed - 0.5) / 0.4, 0, 1));

        for (int k = 0; k < ride.stops().size(); k++) {
            SlidePath.Stop stop = ride.stops().get(k);
            if (tubeStep < stop.start() || tubeStep >= stop.end()) continue;
            double in = Math.min(tubeStep - stop.start(), stop.end() - tubeStep) / LOOK_TICKS;
            float weight = (float) smoothstep(Math.min(1, in));
            Vec3d side = stop.sideVector(ride);
            float yaw = (float) Math.toDegrees(Math.atan2(-side.x, side.z));
            return new View(roll, 0, weight, yaw, 5, k);
        }
        return new View(roll, bump, 0, 0, 0, -1);
    }

    private static final Map<SlidePath.Ride, float[]> ROLLS = Collections.synchronizedMap(new IdentityHashMap<>());

    // The roll at every tick of a ride: how fast the heading turns, averaged over a few ticks, then limited to
    // MAX_ROLL_CHANGE a tick so it never jerks from one side to the other (rides are cached, so is this)
    private static float[] rolls(SlidePath.Ride ride) {
        return ROLLS.computeIfAbsent(ride, r -> {
            int size = r.points().size();
            float[] out = new float[size];
            float last = 0;
            for (int i = 0; i < size; i++) {
                double turn = 0;
                int n = 0;
                for (int j = i - ROLL_AVERAGE; j <= i + ROLL_AVERAGE; j++) {
                    if (j < 0 || j + 1 >= size) continue;
                    turn += MathHelper.wrapDegrees(Math.toDegrees(r.headings().get(j + 1) - r.headings().get(j))) * MathHelper.RADIANS_PER_DEGREE;
                    n++;
                }
                float target = MathHelper.clamp((float) (n == 0 ? 0 : turn / n) * ROLL_PER_TURN, -MAX_ROLL, MAX_ROLL);
                last += MathHelper.clamp(target - last, -MAX_ROLL_CHANGE, MAX_ROLL_CHANGE);
                out[i] = last;
            }
            return out;
        });
    }

    private static double smoothstep(double x) {
        return x * x * (3 - 2 * x);
    }
}
