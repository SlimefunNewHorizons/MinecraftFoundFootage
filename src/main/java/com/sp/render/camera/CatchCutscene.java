package com.sp.render.camera;

import com.sp.world.fun.CatchPose;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * What the victim sees when a partygoer catches them, in three short shots:
 * <ol>
 *     <li>Through their own eyes, depending on where it came from: its smile filling the view (front), the head
 *     snapping round to it (back), yanked to one side (left or right), and looking up at it bending down when they
 *     were crouching.</li>
 *     <li>From the side, both of them, the partygoer holding on.</li>
 *     <li>Its smile, close and from below.</li>
 * </ol>
 * Real time, ticked every frame by the {@link CutsceneManager}, like the other cutscenes.
 */
public class CatchCutscene {
    public static final long DURATION_MS = 2500;

    private long startTime = -1;
    private int entityId;
    private CatchPose pose;
    private ItemEntity camera;
    private Vec3d feet;
    private float startYaw;

    public void play(MinecraftClient client, int entityId, CatchPose pose) {
        if (client.player == null || client.world == null) return;
        this.entityId = entityId;
        this.pose = pose;
        this.feet = client.player.getPos();
        this.startYaw = client.player.getYaw();
        this.camera = new ItemEntity(client.world, this.feet.x, this.feet.y, this.feet.z, ItemStack.EMPTY);
        this.startTime = System.currentTimeMillis();
    }

    public boolean isPlaying() {
        return this.startTime >= 0;
    }

    /**
     * @return true while the cutscene owns the camera.
     */
    public boolean tick(MinecraftClient client, CutsceneManager manager) {
        if (!this.isPlaying()) return false;
        float progress = (System.currentTimeMillis() - this.startTime) / (float) DURATION_MS;
        Entity partygoer = client.world == null ? null : client.world.getEntityById(this.entityId);
        if (progress >= 1 || client.player == null || partygoer == null) {
            this.stop(client, manager);
            return false;
        }

        client.player.setPosition(this.feet);
        client.player.setVelocity(Vec3d.ZERO);
        double eye = this.pose.crouching() ? 1.27 : client.player.getStandingEyeHeight();
        Vec3d victimEye = this.feet.add(0, eye, 0);
        // The partygoer is 2.5 blocks tall; crouching it bends down to the player's height
        Vec3d face = partygoer.getPos().add(0, this.pose.crouching() ? 1.25 : 2.15, 0);

        Vec3d position;
        Vec3d lookAt;
        float roll = 0;
        if (progress < 0.45F) {
            float t = progress / 0.45F;
            position = victimEye;
            lookAt = face;
            float lookYaw = yawTowards(victimEye, face);
            float yaw = switch (this.pose.side()) {
                // The head snaps round
                case BACK -> lerpAngle(easeOut(Math.min(1, t / 0.3F)), this.startYaw, lookYaw);
                case LEFT, RIGHT -> lerpAngle(easeOut(Math.min(1, t / 0.4F)), this.startYaw, lookYaw);
                case FRONT -> lookYaw;
            };
            if (this.pose.side() == CatchPose.Side.FRONT) {
                // The smile fills the view
                position = victimEye.lerp(face, 0.55 * easeOut(t));
            }
            if (this.pose.side() == CatchPose.Side.LEFT || this.pose.side() == CatchPose.Side.RIGHT) {
                roll = (this.pose.side() == CatchPose.Side.LEFT ? 18 : -18) * (1 - t * 0.5F);
            }
            roll += MathHelper.sin(t * 60) * 2 * (1 - t);
            this.place(client, position, yaw, pitchTowards(position, lookAt));
        } else if (progress < 0.75F) {
            // From the side, both of them
            Vec3d middle = victimEye.add(face).multiply(0.5);
            Vec3d across = face.subtract(victimEye).multiply(1, 0, 1);
            Vec3d side = across.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : new Vec3d(-across.z, 0, across.x).normalize();
            position = middle.add(side.multiply(3)).add(0, 0.6, 0);
            this.place(client, position, yawTowards(position, middle), pitchTowards(position, middle));
        } else {
            // Its smile, close and from below
            Vec3d out = victimEye.subtract(face).multiply(1, 0, 1);
            out = out.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : out.normalize();
            position = face.add(out.multiply(0.8)).add(0, -0.5, 0);
            this.place(client, position, yawTowards(position, face), pitchTowards(position, face));
        }

        client.options.hudHidden = true;
        manager.isPlaying = true;
        manager.cameraRotZ = roll;
        return true;
    }

    private void place(MinecraftClient client, Vec3d position, float yaw, float pitch) {
        this.camera.refreshPositionAndAngles(position.x, position.y, position.z, yaw, pitch);
        client.cameraEntity = this.camera;
    }

    private void stop(MinecraftClient client, CutsceneManager manager) {
        if (this.camera != null) {
            this.camera.remove(Entity.RemovalReason.DISCARDED);
            this.camera = null;
        }
        if (client.player != null && client.cameraEntity == this.camera) {
            client.cameraEntity = client.player;
        }
        client.options.hudHidden = false;
        manager.isPlaying = false;
        manager.cameraRotZ = 0;
        this.startTime = -1;
    }

    private static float yawTowards(Vec3d from, Vec3d to) {
        return (float) (MathHelper.atan2(to.z - from.z, to.x - from.x) * MathHelper.DEGREES_PER_RADIAN) - 90.0F;
    }

    private static float pitchTowards(Vec3d from, Vec3d to) {
        double horizontal = Math.sqrt((to.x - from.x) * (to.x - from.x) + (to.z - from.z) * (to.z - from.z));
        return (float) -(MathHelper.atan2(to.y - from.y, horizontal) * MathHelper.DEGREES_PER_RADIAN);
    }

    private static float lerpAngle(float t, float from, float to) {
        return from + MathHelper.wrapDegrees(to - from) * t;
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }
}
