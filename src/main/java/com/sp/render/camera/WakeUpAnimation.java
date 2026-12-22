package com.sp.render.camera;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * The player getting up from the floor after a level change left them lying there. Starts from the same lying
 * pose as the end of the Level 0 cutscene and rises to eye height. Driven by real time like the rest of the
 * {@link CutsceneManager}, which ticks it every frame.
 */
public class WakeUpAnimation {
    public static final long DURATION_MS = 2500;

    public record Pose(double height, float pitch, float roll) {}

    private boolean pending;
    private long startTime = -1;
    private ItemEntity camera;
    private Vec3d feet;
    private float yaw;
    private float endPitch;

    /**
     * Plays as soon as the black screen of the level change is gone.
     */
    public void request() {
        this.pending = true;
    }

    /**
     * Plays right away (the end of the Level 0 cutscene, already on the floor).
     */
    public void start(MinecraftClient client) {
        this.pending = false;
        this.feet = client.player.getPos();
        this.yaw = client.player.getYaw();
        this.endPitch = client.player.getPitch();
        this.camera = new ItemEntity(client.world, this.feet.x, this.feet.y, this.feet.z, ItemStack.EMPTY);
        this.startTime = System.currentTimeMillis();
    }

    public boolean isPlaying() {
        return this.startTime >= 0;
    }

    /**
     * @return true while the animation owns the camera.
     */
    public boolean tick(MinecraftClient client, CutsceneManager manager) {
        if (client.player == null || client.world == null) {
            this.stop(client);
            return false;
        }
        if (this.pending && !manager.blackScreen.isBlackScreen) {
            this.start(client);
        }
        if (!this.isPlaying()) {
            return false;
        }

        float progress = (System.currentTimeMillis() - this.startTime) / (float) DURATION_MS;
        if (progress >= 1) {
            this.stop(client);
            manager.isPlaying = false;
            manager.cameraRotZ = 0;
            return false;
        }

        Pose pose = pose(progress, client.player.getStandingEyeHeight(), this.endPitch);
        // Up on your feet only at the end: the body stays where it fell
        client.player.setPosition(this.feet);
        client.player.setVelocity(0, client.player.getVelocity().y, 0);
        this.camera.refreshPositionAndAngles(this.feet.x, this.feet.y + pose.height(), this.feet.z, this.yaw, pose.pitch());
        client.cameraEntity = this.camera;
        client.options.hudHidden = true;
        manager.isPlaying = true;
        manager.cameraRotZ = pose.roll();
        return true;
    }

    private void stop(MinecraftClient client) {
        if (this.camera != null) {
            this.camera.remove(Entity.RemovalReason.DISCARDED);
            this.camera = null;
        }
        if (this.startTime >= 0 && client.player != null) {
            client.cameraEntity = client.player;
            client.options.hudHidden = false;
        }
        this.startTime = -1;
    }

    /**
     * Where the camera is at {@code progress} (0 to 1): height above the feet, pitch and roll.
     */
    public static Pose pose(float progress, float eyeHeight, float endPitch) {
        float t = MathHelper.clamp(progress, 0, 1);
        float eased = 1 - (1 - t) * (1 - t) * (1 - t);
        // A little wobble while getting up, gone by the end
        float sway = 3 * MathHelper.sin(t * MathHelper.PI * 3) * (1 - t);
        double height = MathHelper.lerp(eased, 0.25, eyeHeight);
        float pitch = MathHelper.lerp(eased, 83, endPitch);
        float roll = MathHelper.lerp(eased, 100, 0) + sway;
        return new Pose(height, pitch, roll);
    }
}
