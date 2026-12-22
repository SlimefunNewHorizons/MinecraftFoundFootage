package com.sp.world.fun;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Which catch animation plays when a partygoer gets a player: the side it came from, as the player saw it, and
 * whether the player was crouching.
 */
public record CatchPose(Side side, boolean crouching) {
    public enum Side { FRONT, BACK, LEFT, RIGHT }

    /**
     * @param playerYaw Minecraft yaw in degrees: 0 looks at +Z, and facing +Z your right is -X.
     */
    public static CatchPose classify(float playerYaw, Vec3d playerPos, Vec3d entityPos, boolean crouching) {
        float yaw = playerYaw * MathHelper.RADIANS_PER_DEGREE;
        double dx = entityPos.x - playerPos.x;
        double dz = entityPos.z - playerPos.z;
        double forward = dx * -MathHelper.sin(yaw) + dz * MathHelper.cos(yaw);
        double right = dx * -MathHelper.cos(yaw) + dz * -MathHelper.sin(yaw);
        Side side;
        if (Math.abs(forward) >= Math.abs(right)) {
            side = forward >= 0 ? Side.FRONT : Side.BACK;
        } else {
            side = right > 0 ? Side.RIGHT : Side.LEFT;
        }
        return new CatchPose(side, crouching);
    }
}
