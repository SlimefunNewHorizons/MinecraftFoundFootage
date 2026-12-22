package com.sp.entity.client.renderer;

import com.sp.entity.custom.FunCoinEntity;
import com.sp.init.ModItems;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * The coin item, spinning and bobbing, always fully lit so it can be seen down a corridor.
 */
public class FunCoinRenderer extends EntityRenderer<FunCoinEntity> {
    private final ItemStack coin = new ItemStack(ModItems.FUN_COIN);
    private final ItemRenderer itemRenderer;

    public FunCoinRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(FunCoinEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        float time = entity.age + tickDelta;
        matrices.push();
        matrices.translate(0, 0.25 + MathHelper.sin(time / 10) * 0.1, 0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 4));
        matrices.scale(0.8F, 0.8F, 0.8F);
        this.itemRenderer.renderItem(this.coin, ModelTransformationMode.FIXED, 0xF000F0, OverlayTexture.DEFAULT_UV, matrices, vertexConsumers, entity.getWorld(), entity.getId());
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(FunCoinEntity entity) {
        return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
    }
}
