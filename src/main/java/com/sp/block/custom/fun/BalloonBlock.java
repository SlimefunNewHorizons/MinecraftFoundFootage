package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * A party balloon on its string. Decoration only: it can be walked through.
 */
public class BalloonBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(4, 6, 4, 12, 16, 12);

    public BalloonBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
