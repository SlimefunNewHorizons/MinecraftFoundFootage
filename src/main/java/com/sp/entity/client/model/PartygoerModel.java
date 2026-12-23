package com.sp.entity.client.model;

import com.sp.entity.custom.PartygoerEntity;
import com.sp.world.fun.DoorPass;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The partygoer: a heavy figure over two and a half blocks tall, made of sculpted meshes ({@link PartygoerMesh})
 * instead of boxes. A smooth head with no nose, two slits for eyes and a hanging face over a wide smile that really
 * opens, full of teeth, sits on a neck as thick as itself, in rolls of skin; wide sloping shoulders, a soft chest that
 * hangs over the belly in an arch; long heavy arms with a row of pits down the forearms and bristles in the palms, the
 * right hand closed round the string of a red balloon; thick legs on heavy feet.
 * <p>
 * The {@link ModelPart}s are only the skeleton (no cubes): they carry the pivots and take the joints of
 * {@link PartygoerPose}, and every bone draws its mesh with them.
 */
public class PartygoerModel extends EntityModel<PartygoerEntity> {
    // The neck leans forward by this much
    private static final float NECK_LEAN = 0.12F;

    /**
     * Receives the faces of the model, already moved by the bones: four calls per face, the last two the same for a
     * triangle.
     */
    public interface QuadSink {
        void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz);
    }

    // A bone of the skeleton and the mesh it carries, whole and light
    private record Bone(ModelPart part, float[] quads, float[] farQuads, List<Bone> children) {}

    private final ModelPart root;
    private final ModelPart waist;
    private final ModelPart torso;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart openHead;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart rightFist;
    private final ModelPart rightHand;
    private final ModelPart balloons;
    // In the order of the joints
    private final List<ModelPart> parts = new ArrayList<>();
    private final List<Bone> skeleton = new ArrayList<>();
    /**
     * Draw the light body, for a partygoer far from the camera.
     */
    public boolean far;
    /**
     * Draw from the graphics card with this layer, instead of through the vertices handed to {@link #render}: far
     * cheaper, but only for shaders that turn the normals too. Null to use the vertices.
     */
    @Nullable
    public RenderLayer direct;
    private final BoneBuffers buffers = new BoneBuffers();

    public PartygoerModel(ModelPart root) {
        super(RenderLayer::getEntityCutoutNoCull);
        this.root = root;
        this.waist = root.getChild("waist");
        this.torso = this.waist.getChild("torso");
        this.neck = this.torso.getChild("neck");
        this.head = this.neck.getChild("head");
        this.openHead = this.neck.getChild("open_head");
        this.jaw = this.openHead.getChild("jaw");
        this.rightArm = this.torso.getChild("right_arm");
        this.rightForearm = this.rightArm.getChild("right_forearm");
        this.rightFist = this.rightForearm.getChild("right_fist");
        this.rightHand = this.rightForearm.getChild("right_hand");
        this.balloons = this.rightFist.getChild("balloons");

        Map<String, Bone> bones = new HashMap<>();
        PartygoerMesh.BONES.forEach((name, mesh) -> {
            Bone parent = bones.get(mesh.parent());
            Bone bone = new Bone((parent == null ? root : parent.part()).getChild(name), mesh.quads(),
                    // The light body leaves out what is too thin to see from afar
                    PartygoerMesh.FAR.containsKey(name) ? PartygoerMesh.FAR.get(name).quads() : new float[0], new ArrayList<>());
            (parent == null ? this.skeleton : parent.children()).add(bone);
            bones.put(name, bone);
            this.parts.add(bone.part());
        });
    }

    /**
     * The skeleton: only pivots, no cubes. They come with the shapes in {@link PartygoerMesh}.
     */
    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        Map<String, ModelPartData> parts = new HashMap<>();
        PartygoerMesh.BONES.forEach((name, bone) -> {
            ModelPartData parent = bone.parent() == null ? modelData.getRoot() : parts.get(bone.parent());
            float[] pivot = bone.pivot();
            parts.put(name, parent.addChild(name, ModelPartBuilder.create(),
                    ModelTransform.of(pivot[0], pivot[1], pivot[2], name.equals("neck") ? NECK_LEAN : 0, 0, 0)));
        });
        // The size only matters to cubes
        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(PartygoerEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        PartygoerPose.State state = entity.getMode() == PartygoerEntity.Mode.LOBBY ? PartygoerPose.State.LOBBY
                : entity.isFrozen() ? PartygoerPose.State.FROZEN : PartygoerPose.State.CHASE;
        DoorPass pass = entity.getDoorPass();
        float door = pass == null ? PartygoerPose.NO_DOOR : pass.along(entity.getLerpedPos(animationProgress - entity.age));
        PartygoerPose pose = PartygoerPose.next(entity.clientPose, new PartygoerPose.Input(state, door,
                entity.isGrabbing(), animationProgress, limbAngle, limbDistance, headYaw, headPitch));
        entity.clientPose = pose;
        this.applyPose(pose);
    }

    /**
     * Puts the bones in {@code pose}. Public so the model viewer export can show every pose without an entity.
     */
    public void applyPose(PartygoerPose pose) {
        float[] joints = pose.joints();
        for (int i = 0; i < this.parts.size(); i++) {
            ModelPart part = this.parts.get(i);
            int at = i * PartygoerClip.VALUES;
            part.resetTransform();
            part.pitch += joints[at];
            part.yaw += joints[at + 1];
            part.roll += joints[at + 2];
            part.pivotX += joints[at + 3];
            part.pivotY += joints[at + 4];
            part.pivotZ += joints[at + 5];
        }
        // It keeps its eyes on you whatever its body does, and the balloon floats up
        turnInWorld(this.head, this.waist, this.torso, this.neck);
        turnInWorld(this.balloons, this.waist, this.torso, this.rightArm, this.rightForearm, this.rightFist);

        // The shut smile is a face of its own: another one, all teeth, takes its place when the jaw drops
        boolean open = this.jaw.pitch > 0.01F;
        this.openHead.copyTransform(this.head);
        this.openHead.visible = open;
        this.head.visible = !open;

        // It lets go of the balloon to grab with both hands
        boolean grabbing = pose.in().grabbing();
        this.rightFist.visible = !grabbing;
        this.rightHand.visible = grabbing;
    }

    // Takes the angles of a part as they should look from outside and undoes the turns of what it hangs from
    private static void turnInWorld(ModelPart part, ModelPart... parents) {
        // A matrix: Quaternionf.getEulerAnglesZYX gives wrong angles in the JOML the game comes with
        Matrix3f turn = new Matrix3f();
        for (ModelPart parent : parents) turn.rotateZYX(parent.roll, parent.yaw, parent.pitch);
        Vector3f angles = turn.transpose().rotateZYX(part.roll, part.yaw, part.pitch).getEulerAnglesZYX(new Vector3f());
        part.setAngles(angles.x, angles.y, angles.z);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
        if (this.direct != null) {
            this.direct.startDrawing();
            this.buffers.look(light, overlay, red, green, blue, alpha);
            this.forEachBone(matrices, (quads, entry) -> this.buffers.draw(quads, entry.getPositionMatrix()));
            VertexBuffer.unbind();
            this.direct.endDrawing();
            return;
        }
        this.emit(matrices, (x, y, z, u, v, nx, ny, nz) ->
                vertices.vertex(x, y, z, red, green, blue, alpha, u, v, overlay, light, nx, ny, nz));
    }

    /**
     * Every face of the model in its current pose, in the space of {@code matrices} (blocks).
     */
    public void emit(MatrixStack matrices, QuadSink sink) {
        Vector4f p = new Vector4f();
        Vector3f n = new Vector3f();
        this.forEachBone(matrices, (data, entry) -> {
            for (int i = 0; i < data.length; i += 8) {
                entry.getPositionMatrix().transform(p.set(data[i] / 16.0F, data[i + 1] / 16.0F, data[i + 2] / 16.0F, 1.0F));
                entry.getNormalMatrix().transform(n.set(data[i + 5], data[i + 6], data[i + 7]));
                sink.vertex(p.x(), p.y(), p.z(), data[i + 3], data[i + 4], n.x(), n.y(), n.z());
            }
        });
    }

    // The mesh of every visible bone and where its pose puts it
    private void forEachBone(MatrixStack matrices, BiConsumer<float[], MatrixStack.Entry> draw) {
        matrices.push();
        this.root.rotate(matrices);
        for (Bone bone : this.skeleton) this.forEachBone(bone, matrices, draw);
        matrices.pop();
    }

    private void forEachBone(Bone bone, MatrixStack matrices, BiConsumer<float[], MatrixStack.Entry> draw) {
        if (!bone.part().visible) return;
        matrices.push();
        bone.part().rotate(matrices);
        draw.accept(this.far ? bone.farQuads() : bone.quads(), matrices.peek());
        for (Bone child : bone.children()) this.forEachBone(child, matrices, draw);
        matrices.pop();
    }
}
