package com.sp.render.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sp.SPBRevamped;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.render.model.*;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A block model that is a mesh instead of boxes: any quads, in {@code assets/spb-revamped/meshes/block/<name>.json}. They are
 * sculpted with Sculta and written by {@code tools/models/build.py}. A block state (or an item) points to one as if it
 * were a model file: {@code spb-revamped:block/<name>}.
 */
public final class MeshModel implements UnbakedModel {
    private static final String FOLDER = "meshes/block";
    // Per corner: where it is, in blocks from the corner of the block, and its place in the texture, 0 to 1
    private static final int CORNER = 5, QUAD = 4 * CORNER;

    /**
     * The quads of a mesh with one texture.
     *
     * @param shade darker from the sides and below, as the game does with boxes; not for textures painted with light
     */
    public record Part(Identifier texture, boolean shade, float[] quads) {}

    private final List<Part> parts;
    private final boolean item;

    MeshModel(List<Part> parts, boolean item) {
        this.parts = parts;
        this.item = item;
    }

    /**
     * Call during client init.
     */
    public static void register() {
        PreparableModelLoadingPlugin.register((manager, executor) -> CompletableFuture.supplyAsync(() -> load(manager), executor),
                (meshes, context) -> context.resolveModel().register(model -> {
                    Identifier id = model.id();
                    if (!id.getNamespace().equals(SPBRevamped.MOD_ID)) return null;
                    boolean item = id.getPath().startsWith("item/");
                    List<Part> parts = meshes.get(id.getPath().substring(id.getPath().indexOf('/') + 1));
                    return parts == null ? null : new MeshModel(parts, item);
                }));
    }

    private static Map<String, List<Part>> load(ResourceManager manager) {
        Map<String, List<Part>> meshes = new HashMap<>();
        for (Map.Entry<Identifier, Resource> file : manager.findResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
            if (!file.getKey().getNamespace().equals(SPBRevamped.MOD_ID)) continue;
            String path = file.getKey().getPath();
            try (Reader reader = file.getValue().getReader()) {
                meshes.put(path.substring(FOLDER.length() + 1, path.length() - ".json".length()), read(reader));
            } catch (IOException | RuntimeException e) {
                SPBRevamped.LOGGER.error("Cannot read the mesh {}", path, e);
            }
        }
        return meshes;
    }

    public static List<Part> read(Reader reader) {
        List<Part> parts = new ArrayList<>();
        for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
            JsonObject part = element.getAsJsonObject();
            JsonArray numbers = part.getAsJsonArray("quads");
            if (numbers.size() % QUAD != 0) throw new IllegalArgumentException(numbers.size() + " numbers are not whole quads");
            float[] quads = new float[numbers.size()];
            for (int i = 0; i < quads.length; i++) quads[i] = numbers.get(i).getAsFloat();
            parts.add(new Part(new Identifier(part.get("texture").getAsString()), part.get("shade").getAsBoolean(), quads));
        }
        if (parts.isEmpty()) throw new IllegalArgumentException("an empty mesh");
        return parts;
    }

    @Override
    public Collection<Identifier> getModelDependencies() {
        return List.of();
    }

    @Override
    public void setParents(Function<Identifier, UnbakedModel> loader) {}

    @Override
    public BakedModel bake(Baker baker, Function<SpriteIdentifier, Sprite> sprites, ModelBakeSettings settings, Identifier id) {
        Matrix4f place = new Matrix4f().translation(0.5F, 0.5F, 0.5F).mul(settings.getRotation().getMatrix());
        if (this.item) place.mul(this.fitBlock());
        place.translate(-0.5F, -0.5F, -0.5F);

        List<BakedQuad> quads = new ArrayList<>();
        Map<Direction, List<BakedQuad>> covered = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) covered.put(side, new ArrayList<>());
        Sprite particle = null;
        for (Part part : this.parts) {
            Sprite sprite = sprites.apply(new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, part.texture()));
            if (particle == null) particle = sprite;
            for (int q = 0; q < part.quads().length; q += QUAD) {
                BakedQuad quad = quad(part, q, sprite, place);
                Direction side = this.item ? null : sideOf(quad);
                (side == null ? quads : covered.get(side)).add(quad);
            }
        }
        JsonUnbakedModel block = (JsonUnbakedModel) baker.getOrLoadModel(new Identifier("block/block"));
        return new BasicBakedModel(quads, covered, true, true, true, particle, block.getTransformations(), ModelOverrideList.EMPTY);
    }

    // The side of the block a quad lies on or outside of: a solid block on that side hides it, so it need not be drawn
    @Nullable
    private static Direction sideOf(BakedQuad quad) {
        int[] data = quad.getVertexData();
        for (Direction side : Direction.values()) {
            boolean outside = true;
            for (int corner = 0; corner < 4 && outside; corner++) {
                float at = Float.intBitsToFloat(data[corner * 8 + side.getAxis().ordinal()]);
                outside = side.getDirection() == Direction.AxisDirection.POSITIVE ? at >= 0.9999F : at <= 0.0001F;
            }
            if (outside) return side;
        }
        return null;
    }

    // Shrinks a mesh bigger than a block around its middle, so it fits an inventory slot
    private Matrix4f fitBlock() {
        Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE), corner = new Vector3f();
        for (Part part : this.parts) {
            for (int i = 0; i < part.quads().length; i += CORNER) {
                corner.set(part.quads()[i], part.quads()[i + 1], part.quads()[i + 2]);
                min.min(corner);
                max.max(corner);
            }
        }
        Vector3f size = new Vector3f(max).sub(min), middle = new Vector3f(max).add(min).mul(0.5F);
        float scale = 1 / Math.max(1, Math.max(size.x, Math.max(size.y, size.z)));
        return new Matrix4f().scale(scale).translate(0.5F - middle.x, 0.5F - middle.y, 0.5F - middle.z);
    }

    private static BakedQuad quad(Part part, int at, Sprite sprite, Matrix4f place) {
        float[] d = part.quads();
        // As the game packs a corner: position, colour, texture, light and normal (the last two are filled in later)
        int[] data = new int[4 * 8];
        Vector3f[] corners = new Vector3f[4];
        for (int c = 0; c < 4; c++) {
            int i = at + c * CORNER;
            Vector3f p = corners[c] = place.transformPosition(new Vector3f(d[i], d[i + 1], d[i + 2]));
            data[c * 8] = Float.floatToRawIntBits(p.x);
            data[c * 8 + 1] = Float.floatToRawIntBits(p.y);
            data[c * 8 + 2] = Float.floatToRawIntBits(p.z);
            data[c * 8 + 3] = -1;
            data[c * 8 + 4] = Float.floatToRawIntBits(sprite.getFrameU(d[i + 3] * 16));
            data[c * 8 + 5] = Float.floatToRawIntBits(sprite.getFrameV(d[i + 4] * 16));
        }
        // Across the diagonals, so it also works for a triangle, whose last corner is there twice
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
        return new BakedQuad(data, -1, Direction.getFacing(normal.x, normal.y, normal.z), sprite, part.shade());
    }
}
