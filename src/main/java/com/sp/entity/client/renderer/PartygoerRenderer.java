package com.sp.entity.client.renderer;

import com.sp.SPBRevamped;
import com.sp.entity.client.model.BoneBuffers;
import com.sp.entity.client.model.PartygoerModel;
import com.sp.entity.custom.PartygoerEntity;
import com.sp.init.ModModelLayers;
import com.sp.render.MipmappedTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public class PartygoerRenderer extends MobEntityRenderer<PartygoerEntity, PartygoerModel> {
    private static final Identifier TEXTURE = new Identifier(SPBRevamped.MOD_ID, "textures/entity/partygoer.png");
    private static final Identifier FAR_TEXTURE = new Identifier(SPBRevamped.MOD_ID, "textures/entity/partygoer_far.png");
    // Blocks from the camera where the light body takes over: a partygoer is then some 150 pixels tall
    private static final double FAR = 14;

    public PartygoerRenderer(EntityRendererFactory.Context context) {
        super(context, new PartygoerModel(context.getPart(ModModelLayers.PARTYGOER)), 0.5F);
        // The skin is 1024x1024: with mipmaps it does not shimmer when the partygoer is far away
        for (Identifier texture : new Identifier[]{TEXTURE, FAR_TEXTURE}) {
            MinecraftClient.getInstance().getTextureManager().registerTexture(texture, new MipmappedTexture(texture, 4));
        }
    }

    @Override
    public void render(PartygoerEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        this.model.far = this.dispatcher.getSquaredDistanceToCamera(entity) > FAR * FAR;
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    // Straight from the graphics card, but for the glowing outline
    @Nullable
    @Override
    protected RenderLayer getRenderLayer(PartygoerEntity entity, boolean showBody, boolean translucent, boolean showOutline) {
        RenderLayer layer = super.getRenderLayer(entity, showBody, translucent, showOutline);
        this.model.direct = showBody && !showOutline && BoneBuffers.usable() ? layer : null;
        return layer;
    }

    // Shrinks to fit through a door
    @Override
    protected void scale(PartygoerEntity entity, MatrixStack matrices, float amount) {
        if (entity.isCrouchingThroughDoor()) {
            matrices.scale(0.95F, 0.8F, 0.95F);
        }
    }

    @Override
    public Identifier getTexture(PartygoerEntity entity) {
        return this.model.far ? FAR_TEXTURE : TEXTURE;
    }
}
