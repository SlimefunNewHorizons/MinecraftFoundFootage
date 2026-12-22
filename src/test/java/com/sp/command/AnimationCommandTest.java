package com.sp.command;

import com.sp.world.fun.CatchPose;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * /animation fun_catch puts the partygoer on the side the catch animation is played for.
 */
public class AnimationCommandTest {
    @Test
    @DisplayName("The preview partygoer stands where a real catch from that side would be classified")
    void partygoerOnTheAskedSide() {
        for (float yaw : new float[]{0, 45, 90, 180, -90, 237}) {
            for (CatchPose.Side side : CatchPose.Side.values()) {
                Vec3d at = AnimationCommand.sideOffset(yaw, side).multiply(1.2);
                assertEquals(side, CatchPose.classify(yaw, Vec3d.ZERO, at, false).side(), "yaw " + yaw);
            }
        }
    }
}
