package com.sp.compat.sodium;

/**
 * Sodium draws the terrain with its own shaders, which only write a lit color. The mod's look (Veil's deferred
 * lights, shadows, SSAO, puddles, reflections) reads a G-buffer instead, the one {@code warp_solid} fills for vanilla
 * terrain. This patches Sodium's terrain shaders so they fill the same G-buffer: albedo, normal, material id, light
 * coordinates and lightmap color, at the same locations.
 * <p>
 * The block's material id (see {@code BlockIdMap}) rides in the free high bits of Sodium's per-vertex material byte
 * (Sodium itself only uses bits 0 to 2), so materials like the emergency light still work.
 */
public final class SodiumGBuffer {
    public static final String VERTEX = "sodium:blocks/block_layer_opaque.vsh";
    public static final String FRAGMENT = "sodium:blocks/block_layer_opaque.fsh";
    /**
     * The first free bit of Sodium's material byte, and how many ids fit above it.
     */
    public static final int ID_SHIFT = 3;
    public static final int MAX_ID = (1 << (8 - ID_SHIFT)) - 1;
    private static final String MAIN = "void main()";
    private static final String RENAMED = "void spb_sodiumMain()";

    private static final String VERTEX_MAIN = """

            out vec2 spb_LightCoord;
            out vec4 spb_LightColor;
            out vec4 spb_VertexColor;
            out vec3 spb_ViewPos;
            flat out uint spb_Material;

            uniform vec3 spb_CameraPos;
            uniform float spb_WarpAngle;
            uniform int spb_Shadow;

            void main() {
                spb_sodiumMain();
                vec3 position = _vert_position + u_RegionOffset + _get_draw_translation(_draw_id);

                // Level 2's warp, as warp_solid does it: the world turns around a line, more the further away
                float angle = position.z * 0.03 * sin(spb_WarpAngle * 200.0);
                if (angle != 0.0) {
                    vec3 pivot = vec3(0.5, 21.5, 0.0);
                    vec3 p = position + spb_CameraPos - pivot;
                    p = vec3(p.x * cos(angle) - p.y * sin(angle), p.y * cos(angle) + p.x * sin(angle), p.z);
                    position = p + pivot - spb_CameraPos;
                    gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);
                }

                // The shadow map leaves out the ceiling (clipped only in Level 0) and squeezes the edges, as shadowmap/block does
                gl_ClipDistance[0] = spb_Shadow == 1 ? 9.0 - _vert_position.y : 1.0;
                if (spb_Shadow == 1) {
                    float factor = length(gl_Position.xy) * 0.95 + 0.05;
                    gl_Position.xyz *= vec3(vec2(1.0 / factor), 0.2);
                }
                spb_ViewPos = (u_ModelViewMatrix * vec4(position, 1.0)).xyz;
                spb_LightCoord = clamp(_vert_tex_light_coord, vec2(0.5 / 16.0), vec2(15.5 / 16.0));
                spb_LightColor = texture(u_LightTex, spb_LightCoord);
                spb_VertexColor = _vert_color;
                spb_Material = _material_params >> %du;
            }
            """.formatted(ID_SHIFT);

    private static final String FRAGMENT_MAIN = """

            in vec2 spb_LightCoord;
            in vec4 spb_LightColor;
            in vec4 spb_VertexColor;
            in vec3 spb_ViewPos;
            flat in uint spb_Material;

            uniform int spb_Poolrooms;
            uniform int spb_Deferred;
            uniform int spb_Translucent;

            layout(location = 1) out vec4 spb_fragAlbedo;
            layout(location = 2) out vec4 spb_fragNormal;
            layout(location = 3) out ivec4 spb_fragMaterial;
            layout(location = 4) out vec4 spb_fragLightSampler;
            layout(location = 5) out vec4 spb_fragLightMap;

            void main() {
                // Before Sodium's part, which discards the cut out pixels: next to a discarded pixel derivatives are
                // undefined, and a mipmapped texture needs them too. Read later, every cut out edge is a dashed black line
                vec4 texel = texture(u_BlockTex, v_TexCoord, v_MaterialMipBias);
                // Sodium has no normals: a block face is flat, so the screen derivatives give it exactly
                vec3 normal = normalize(cross(dFdx(spb_ViewPos), dFdy(spb_ViewPos)));
                // Sodium's own color
                spb_sodiumMain();
                // Location 0 is the compatibility buffer of the deferred renderer, painted last over everything:
                // terrain left there would hide the entities and the water in front of it
                if (spb_Deferred == 1) fragColor = vec4(0.0);

                vec4 albedo = texel;
                albedo.rgb *= spb_VertexColor.rgb * spb_VertexColor.a;
                // 3 is BLOCK_TRANSLUCENT, the only material of translucent blocks without Sodium
                int material = spb_Translucent == 1 ? 3 : int(spb_Material);
                vec4 lightMap = spb_Poolrooms == 1 ? pow(spb_LightColor, vec4(3.0)) : spb_LightColor;
                // The emergency light glows on its own (EMERGENCY_LIGHT in warp_solid)
                if (material == 19) {
                    lightMap = vec4(1.0);
                    albedo = texel;
                }

                spb_fragAlbedo = vec4(albedo.rgb, spb_Translucent == 1 ? albedo.a : 1.0);
                spb_fragNormal = vec4(normal, 1.0);
                spb_fragMaterial = ivec4(material, 0, 0, 1);
                spb_fragLightSampler = vec4(spb_LightCoord, 0.0, 1.0);
                spb_fragLightMap = lightMap;
            }
            """;

    private SodiumGBuffer() {}

    /**
     * The source of the Sodium shader {@code name}, with the G-buffer writes added when it is the terrain shader.
     * Anything unexpected (another Sodium version reshaping the shader) leaves it untouched.
     */
    public static String patch(String name, String source) {
        if (source == null || !source.contains(MAIN) || source.contains(RENAMED)) return source;
        if (VERTEX.equals(name)) {
            if (!source.contains("_vert_tex_light_coord") || !source.contains("u_LightTex") || !source.contains("_get_draw_translation")) return source;
            return source.replace(MAIN, RENAMED) + VERTEX_MAIN;
        }
        if (FRAGMENT.equals(name)) {
            if (!source.contains("u_BlockTex") || !source.contains("v_MaterialMipBias") || !source.contains("out vec4 fragColor")) return source;
            return source.replace(MAIN, RENAMED) + FRAGMENT_MAIN;
        }
        return source;
    }

    /**
     * Sodium's material byte with a block's material id in its free bits. Ids that do not fit (or none, -1) leave
     * the byte as it is.
     */
    public static int withId(int bits, int id) {
        if (id <= 0 || id > MAX_ID) return bits;
        return (bits & ((1 << ID_SHIFT) - 1)) | (id << ID_SHIFT);
    }
}
