package com.sp.world.fun;

import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Keeps partygoers out of each other. Their hitbox is much thinner than the body drawn around it, so the game would
 * let them overlap.
 */
public final class PartygoerSpacing {
    /**
     * How far apart they stand, center to center: about a block of air between two bodies.
     */
    public static final double DISTANCE = 2;
    // Speed added per tick to one in the very spot of another: less than its own pace, so it never stops a chase
    private static final double PUSH = 0.1;

    private PartygoerSpacing() {}

    /**
     * The speed to add this tick to one standing at {@code self}, away from {@code others}.
     *
     * @param id different for each one, so two in exactly the same spot part in different directions
     */
    public static Vec3d push(Vec3d self, List<Vec3d> others, int id) {
        Vec3d push = Vec3d.ZERO;
        for (Vec3d other : others) {
            Vec3d away = new Vec3d(self.x - other.x, 0, self.z - other.z);
            double distance = away.length();
            if (distance >= DISTANCE) continue;
            Vec3d direction = distance > 1e-4 ? away.multiply(1 / distance) : new Vec3d(Math.cos(id * 2.4), 0, Math.sin(id * 2.4));
            push = push.add(direction.multiply(PUSH * (1 - distance / DISTANCE)));
        }
        return push;
    }
}
