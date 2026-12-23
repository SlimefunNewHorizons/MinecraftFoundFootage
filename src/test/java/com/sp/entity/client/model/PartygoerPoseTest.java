package com.sp.entity.client.model;

import com.sp.entity.client.model.PartygoerPose.Input;
import com.sp.entity.client.model.PartygoerPose.State;
import com.sp.render.camera.CatchCutscene;
import com.sp.world.fun.DoorPass;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How the partygoer stands and moves: breathing in the lobby, frozen like a statue, running at you, its feet on the
 * floor and its balloon in its fist.
 */
public class PartygoerPoseTest {
    // Blocks per tick it goes at in the lobby and in the maze
    private static final float WALK = 0.095F, RUN = 0.304F;
    // And under a door
    private static final float DUCK = 0.127F;
    private static final float NO_DOOR = PartygoerPose.NO_DOOR;

    private final ModelPart root = PartygoerModel.getTexturedModelData().createModel();
    private final PartygoerModel model = new PartygoerModel(this.root);

    private static Input in(State state, float age) {
        float speed = state == State.CHASE ? RUN : WALK;
        return new Input(state, NO_DOOR, false, age, age * speed, speed, 0, 0);
    }

    private static Input still(State state, boolean grabbing, float age) {
        return new Input(state, NO_DOOR, grabbing, age, 0, 0, 0, 0);
    }

    // That many blocks into a door, see DoorPass#along
    private static Input door(float along, float age) {
        return new Input(State.CHASE, along, false, age, along, DUCK, 0, 0);
    }

    // Long enough at the same place to be all the way in the pose
    private static PartygoerPose ducked(float along) {
        return PartygoerPose.next(null, door(along, 0));
    }

    private static PartygoerPose run(State state, PartygoerPose from, int startAge, int ticks) {
        PartygoerPose p = from;
        for (int t = 0; t <= ticks; t++) p = PartygoerPose.next(p, in(state, startAge + t));
        return p;
    }

    // The corners of a bone as drawn: blocks, y up from the floor, the front towards -Z. None if it is hidden
    private List<Vector3f> drawn(PartygoerPose pose, String bone) {
        this.model.applyPose(pose);
        List<String> chain = new ArrayList<>();
        for (String name = bone; name != null; name = PartygoerMesh.BONES.get(name).parent()) chain.add(0, name);
        MatrixStack matrices = new MatrixStack();
        ModelPart part = this.root;
        List<Vector3f> corners = new ArrayList<>();
        for (String name : chain) {
            part = part.getChild(name);
            if (!part.visible) return corners;
            part.rotate(matrices);
        }
        float[] quads = PartygoerMesh.BONES.get(bone).quads();
        for (int i = 0; i < quads.length; i += 8) {
            Vector3f corner = matrices.peek().getPositionMatrix().transformPosition(quads[i] / 16, quads[i + 1] / 16, quads[i + 2] / 16, new Vector3f());
            corners.add(corner.set(corner.x, 1.5F - corner.y, corner.z));
        }
        return corners;
    }

    private static Vector3f middle(List<Vector3f> corners) {
        Vector3f sum = new Vector3f();
        corners.forEach(sum::add);
        return sum.div(corners.size());
    }

    private static Vector3f lowest(List<Vector3f> corners) {
        return corners.stream().min((a, b) -> Float.compare(a.y, b.y)).orElseThrow();
    }

    @Test
    @DisplayName("Walking and running, the foot on the floor stays where it was put and never sinks or floats")
    void feetHoldTheFloor() {
        for (State state : new State[]{State.LOBBY, State.CHASE}) {
            float speed = state == State.CHASE ? RUN : WALK;
            PartygoerPose pose = run(state, null, 0, 40);
            float slid = 0, walked = 0;
            // A quarter of a tick at a time, like frames at 80 per second
            for (float age = 40; age < 120; age += 0.25F) {
                PartygoerPose after = PartygoerPose.next(pose, in(state, age + 0.25F));
                float ground = 9;
                for (String foot : new String[]{"right_foot", "left_foot"}) {
                    List<Vector3f> now = this.drawn(pose, foot), then = this.drawn(after, foot);
                    Vector3f sole = lowest(now), next = then.get(now.indexOf(sole));
                    ground = Math.min(ground, sole.y);
                    if (sole.y > 0.01F || next.y > 0.01F) continue;
                    // The body goes on, so in its eyes a foot that holds goes back as much
                    slid += Math.abs(next.z - sole.z - speed * 0.25F);
                    walked += speed * 0.25F;
                }
                assertTrue(ground > -0.03F, state + " sinks: " + ground + " at " + age);
                // Running, both feet leave the floor for a moment
                assertTrue(ground < (state == State.CHASE ? 0.15F : 0.02F), state + " floats: " + ground + " at " + age);
                pose = after;
            }
            assertTrue(walked > 0 && slid < 0.1F * walked, state + " slides " + 100 * slid / walked + "% of the way");
        }
    }

    @Test
    @DisplayName("The string goes through the closed fist in every pose, the balloon over it")
    void holdsTheBalloon() {
        for (State state : new State[]{State.LOBBY, State.CHASE}) {
            for (boolean ducking : new boolean[]{false, true}) {
                PartygoerPose pose = null;
                for (int t = 0; t < 120; t++) {
                    pose = PartygoerPose.next(pose, new Input(state, ducking ? t * 0.02F : NO_DOOR, false, t, t * 0.2F, t < 60 ? 0.2F : 0, 40, 10));
                    List<Vector3f> balloon = this.drawn(pose, "balloons");
                    Vector3f fist = middle(this.drawn(pose, "right_fist")), knot = lowest(balloon), top = middle(balloon);
                    // The distance from the middle of the fist to the line of the string
                    Vector3f string = top.sub(knot, new Vector3f()).normalize();
                    float off = fist.sub(knot, new Vector3f()).cross(string).length();
                    assertTrue(off < 1.6F / 16, state + " string " + off * 16 + " pixels off the fist at " + t);
                    assertTrue(top.y > fist.y + 0.3F, state + " balloon under the fist at " + t);
                }
            }
        }
        assertTrue(this.drawn(PartygoerPose.next(null, still(State.LOBBY, true, 0)), "balloons").isEmpty(), "both hands free to grab");
    }

    @Test
    @DisplayName("The string passes beside the arm, the shoulder and the head, never through them")
    void stringStaysClearOfTheBody() {
        PartygoerPose pose = PartygoerPose.next(null, still(State.LOBBY, false, 0));
        float walked = 0;
        for (int t = 1; t < 160; t++) {
            // It sets off running from standing, goes through a door and stops
            float speed = t < 100 ? RUN : 0;
            walked += speed;
            pose = PartygoerPose.next(pose, new Input(State.CHASE, t > 60 && t < 83 ? (t - 61) * DUCK : NO_DOOR, false, t, walked, speed, 0, 0));
            List<Vector3f> balloon = this.drawn(pose, "balloons");
            Vector3f tail = lowest(balloon), string = middle(balloon).sub(tail).normalize();
            for (String bone : new String[]{"right_arm", "torso", "neck", "head", "open_head", "jaw"}) {
                for (Vector3f corner : this.drawn(pose, bone)) {
                    float along = Math.max(0, Math.min(1.2F, corner.sub(tail, new Vector3f()).dot(string)));
                    float off = 16 * corner.distance(string.mul(along, new Vector3f()).add(tail));
                    assertTrue(off > 0.7F, "string " + off + " pixels from the " + bone + " at " + t);
                }
            }
        }
    }

    @Test
    @DisplayName("Standing, the balloon is over the fist; running it trails behind and swings back when it stops")
    void balloonFollowsTheWind() {
        PartygoerPose standing = PartygoerPose.next(null, still(State.LOBBY, false, 0));
        assertEquals(0, this.trail(standing), 0.05F);

        PartygoerPose pose = run(State.CHASE, standing, 1, 60);
        assertTrue(this.trail(pose) > 0.6F, "trails " + this.trail(pose));
        float ahead = 0;
        for (int t = 62; t < 200; t++) {
            pose = PartygoerPose.next(pose, still(State.CHASE, false, t));
            ahead = Math.min(ahead, this.trail(pose));
        }
        assertTrue(ahead < -0.1F, "swings on ahead: " + ahead);
        assertEquals(0, this.trail(pose), 0.1F);
    }

    // Blocks the balloon is behind the fist
    private float trail(PartygoerPose pose) {
        List<Vector3f> balloon = this.drawn(pose, "balloons");
        return middle(balloon).z - lowest(balloon).z;
    }

    @Test
    @DisplayName("Nothing makes it jump: starting, stopping, freezing, running again, bending under a door")
    void neverJumps() {
        PartygoerPose pose = null;
        float walked = 0;
        for (int i = 0; i < 4 * 200; i++) {
            float age = i / 4.0F;
            State state = age < 40 ? State.LOBBY : age > 90 && age < 130 ? State.FROZEN : State.CHASE;
            float speed = state == State.FROZEN || age < 15 || age > 170 ? 0 : state == State.CHASE ? RUN : WALK;
            walked += speed / 4;
            PartygoerPose next = PartygoerPose.next(pose, new Input(state, age > 60 && age < 82 ? (age - 60) * DUCK : NO_DOOR, false, age, walked, speed, 0, 0));
            if (pose != null) {
                for (String bone : PartygoerMesh.BONES.keySet()) {
                    // The jerks of the head are meant to be sudden
                    if (List.of("head", "chin", "open_head", "jaw", "teeth_upper", "teeth_lower", "right_hand", "right_bristles").contains(bone)) continue;
                    float moved = middle(this.drawn(pose, bone)).distance(middle(this.drawn(next, bone)));
                    assertTrue(moved < 0.2F, bone + " jumps " + moved + " blocks at " + age);
                }
            }
            pose = next;
        }
    }

    @Test
    @DisplayName("Frozen mid-stride: the very same pose, whatever time passes or the limbs say")
    void frozenHoldsLastPose() {
        PartygoerPose running = run(State.CHASE, null, 0, 10);
        assertSame(running, PartygoerPose.next(running, new Input(State.FROZEN, NO_DOOR, false, 60, 99, 0, 45, 10)));
    }

    @Test
    @DisplayName("Frozen with nothing before: standing still, the same at any time")
    void frozenFromNothingIsStill() {
        assertArrayEquals(PartygoerPose.next(null, in(State.FROZEN, 0)).joints(), PartygoerPose.next(null, in(State.FROZEN, 50)).joints());
    }

    @Test
    @DisplayName("In the lobby it breathes and tilts its head slowly, the smile shut")
    void lobbyBreathesAndTilts() {
        PartygoerPose p = PartygoerPose.next(null, still(State.LOBBY, false, 0)), q = p;
        for (int t = 1; t <= 25; t++) q = PartygoerPose.next(q, still(State.LOBBY, false, t));
        assertNotEquals(p.angle("torso", 0), q.angle("torso", 0));
        assertNotEquals(p.angle("head", 2), q.angle("head", 2));
        assertTrue(Math.abs(q.angle("head", 2)) <= 0.35F);
        assertEquals(0, q.angle("jaw", 0));
    }

    @Test
    @DisplayName("The shut smile and the open mouth are two faces: it always wears one, never both, never neither")
    void wearsOneFaceAtATime() {
        PartygoerPose pose = null;
        for (int t = 0; t < 120; t++) {
            boolean chase = t >= 40 && t < 80;
            pose = PartygoerPose.next(pose, still(chase ? State.CHASE : State.LOBBY, false, t));
            boolean open = pose.angle("jaw", 0) > 0.01F;
            for (String bone : new String[]{"head", "chin"}) assertEquals(open, this.drawn(pose, bone).isEmpty(), bone + " at " + t);
            for (String bone : new String[]{"open_head", "jaw", "teeth_upper", "teeth_lower"}) assertEquals(!open, this.drawn(pose, bone).isEmpty(), bone + " at " + t);
            if (t == 39 || t == 119) assertFalse(open, "shut in the lobby");
            if (t == 79) assertTrue(open, "open after someone");
        }
    }

    @Test
    @DisplayName("It runs standing tall, the smile open, as high as when it stands: on bent knees only under a door")
    void runsStandingTall() {
        float standing = middle(this.drawn(PartygoerPose.next(null, still(State.CHASE, false, 0)), "open_head")).y;
        for (int t = 30; t < 60; t++) {
            PartygoerPose pose = run(State.CHASE, null, 0, t);
            assertTrue(pose.angle("jaw", 0) > 0.3F);
            float lean = pose.angle("waist", 0) + pose.angle("torso", 0);
            assertTrue(lean > 0.05F && lean < 0.3F, "leans " + lean + " at " + t);
            float head = middle(this.drawn(pose, "open_head")).y;
            assertTrue(head > standing - 0.25F, "head " + (standing - head) + " blocks lower at " + t);
        }
    }

    @Test
    @DisplayName("Walking and running, the whole body works: the shoulders turn against the hips, the chest rocks and dips")
    void theBodyIsNotStiff() {
        for (State state : new State[]{State.LOBBY, State.CHASE}) {
            boolean runs = state == State.CHASE;
            float[] least = {9, 9, 9}, most = {-9, -9, -9};
            float against = 0;
            PartygoerPose pose = run(state, null, 0, 40);
            for (int t = 41; t < 100; t++) {
                pose = PartygoerPose.next(pose, in(state, t));
                for (int axis = 0; axis < 3; axis++) {
                    float chest = pose.angle("waist", axis) + pose.angle("torso", axis);
                    least[axis] = Math.min(least[axis], chest);
                    most[axis] = Math.max(most[axis], chest);
                }
                against += pose.angle("waist", 1) * (pose.angle("waist", 1) + pose.angle("torso", 1));
            }
            assertTrue(most[1] - least[1] > (runs ? 0.55F : 0.4F), state + " turns " + (most[1] - least[1]));
            assertTrue(most[2] - least[2] > 0.17F, state + " rocks " + (most[2] - least[2]));
            assertTrue(most[0] - least[0] > (runs ? 0.17F : 0.1F), state + " dips " + (most[0] - least[0]));
            assertTrue(against < 0, state + " turns hips and shoulders the same way");
        }
    }

    @Test
    @DisplayName("Under a door it fits: nothing of it over two blocks high, its feet holding the floor")
    void fitsUnderTheDoor() {
        for (float along = 0; along < DoorPass.LENGTH - 0.05F; along += 0.05F) {
            PartygoerPose now = ducked(along), then = ducked(along + 0.02F);
            for (String bone : PartygoerMesh.BONES.keySet()) {
                for (Vector3f corner : this.drawn(now, bone)) assertTrue(corner.y < 2, bone + " " + corner.y + " high at " + along);
            }
            float ground = 9;
            for (String foot : new String[]{"right_foot", "left_foot"}) {
                List<Vector3f> before = this.drawn(now, foot), after = this.drawn(then, foot);
                Vector3f sole = lowest(before), next = after.get(before.indexOf(sole));
                ground = Math.min(ground, sole.y);
                if (sole.y < 0.01F && next.y < 0.01F) assertEquals(0.02F, next.z - sole.z, 0.01F, foot + " slides at " + along);
            }
            assertEquals(0, ground, 0.03F, "on the floor at " + along);
        }
    }

    @Test
    @DisplayName("Under a door the free hand stays flat on the same place of the wall while the body goes on")
    void leansOnTheWall() {
        for (float along = DoorPass.TOUCH; along <= 1.2F; along += 0.05F) {
            List<Vector3f> hand = this.drawn(ducked(along), "left_hand");
            Vector3f middle = middle(hand);
            // The wall begins half a block before the middle of the door, 2 blocks from where it starts to bend
            float wall = 1.5F - along, front = -(float) hand.stream().mapToDouble(corner -> corner.z).min().orElseThrow();
            assertEquals(wall, front, 0.06F, "from the wall at " + along);
            // The middle of the block where the handprint goes
            assertEquals(1, middle.x, 0.15F, "beside the door at " + along);
            assertEquals(1.5F, middle.y, 0.1F, "height at " + along);
        }
    }

    @Test
    @DisplayName("Grabbing, both long arms reach out in front, the jaw wide open")
    void grabs() {
        PartygoerPose grab = PartygoerPose.next(run(State.CHASE, null, 0, 30), still(State.CHASE, true, 31));
        for (int t = 32; t <= 45; t++) grab = PartygoerPose.next(grab, still(State.CHASE, true, t));
        for (String hand : new String[]{"right_hand", "left_hand"}) {
            Vector3f at = middle(this.drawn(grab, hand));
            assertTrue(at.z < -0.9F && at.y > 1.4F, hand + " " + at);
        }
        assertTrue(grab.angle("jaw", 0) > 0.5F);
        // Where the camera of the catch goes
        Vector3f teeth = middle(this.drawn(grab, "teeth_upper"));
        assertEquals(CatchCutscene.MOUTH_FORWARD, -teeth.z, 0.06);
        assertEquals(CatchCutscene.MOUTH_HEIGHT, teeth.y, 0.08);
    }

    @Test
    @DisplayName("The head looks where it is told and the balloon leans as the wind says, however the body bends and turns")
    void headAndBalloonIgnoreTheBody() {
        for (int t = 0; t < 40; t++) {
            State state = t % 2 == 0 ? State.LOBBY : State.CHASE;
            PartygoerPose pose = PartygoerPose.next(null, new Input(state, t % 3 == 0 ? 1 : NO_DOOR, false, t, t * RUN, RUN, 50, -20));
            assertEquals(Math.toRadians(50), pose.angle("head", 1), 0.001);
            for (String[] turned : new String[][]{{state == State.LOBBY ? "head" : "open_head", "head"}, {"balloons", "balloons"}}) {
                String bone = turned[0], joint = turned[1];
                float[] quads = PartygoerMesh.BONES.get(bone).quads();
                List<Vector3f> corners = this.drawn(pose, bone);
                Quaternionf turn = new Quaternionf().rotationZYX(pose.angle(joint, 2), pose.angle(joint, 1), pose.angle(joint, 0));
                for (int i = 1; i < corners.size(); i += 50) {
                    Vector3f wanted = turn.transform(new Vector3f(quads[i * 8] - quads[0], quads[i * 8 + 1] - quads[1], quads[i * 8 + 2] - quads[2])).div(16);
                    Vector3f got = corners.get(i).sub(corners.get(0), new Vector3f());
                    assertTrue(got.distance(wanted.x, -wanted.y, wanted.z) < 0.001F, bone + " is turned at " + t);
                }
            }
        }
    }
}
