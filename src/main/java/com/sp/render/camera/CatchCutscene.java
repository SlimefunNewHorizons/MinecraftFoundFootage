package com.sp.render.camera;

import com.sp.world.fun.CatchPose;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * What the victim sees when a partygoer catches them, all through their own eyes and in one movement: the head snaps
 * round to it (yanked, if it came from a side), it lifts them struggling to its smile, and the open mouth comes over
 * them.
 * <p>
 * Real time, ticked every frame by the {@link CutsceneManager}, like the other cutscenes. The camera stays the
 * player's own, only moved (see CameraMixin), so there is none to give back when it ends.
 */
public class CatchCutscene {
    public static final long DURATION_MS = 2500;
    /**
     * Where the upper teeth of a grabbing partygoer are, in blocks from its feet.
     */
    public static final double MOUTH_FORWARD = 0.48, MOUTH_HEIGHT = 2.32;

    /**
     * Where the camera is at one moment, in degrees.
     */
    public record View(Vec3d position, float yaw, float pitch, float roll) {}

    private long startTime = -1;
    private int entityId;
    private CatchPose pose;
    private Vec3d feet;
    private float startYaw, startPitch;
    @Nullable
    private View view;

    public void play(MinecraftClient client, int entityId, CatchPose pose) {
        if (client.player == null || client.world == null) return;
        this.entityId = entityId;
        this.pose = pose;
        this.feet = client.player.getPos();
        this.startYaw = client.player.getYaw();
        this.startPitch = client.player.getPitch();
        this.startTime = System.currentTimeMillis();
    }

    public boolean isPlaying() {
        return this.startTime >= 0;
    }

    /**
     * Where the camera is now, or null when it is nobody's business but the player's.
     */
    @Nullable
    public View view() {
        return this.view;
    }

    /**
     * @return true while the cutscene owns the camera.
     */
    public boolean tick(MinecraftClient client, CutsceneManager manager) {
        if (!this.isPlaying()) return false;
        float progress = (System.currentTimeMillis() - this.startTime) / (float) DURATION_MS;
        Entity partygoer = client.world == null ? null : client.world.getEntityById(this.entityId);
        // Moved away by the server: dead already, and holding them here would drag them back out of the lobby
        if (progress >= 1 || partygoer == null || client.player == null || !client.player.getPos().isInRange(this.feet, 1)) {
            this.startTime = -1;
            this.view = null;
            client.options.hudHidden = false;
            manager.isPlaying = false;
            manager.cameraRotZ = 0;
            return false;
        }

        client.player.setPosition(this.feet);
        client.player.setVelocity(Vec3d.ZERO);
        Vec3d eye = this.feet.add(0, this.pose.crouching() ? 1.27 : client.player.getStandingEyeHeight(), 0);
        this.view = view(progress, this.pose.side(), eye, this.startYaw, this.startPitch, partygoer.getLerpedPos(client.getTickDelta()));

        client.options.hudHidden = true;
        manager.isPlaying = true;
        manager.cameraRotZ = this.view.roll();
        return true;
    }

    static Vec3d mouth(Vec3d victim, Vec3d partygoer) {
        return partygoer.add(towards(partygoer, victim).multiply(MOUTH_FORWARD)).add(0, MOUTH_HEIGHT, 0);
    }

    static View view(float progress, CatchPose.Side side, Vec3d eye, float startYaw, float startPitch, Vec3d partygoer) {
        float turn = easeOut(MathHelper.clamp(progress / 0.2F, 0, 1));
        float lift = smooth(MathHelper.clamp((progress - 0.12F) / 0.55F, 0, 1));
        float bite = smooth(MathHelper.clamp((progress - 0.8F) / 0.2F, 0, 1));

        Vec3d mouth = mouth(eye, partygoer);
        Vec3d back = towards(partygoer, eye);
        Vec3d held = mouth.add(back.multiply(0.5)).add(0, -0.12, 0);
        Vec3d position = eye.lerp(held, lift).lerp(mouth.add(back.multiply(0.25)), bite);

        Vec3d look = mouth.subtract(position);
        float yaw = (float) (MathHelper.atan2(look.z, look.x) * MathHelper.DEGREES_PER_RADIAN) - 90;
        float pitch = (float) -(MathHelper.atan2(look.y, look.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
        float yank = side == CatchPose.Side.LEFT ? 18 : side == CatchPose.Side.RIGHT ? -18 : 0;
        float struggle = 3 * MathHelper.sin(progress * 55) * MathHelper.sin(MathHelper.PI * progress);
        return new View(position, startYaw + MathHelper.wrapDegrees(yaw - startYaw) * turn, MathHelper.lerp(turn, startPitch, pitch),
                yank * MathHelper.sin(MathHelper.PI * Math.min(1, progress / 0.5F)) + struggle);
    }

    // One block from the first to the second, level
    private static Vec3d towards(Vec3d from, Vec3d to) {
        Vec3d way = to.subtract(from).multiply(1, 0, 1);
        return way.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : way.normalize();
    }

    private static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
