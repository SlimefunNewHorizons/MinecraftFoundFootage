package com.sp.entity.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A movement of the partygoer, from the Bedrock animation file that {@code tools/textures/partygoer_texture.py --motion}
 * makes out of {@code tools/models/partygoer_motion.sculta}.
 * <p>
 * Its joints are a row of numbers, {@link #VALUES} for each bone in the order of {@link PartygoerMesh#BONES}: pitch, yaw
 * and roll in radians, then the way it moves in model pixels, y down.
 */
final class PartygoerClip {
    static final int VALUES = 6;
    private static final List<String> BONES = List.copyOf(PartygoerMesh.BONES.keySet());

    static final PartygoerClip STAND;
    /**
     * These two play by the way covered, a block for each second, so the feet stay where they step.
     */
    static final PartygoerClip WALK, RUN;
    /**
     * Under a door, by the blocks along {@link com.sp.world.fun.DoorPass}.
     */
    static final PartygoerClip DUCK;
    static final PartygoerClip GRAB;

    static {
        JsonObject clips = PartygoerMesh.read("partygoer.animation.json").getAsJsonObject("animations");
        STAND = new PartygoerClip(clips.getAsJsonObject("stand"));
        WALK = new PartygoerClip(clips.getAsJsonObject("walk"));
        RUN = new PartygoerClip(clips.getAsJsonObject("run"));
        DUCK = new PartygoerClip(clips.getAsJsonObject("duck"));
        GRAB = new PartygoerClip(clips.getAsJsonObject("grab"));
    }

    // The keys of a bone's angles or of its moves, and where they go in the row of joints
    private record Channel(int at, float[] times, float[][] values) {}

    private final float length;
    private final List<Channel> channels = new ArrayList<>();

    private PartygoerClip(JsonObject clip) {
        this.length = clip.has("animation_length") ? clip.get("animation_length").getAsFloat() : 0;
        for (Map.Entry<String, JsonElement> bone : clip.getAsJsonObject("bones").entrySet()) {
            JsonObject keys = bone.getValue().getAsJsonObject();
            float degree = MathHelper.RADIANS_PER_DEGREE;
            if (keys.has("rotation")) this.add(joint(bone.getKey()), keys.getAsJsonObject("rotation"), degree, degree);
            // The file has y up
            if (keys.has("position")) this.add(joint(bone.getKey()) + 3, keys.getAsJsonObject("position"), 1, -1);
        }
    }

    private void add(int at, JsonObject keys, float scale, float scaleY) {
        float[] times = new float[keys.size()];
        float[][] values = new float[keys.size()][];
        int i = 0;
        for (Map.Entry<String, JsonElement> key : keys.entrySet()) {
            JsonArray value = key.getValue().getAsJsonArray();
            times[i] = Float.parseFloat(key.getKey());
            values[i++] = new float[]{value.get(0).getAsFloat() * scale, value.get(1).getAsFloat() * scaleY, value.get(2).getAsFloat() * scale};
        }
        this.channels.add(new Channel(at, times, values));
    }

    /**
     * Where the numbers of a bone start in a row of joints.
     */
    static int joint(String bone) {
        int index = BONES.indexOf(bone);
        if (index < 0) throw new IllegalArgumentException("The partygoer has no bone " + bone);
        return index * VALUES;
    }

    /**
     * A new row with the joints at a moment of the clip, which starts over when it ends.
     */
    float[] at(float time) {
        float[] joints = new float[BONES.size() * VALUES];
        float t = this.length > 0 ? MathHelper.floorMod(time, this.length) : 0;
        for (Channel channel : this.channels) {
            float[] times = channel.times();
            int next = 0;
            while (next < times.length - 1 && times[next] < t) next++;
            int last = Math.max(0, next - 1);
            float part = next == last ? 0 : (t - times[last]) / (times[next] - times[last]);
            for (int i = 0; i < 3; i++) {
                joints[channel.at() + i] = MathHelper.lerp(part, channel.values()[last][i], channel.values()[next][i]);
            }
        }
        return joints;
    }
}
