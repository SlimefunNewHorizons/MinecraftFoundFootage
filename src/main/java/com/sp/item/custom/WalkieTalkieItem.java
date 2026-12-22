package com.sp.item.custom;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The radio every player gets when they fall into Level 0, together with the camcorder. Talking while holding it
 * sends the voice to everyone in the same level who carries one (see BackroomsVoicechatPlugin). The SkinWalker
 * listens in too.
 */
public class WalkieTalkieItem extends Item {
    /**
     * How far, in blocks, the radio reaches inside one level.
     */
    public static final double RANGE = 512;

    public WalkieTalkieItem(Settings settings) {
        super(settings);
    }

    public static boolean isTransmitting(PlayerEntity player) {
        return player.getMainHandStack().getItem() instanceof WalkieTalkieItem || player.getOffHandStack().getItem() instanceof WalkieTalkieItem;
    }

    public static boolean carries(PlayerEntity player) {
        return player.getInventory().containsAny(stack -> stack.getItem() instanceof WalkieTalkieItem);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("item.spb-revamped.walkie_talkie.tooltip").formatted(Formatting.GRAY));
    }
}
