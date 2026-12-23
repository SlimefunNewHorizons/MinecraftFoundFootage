package com.sp.compat.sodium;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SodiumGBufferTest {
    private static final String VSH = "uniform sampler2D u_LightTex;\nvec3 _get_draw_translation(uint pos) { return vec3(0); }\n"
            + "void main() {\n    _vert_init();\n    v_Color = texture(u_LightTex, _vert_tex_light_coord);\n}\n";
    private static final String FSH = "uniform sampler2D u_BlockTex;\nin float v_MaterialMipBias;\nout vec4 fragColor;\nvoid main() {\n    fragColor = vec4(1);\n}\n";

    @Test
    public void patchesTheTerrainShadersOnce() {
        String vsh = SodiumGBuffer.patch(SodiumGBuffer.VERTEX, VSH);
        assertTrue(vsh.contains("void spb_sodiumMain()") && vsh.contains("spb_sodiumMain();") && vsh.contains("flat out uint spb_Material"));
        assertEquals(1, vsh.split("void main\\(\\)", -1).length - 1, "one main");
        assertEquals(vsh, SodiumGBuffer.patch(SodiumGBuffer.VERTEX, vsh), "idempotent");

        String fsh = SodiumGBuffer.patch(SodiumGBuffer.FRAGMENT, FSH);
        assertTrue(fsh.contains("layout(location = 3) out ivec4 spb_fragMaterial") && fsh.contains("spb_sodiumMain();"));
        assertEquals(1, fsh.split("void main\\(\\)", -1).length - 1, "one main");
    }

    // Derivatives are undefined once a neighbour pixel is discarded, and a mipmapped texture() uses them too: the pixels
    // along every cut out edge, and so along the border of every grass block, came out black
    @Test
    public void readsTexturesAndNormalsBeforeDiscarding() {
        String fsh = SodiumGBuffer.patch(SodiumGBuffer.FRAGMENT, FSH);
        String main = fsh.substring(fsh.lastIndexOf("void main()"));
        String after = main.substring(main.indexOf("spb_sodiumMain();"));
        assertTrue(main.contains("texture(") && main.contains("dFdx("));
        assertFalse(after.contains("texture(") || after.contains("dFdx(") || after.contains("dFdy("), after);
    }

    // The compatibility buffer is painted last, over everything: terrain left in it hides every entity and all water in front
    @Test
    public void terrainStaysOutOfTheCompatibilityBuffer() {
        String fsh = SodiumGBuffer.patch(SodiumGBuffer.FRAGMENT, FSH);
        int sodium = fsh.lastIndexOf("spb_sodiumMain();");
        int cleared = fsh.indexOf("if (spb_Deferred == 1) fragColor = vec4(0.0);");
        assertTrue(cleared > sodium, "cleared after Sodium writes it, and only while the deferred renderer draws");
    }

    @Test
    public void waterKeepsItsTransparency() {
        String fsh = SodiumGBuffer.patch(SodiumGBuffer.FRAGMENT, FSH);
        assertTrue(fsh.contains("spb_fragAlbedo = vec4(albedo.rgb, spb_Translucent == 1 ? albedo.a : 1.0);"));
        assertTrue(fsh.contains("spb_Translucent == 1 ? 3 : int(spb_Material)"), "translucent blocks are material 3, as without Sodium");
    }

    // Without this the ceiling of Level 0 shades the whole level, and the shadows of the Poolrooms fall elsewhere
    @Test
    public void shadowMapIsDrawnAsWithoutSodium() {
        String vsh = SodiumGBuffer.patch(SodiumGBuffer.VERTEX, VSH);
        assertTrue(vsh.contains("gl_ClipDistance[0] = spb_Shadow == 1 ? 9.0 - _vert_position.y : 1.0;"), "no ceiling");
        assertTrue(vsh.indexOf("gl_Position.xyz *= vec3(vec2(1.0 / factor), 0.2);") > vsh.indexOf("if (spb_Shadow == 1) {"), "same distortion as the shaders that read the map");
    }

    @Test
    public void leavesOtherOrUnexpectedShadersAlone() {
        assertEquals(FSH, SodiumGBuffer.patch("sodium:other.fsh", FSH));
        assertEquals("void main() {}", SodiumGBuffer.patch(SodiumGBuffer.FRAGMENT, "void main() {}"));
        assertNull(SodiumGBuffer.patch(SodiumGBuffer.VERTEX, null));
    }

    @Test
    public void materialIdUsesOnlyTheFreeBits() {
        int sodiumBits = 0b101;
        assertEquals(sodiumBits | (19 << 3), SodiumGBuffer.withId(sodiumBits, 19));
        assertEquals(19, SodiumGBuffer.withId(sodiumBits, 19) >> SodiumGBuffer.ID_SHIFT);
        assertEquals(sodiumBits, SodiumGBuffer.withId(sodiumBits, 19) & 0b111, "low bits kept");
        assertEquals(sodiumBits, SodiumGBuffer.withId(sodiumBits, -1));
        assertEquals(sodiumBits, SodiumGBuffer.withId(sodiumBits, 32), "too big");
        assertTrue(SodiumGBuffer.withId(0, SodiumGBuffer.MAX_ID) <= 0xFF, "fits the byte");
    }
}
