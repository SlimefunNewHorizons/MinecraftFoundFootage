package com.sp.entity.client.model;

import com.sp.entity.custom.PartygoerEntity;
import net.minecraft.client.util.math.MatrixStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The sculpted body of the partygoer: sound geometry, inside its texture, and cheap enough to draw a crowd of them.
 */
public class PartygoerMeshTest {
    private static final int MAX_FACES = 6200;
    private static final int MAX_FAR_FACES = 1300;

    @Test
    @DisplayName("Every vertex is a real number, its normal has length 1 and its texture coordinates are on the sheet")
    void verticesAreSound() {
        assertSound(PartygoerMesh.BONES);
        assertSound(PartygoerMesh.FAR);
    }

    private static void assertSound(Map<String, PartygoerMesh.Bone> bones) {
        for (Map.Entry<String, PartygoerMesh.Bone> bone : bones.entrySet()) {
            float[] d = bone.getValue().quads();
            assertTrue(d.length > 0 && d.length % (4 * 8) == 0, bone.getKey());
            for (int i = 0; i < d.length; i++) assertTrue(Float.isFinite(d[i]), bone.getKey() + " value " + i);
            for (int i = 0; i < d.length; i += 8) {
                assertTrue(d[i + 3] >= 0 && d[i + 3] <= 1 && d[i + 4] >= 0 && d[i + 4] <= 1, bone.getKey() + " uv at " + i);
                assertEquals(1, Math.sqrt(d[i + 5] * d[i + 5] + d[i + 6] * d[i + 6] + d[i + 7] * d[i + 7]), 0.01, bone.getKey() + " normal at " + i);
            }
        }
    }

    @Test
    @DisplayName("The whole body stays under the face budget")
    void staysUnderBudget() {
        int faces = drawnFaces(false);
        assertTrue(faces > MAX_FAR_FACES && faces <= MAX_FACES, "faces: " + faces);
    }

    @Test
    @DisplayName("Far from the camera it draws a much lighter body on the same skeleton")
    void isLightFromAfar() {
        int faces = drawnFaces(true);
        assertTrue(faces > 0 && faces <= MAX_FAR_FACES, "faces: " + faces);
        PartygoerMesh.FAR.forEach((name, bone) ->
                assertArrayEquals(PartygoerMesh.BONES.get(name).pivot(), bone.pivot(), 0.001F, name));
    }

    private static int drawnFaces(boolean far) {
        PartygoerModel model = new PartygoerModel(PartygoerModel.getTexturedModelData().createModel());
        model.far = far;
        int most = 0;
        // Holding the balloon and grabbing it draws a different right hand
        for (boolean grabbing : new boolean[]{false, true}) {
            model.applyPose(PartygoerPose.next(null, new PartygoerPose.Input(PartygoerPose.State.CHASE, PartygoerPose.NO_DOOR, grabbing, 0, 0, 0, 0, 0)));
            int[] corners = {0};
            model.emit(new MatrixStack(), (x, y, z, u, v, nx, ny, nz) -> corners[0]++);
            most = Math.max(most, corners[0] / 4);
        }
        return most;
    }

    @Test
    @DisplayName("No pose leaves the box the game tests against the view, or it would vanish while still on screen")
    void everyPoseStaysInsideTheVisibleBox() {
        PartygoerModel model = new PartygoerModel(PartygoerModel.getTexturedModelData().createModel());
        double[] most = {0, 0};
        for (PartygoerPose.State state : PartygoerPose.State.values()) {
            for (boolean grabbing : new boolean[]{false, true}) {
                PartygoerPose pose = null;
                for (int tick = 0; tick < 400; tick++) {
                    pose = PartygoerPose.next(pose, new PartygoerPose.Input(state, PartygoerPose.NO_DOOR, grabbing, tick, tick * 0.3F, 0.3F, 0, 0));
                    if (tick % 5 != 0) continue;
                    model.applyPose(pose);
                    model.emit(new MatrixStack(), (x, y, z, u, v, nx, ny, nz) -> {
                        most[0] = Math.max(most[0], Math.hypot(x, z));
                        // Entities are drawn from 1.501 blocks above their feet, y down
                        most[1] = Math.max(most[1], 1.501 - y);
                    });
                }
            }
        }
        assertTrue(most[0] <= PartygoerEntity.DRAWN_REACH, "reach: " + most[0]);
        assertTrue(most[1] <= PartygoerEntity.DRAWN_HEIGHT, "height: " + most[1]);
    }

    @Test
    @DisplayName("The skeleton has every bone the poses move, each side the mirror of the other, the feet on the floor")
    void skeletonMatchesThePoses() {
        assertDoesNotThrow(() -> new PartygoerModel(PartygoerModel.getTexturedModelData().createModel()));
        for (String limb : List.of("arm", "forearm", "hand", "leg", "shin", "foot")) {
            float[] right = PartygoerMesh.BONES.get("right_" + limb).pivot(), left = PartygoerMesh.BONES.get("left_" + limb).pivot();
            assertArrayEquals(new float[]{-right[0], right[1], right[2]}, left, 0.001F, limb);
        }
        // The right side is at -x, like in every vanilla model
        assertTrue(PartygoerMesh.BONES.get("right_arm").pivot()[0] < 0);

        float hip = PartygoerMesh.BONES.get("right_leg").pivot()[1], knee = PartygoerMesh.BONES.get("right_shin").pivot()[1],
                ankle = PartygoerMesh.BONES.get("right_foot").pivot()[1];
        assertEquals(24, hip + knee + ankle + reach("right_foot", 1, 1), 0.1F);
    }

    @Test
    @DisplayName("The jaw is hinged at the back of the head and reaches its front, so the smile opens")
    void jawHangsFromItsHinge() {
        assertTrue(PartygoerMesh.BONES.get("jaw").pivot()[2] > 1, "hinge at the back");
        float front = PartygoerMesh.BONES.get("jaw").pivot()[2] - reach("jaw", 2, -1);
        assertTrue(front < -2.5F, "front: " + front);
    }

    // How far a bone's mesh goes from its pivot along an axis (0 x, 1 y, 2 z) in a direction (1 or -1)
    private static float reach(String bone, int axis, int direction) {
        float[] d = PartygoerMesh.BONES.get(bone).quads();
        float far = -Float.MAX_VALUE;
        for (int i = 0; i < d.length; i += 8) far = Math.max(far, d[i + axis] * direction);
        return far;
    }
}
