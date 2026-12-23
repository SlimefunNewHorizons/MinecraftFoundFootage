package com.sp.world.fun;

import net.minecraft.util.math.MathHelper;

/**
 * Turns the rider's look to the window at a stop of a FUN slide and back to where it was: what the stop added to the
 * look on the last frame comes off before the next is worked out, so the rider's own mouse still counts.
 */
public final class SlideLook {
    private float yaw;
    private float pitch;

    /**
     * How much to add to the rider's yaw this frame.
     */
    public float turnYaw(float current, SlideCamera.View view) {
        float last = this.yaw;
        this.yaw = view.lookWeight() * MathHelper.wrapDegrees(view.lookYaw() - (current - last));
        return this.yaw - last;
    }

    /**
     * How much to add to the rider's pitch this frame.
     */
    public float turnPitch(float current, SlideCamera.View view) {
        float last = this.pitch;
        this.pitch = view.lookWeight() * (view.lookPitch() - (current - last));
        return this.pitch - last;
    }

    /**
     * Off the slide: nothing left to take back.
     */
    public void reset() {
        this.yaw = 0;
        this.pitch = 0;
    }
}
