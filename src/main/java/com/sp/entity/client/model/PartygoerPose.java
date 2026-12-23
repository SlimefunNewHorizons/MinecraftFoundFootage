package com.sp.entity.client.model;

import com.sp.world.fun.DoorPass;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The pose of the partygoer for one frame: its clips ({@link PartygoerClip}) mixed by what it is doing, plus what no
 * clip can know: where it looks, the jerks of its head, its jaw and its balloon in the wind.
 * <p>
 * It is worked out from the previous pose, so a change of state goes over in a few ticks, except freezing: a frozen
 * partygoer keeps the exact pose it had, like in the statues game.
 *
 * @param joints    the angles and moves of every bone, as {@link PartygoerClip} lays them out. Those of the head and
 *                  the balloon are in the world, whatever the body does
 * @param gait      from 0, standing, to 1, on the move
 * @param lean      radians the balloon trails behind, and how fast that changes
 * @param from      the joints it had at {@code changed}, while it still goes from them to what it does now
 */
public record PartygoerPose(Input in, float[] joints, float gait, float lean, float leanSpeed, @Nullable float[] from, float changed) {
    public enum State { LOBBY, FROZEN, CHASE }

    /**
     * {@link Input#door} away from any door.
     */
    public static final float NO_DOOR = DoorPass.SLOW;

    /**
     * @param door         how far it is through a door, as {@link DoorPass#along} counts it: from 0 on it bends down
     * @param limbAngle    blocks it has walked (see PartygoerEntity#updateLimbs)
     * @param limbDistance blocks it walks per tick
     * @param headYaw      degrees, as vanilla gives them
     * @param headPitch    degrees, as vanilla gives them
     */
    public record Input(State state, float door, boolean grabbing, float age, float limbAngle, float limbDistance,
                        float headYaw, float headPitch) {
        boolean ducking() {
            return this.door >= 0;
        }
    }

    // Ticks to go from one state to another
    private static final float CHANGE_TICKS = 6.0F;
    // Without a pose for this many ticks (frozen, out of sight), what it did before is no longer what it does now
    private static final float MISSED_TICKS = 2.0F;
    // Radians the jaw drops when wide open
    private static final float JAW_OPEN = 0.55F;
    private static final int HEAD = PartygoerClip.joint("head"), JAW = PartygoerClip.joint("jaw"), BALLOONS = PartygoerClip.joint("balloons");

    public static PartygoerPose next(@Nullable PartygoerPose previous, Input in) {
        if (in.state() == State.FROZEN) {
            // One that was never seen moving just stands
            return previous != null ? previous : new PartygoerPose(in, PartygoerClip.STAND.at(0), 0, 0, 0, null, in.age());
        }
        float ticks = previous == null ? 0 : Math.max(0, in.age() - previous.in.age());

        float gait = Math.min(1, in.limbDistance() / (in.state() == State.CHASE ? 0.15F : 0.05F));
        // The balloon is dragged through the air on its string and swings before it settles. A door is too low for it
        float lean = in.ducking() ? 1.1F : Math.min(1, 2.3F * in.limbDistance()), leanSpeed = 0;
        if (previous != null) {
            gait = MathHelper.lerp(1 - (float) Math.exp(-ticks / 3), previous.gait, gait);
            float wanted = lean;
            lean = previous.lean;
            leanSpeed = previous.leanSpeed;
            for (float left = Math.min(ticks, MISSED_TICKS); left > 0; left -= 0.5F) {
                float step = Math.min(left, 0.5F);
                leanSpeed += ((wanted - lean) * 0.04F - leanSpeed * 0.18F) * step;
                lean += leanSpeed * step;
            }
        }
        float[] joints = joints(in, gait, lean);

        float[] from = previous == null ? null : previous.from;
        float changed = previous == null ? in.age() : previous.changed;
        if (previous != null && (ticks > MISSED_TICKS || in.state() != previous.in.state()
                || in.ducking() != previous.in.ducking() || in.grabbing() != previous.in.grabbing())) {
            from = previous.joints;
            changed = in.age();
        }
        float part = Math.max(0, (in.age() - changed) / CHANGE_TICKS);
        if (part >= 1) from = null;
        if (from != null) mix(joints, from, 1 - part * part * (3 - 2 * part));
        return new PartygoerPose(in, joints, gait, lean, leanSpeed, from, changed);
    }

    private static float[] joints(Input in, float gait, float lean) {
        float age = in.age();
        boolean chase = in.state() == State.CHASE;
        float[] joints;
        if (in.grabbing()) {
            joints = PartygoerClip.GRAB.at(0);
        } else if (in.ducking()) {
            joints = PartygoerClip.DUCK.at(Math.min(in.door(), DoorPass.LENGTH - 0.01F));
        } else {
            joints = PartygoerClip.STAND.at(age / 20);
            mix(joints, (chase ? PartygoerClip.RUN : PartygoerClip.WALK).at(in.limbAngle()), gait);
        }
        // The head tilts slowly, and too far, in the lobby. After someone it jerks to a new angle every 6 ticks
        int jerk = MathHelper.floor(age / 6);
        joints[HEAD] = in.headPitch() * MathHelper.RADIANS_PER_DEGREE + (chase ? 0.12F * noise(jerk + 17) : 0);
        joints[HEAD + 1] = in.headYaw() * MathHelper.RADIANS_PER_DEGREE;
        joints[HEAD + 2] = chase ? 0.25F * noise(jerk) : 0.3F * MathHelper.sin(age * 0.035F);
        // The smile is one shut line until it runs after someone: then it opens on the teeth
        joints[JAW] = JAW_OPEN * (in.grabbing() ? 1 : chase ? 0.6F : 0);
        joints[BALLOONS] = -lean;
        // Trailing, it keeps to its side: the string would go through the arm
        joints[BALLOONS + 2] = 0.1F * MathHelper.sin(age * 0.05F) - 0.25F * Math.max(0, lean);
        return joints;
    }

    /**
     * An angle of a bone in radians: 0 its pitch, 1 its yaw, 2 its roll.
     */
    public float angle(String bone, int axis) {
        return this.joints[PartygoerClip.joint(bone) + axis];
    }

    // A fixed pseudo random number in [-1, 1] for each step
    private static float noise(int step) {
        int h = step * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 32767.5F - 1.0F;
    }

    private static void mix(float[] joints, float[] others, float part) {
        for (int i = 0; i < joints.length; i++) joints[i] = MathHelper.lerp(part, joints[i], others[i]);
    }
}
