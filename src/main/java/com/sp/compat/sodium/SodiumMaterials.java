package com.sp.compat.sodium;

import com.sp.render.RenderLayers;
import com.sp.render.pbr.BlockIdMap;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sodium's terrain materials, each copied once per block material id so the id reaches the shader
 * (see {@link SodiumGBuffer}). Only touched when Sodium is loaded.
 */
public final class SodiumMaterials {
    // Sodium's shader can not paint the sky as the sky shader does: vhs/mixed.fsh does it where it finds this
    private static final int SKY_ID = 31;
    private static final Map<Material, Material[]> TAGGED = new ConcurrentHashMap<>();

    private SodiumMaterials() {}

    public static boolean isCustomLayer(RenderLayer layer) {
        return layer == RenderLayers.getPbrLayer() || layer == RenderLayers.getPoolroomsSky();
    }

    public static Material forBlock(Material base, BlockState state) {
        int id = net.minecraft.client.render.RenderLayers.getBlockLayer(state) == RenderLayers.getPoolroomsSky() ? SKY_ID : BlockIdMap.getBlockID(state.getBlock());
        if (id <= 0 || id > SodiumGBuffer.MAX_ID) return base;
        Material[] byId = TAGGED.computeIfAbsent(base, m -> new Material[SodiumGBuffer.MAX_ID + 1]);
        Material tagged = byId[id];
        if (tagged == null) {
            tagged = new Material(base.pass, base.alphaCutoff, base.mipped);
            ((MaterialId) tagged).spb$setId(id);
            byId[id] = tagged;
        }
        return tagged;
    }

    /**
     * Implemented by Sodium's {@link Material} through a mixin.
     */
    public interface MaterialId {
        void spb$setId(int id);
    }
}
