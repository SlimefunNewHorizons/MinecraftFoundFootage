package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * The round mouth of a FUN slide: a ring three blocks across in a north or south wall, drawn by the model of the one
 * block in the middle of the opening. Players walk and look straight through it.
 */
public class SlideMouthBlock extends Block {
    public SlideMouthBlock(Settings settings) {
        super(settings);
    }

    // Like the light block: only there to be pointed at for someone holding one
    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return context.isHolding(this.asItem()) ? VoxelShapes.fullCube() : VoxelShapes.empty();
    }
}
