package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * A banquet table under a long cloth. Tables side by side are one table: the cloth only hangs over the outer sides.
 */
public class PartyTableBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(0, 0, 0, 16, 16, 16);

    public PartyTableBlock(Settings settings) {
        super(settings);
        BlockState state = this.getDefaultState();
        for (Direction side : Direction.Type.HORIZONTAL) state = state.with(joined(side), false);
        this.setDefaultState(state);
    }

    private static BooleanProperty joined(Direction side) {
        return ConnectingBlock.FACING_PROPERTIES.get(side);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        for (Direction side : Direction.Type.HORIZONTAL) builder.add(joined(side));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = this.getDefaultState();
        for (Direction side : Direction.Type.HORIZONTAL) {
            state = state.with(joined(side), ctx.getWorld().getBlockState(ctx.getBlockPos().offset(side)).isOf(this));
        }
        return state;
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction.getAxis().isHorizontal() ? state.with(joined(direction), neighborState.isOf(this)) : state;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
