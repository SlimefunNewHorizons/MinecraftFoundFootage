package com.sp.render.hud;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.init.BackroomsLevels;
import com.sp.init.ModItems;
import com.sp.world.fun.FunLobbyLayout;
import com.sp.world.fun.FunRound;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;

/**
 * The shared coin counter of a FUN round, small, on the left side of the screen. Shown in the maze, and to the dead
 * watching their teammates; not in the lobby.
 */
public class FunCoinHud implements HudRenderCallback {
    private ItemStack coin;

    public static String label(int coins, int goal) {
        return coins + " / " + goal;
    }

    @Override
    public void onHudRender(DrawContext drawContext, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.world.getRegistryKey() != BackroomsLevels.FUN_WORLD_KEY) return;

        FunRound.View view = ((FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL).view();
        boolean dead = InitializeComponents.PLAYER.get(player).isFunDead();
        if (view.phase() != FunRound.Phase.RUNNING || (!dead && FunLobbyLayout.contains(player.getBlockPos()))) return;

        int y = drawContext.getScaledWindowHeight() / 2 - 8;
        drawContext.getMatrices().push();
        drawContext.getMatrices().translate(6, y, 0);
        drawContext.getMatrices().scale(0.75F, 0.75F, 1);
        if (this.coin == null) this.coin = new ItemStack(ModItems.FUN_COIN);
        drawContext.drawItem(this.coin, 0, 0);
        drawContext.drawTextWithShadow(client.textRenderer, label(view.coins(), view.goal()), 19, 4, 0xFFE070);
        drawContext.getMatrices().pop();
    }
}
