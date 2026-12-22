package com.sp.block.custom.fun;

import net.minecraft.block.BlockState;
import net.minecraft.block.StairsBlock;

/**
 * Moulded plastic steps up to a FUN slide (the vanilla constructor is not public).
 */
public class SlideStairsBlock extends StairsBlock {
    public SlideStairsBlock(BlockState base, Settings settings) {
        super(base, settings);
    }
}
