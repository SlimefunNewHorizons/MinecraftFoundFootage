package com.sp.compat;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Which optional renderers are installed. Sodium is supported as is (the mod keeps its own look on top of it);
 * a shader pack chosen in Iris replaces the mod's lighting, and only the camcorder look stays on top.
 */
public final class RendererCompat {
    public static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");
    public static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private RendererCompat() {}

    /**
     * Veil leaves its deferred resource pack (the shader includes of its deferred renderer) out whenever Sodium is
     * loaded. The mod's look needs it, and the mod's terrain fills the G-buffer on Sodium too, so it is registered
     * here instead. Call during client init, before the resource packs are scanned.
     */
    public static void registerVeilDeferredPack() {
        if (!SODIUM) return;
        FabricLoader.getInstance().getModContainer("veil").ifPresent(veil ->
                net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                        new net.minecraft.util.Identifier("veil", "deferred"), veil,
                        net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL));
    }

    /**
     * Whether the player turned on a shader pack in Iris.
     */
    public static boolean shaderPackInUse() {
        return IRIS && Iris.inUse();
    }

    // Apart, so Iris' classes are only loaded when Iris is there
    private static final class Iris {
        static boolean inUse() {
            return net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse();
        }
    }
}
