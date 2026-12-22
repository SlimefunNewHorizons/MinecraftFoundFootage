package com.sp.compat.sodium;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

/**
 * Veil's own Sodium mixin hooks {@code SodiumWorldRenderer.drawChunkLayer} with the signature of Sodium 0.5.8 and
 * crashes the game on Sodium 0.5.11 and later. It is cancelled here and replaced by the mod's
 * {@code SodiumWorldRendererMixin}, which does the same with the current signature.
 */
public class VeilSodiumCanceller implements MixinCanceller {
    private static final String VEIL_SODIUM_MIXIN = "foundry.veil.fabric.mixin.client.stage.sodium.SodiumWorldRendererMixin";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return VEIL_SODIUM_MIXIN.equals(mixinClassName);
    }
}
