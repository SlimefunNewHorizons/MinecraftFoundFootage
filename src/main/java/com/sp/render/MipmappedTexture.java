package com.sp.render;

import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.texture.MipmapHelper;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.ResourceTexture;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

import java.io.IOException;

/**
 * An entity texture loaded with mipmaps. Vanilla loads entity textures without them, which is fine at 64x64, but a
 * large texture (the partygoer's is 1024x1024) sparkles and shimmers when the entity is small on screen: the
 * smaller copies make far away pixels average out instead. Close up it stays as sharp as the full texture.
 * <p>
 * Register it under the texture's own identifier before the first use, and the texture manager keeps it (and
 * reloads it with the resource packs).
 */
public class MipmappedTexture extends ResourceTexture {
    private final int levels;

    /**
     * @param levels how many smaller copies, each half the size of the one before (4 takes 1024 down to 64)
     */
    public MipmappedTexture(Identifier location, int levels) {
        super(location);
        this.levels = levels;
    }

    @Override
    public void load(ResourceManager manager) throws IOException {
        TextureData data = this.loadTextureData(manager);
        data.checkException();
        NativeImage image = data.getImage();
        NativeImage[] mipmaps = MipmapHelper.getMipmapLevelsImages(new NativeImage[]{image}, this.levels);
        if (!RenderSystem.isOnRenderThreadOrInit()) {
            RenderSystem.recordRenderCall(() -> this.upload(mipmaps));
        } else {
            this.upload(mipmaps);
        }
    }

    private void upload(NativeImage[] mipmaps) {
        int width = mipmaps[0].getWidth(), height = mipmaps[0].getHeight();
        TextureUtil.prepareImage(this.getGlId(), this.levels, width, height);
        for (int level = 0; level < mipmaps.length; level++) {
            mipmaps[level].upload(level, 0, 0, 0, 0, width >> level, height >> level, false, false, this.levels > 0, true);
        }
    }
}
