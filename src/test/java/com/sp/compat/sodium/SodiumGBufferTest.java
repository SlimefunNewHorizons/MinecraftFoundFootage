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
