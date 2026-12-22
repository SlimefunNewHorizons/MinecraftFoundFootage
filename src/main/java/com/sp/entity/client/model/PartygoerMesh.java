package com.sp.entity.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The partygoer's body: smooth sculpted meshes instead of boxes, one per bone, read from Bedrock geometry files.
 * <p>
 * The files are made by {@code tools/textures/partygoer_texture.py --model} from the sculpture
 * {@code tools/models/partygoer.sculta}; the bones and their pivots come from there too.
 */
public final class PartygoerMesh {
    private static final String FOLDER = "/assets/spb-revamped/meshes/";

    /**
     * @param parent name of the bone it hangs from, null for the ones on the root
     * @param pivot  model pixels from the parent's pivot (from the root for the first ones), y down
     * @param quads  4 vertices per face, every vertex x, y, z (model pixels from the pivot, y down, the front towards
     *               -Z), u, v (0 to 1), nx, ny, nz. A triangle has its last vertex twice
     */
    public record Bone(String parent, float[] pivot, float[] quads) {
        public int faceCount() {
            return this.quads.length / (4 * 8);
        }
    }

    /**
     * Every bone by name, parents before their children.
     */
    public static final Map<String, Bone> BONES = load("partygoer.geo.json");

    /**
     * The same bones with a fraction of the faces, for partygoers far from the camera.
     */
    public static final Map<String, Bone> FAR = load("partygoer_far.geo.json");

    private PartygoerMesh() {}

    static JsonObject read(String file) {
        try (InputStream in = PartygoerMesh.class.getResourceAsStream(FOLDER + file)) {
            if (in == null) throw new IOException("Missing " + FOLDER + file);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Bone> load(String file) {
        JsonObject geometry = read(file).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        Map<String, float[]> pivots = new LinkedHashMap<>();
        Map<String, Bone> bones = new LinkedHashMap<>();
        for (JsonElement element : geometry.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            String parent = bone.has("parent") ? bone.get("parent").getAsString() : null;
            // The file measures from the floor with y up; a model measures down from 24 pixels above it
            float[] pivot = floats(bone.get("pivot"));
            float[] from = parent == null ? new float[]{0, 24, 0} : pivots.get(parent);
            pivots.put(name, pivot);
            bones.put(name, new Bone(parent, new float[]{pivot[0] - from[0], from[1] - pivot[1], pivot[2] - from[2]},
                    quads(bone.getAsJsonObject("poly_mesh"), pivot)));
        }
        return bones;
    }

    private static float[] quads(JsonObject mesh, float[] pivot) {
        float[][] positions = rows(mesh, "positions"), normals = rows(mesh, "normals"), uvs = rows(mesh, "uvs");
        JsonArray polys = mesh.getAsJsonArray("polys");
        float[] out = new float[polys.size() * 4 * 8];
        int at = 0;
        for (JsonElement poly : polys) {
            for (JsonElement corner : poly.getAsJsonArray()) {
                JsonArray index = corner.getAsJsonArray();
                float[] p = positions[index.get(0).getAsInt()], n = normals[index.get(1).getAsInt()], uv = uvs[index.get(2).getAsInt()];
                out[at++] = p[0] - pivot[0];
                out[at++] = pivot[1] - p[1];
                out[at++] = p[2] - pivot[2];
                out[at++] = uv[0];
                out[at++] = 1 - uv[1];
                out[at++] = n[0];
                out[at++] = -n[1];
                out[at++] = n[2];
            }
        }
        return out;
    }

    private static float[][] rows(JsonObject mesh, String key) {
        JsonArray array = mesh.getAsJsonArray(key);
        float[][] out = new float[array.size()][];
        for (int i = 0; i < out.length; i++) out[i] = floats(array.get(i));
        return out;
    }

    private static float[] floats(JsonElement element) {
        JsonArray array = element.getAsJsonArray();
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }
}
