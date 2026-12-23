package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.EnumMap;
import java.util.Map;

/**
 * A party thing with a front: a chair, an arcade machine, bunting, a sign, a piece of slide. It looks at whoever places it.
 */
public class FacingPropBlock extends HorizontalFacingBlock {
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    /**
     * @param north its shape when it looks north
     */
    public FacingPropBlock(Settings settings, VoxelShape north) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(FACING, Direction.NORTH));
        VoxelShape shape = north;
        for (Direction side = Direction.NORTH; this.shapes.size() < 4; side = side.rotateYClockwise()) {
            this.shapes.put(side, shape);
            shape = turn(shape);
        }
    }

    // A quarter turn clockwise, seen from above
    private static VoxelShape turn(VoxelShape shape) {
        VoxelShape[] turned = {VoxelShapes.empty()};
        shape.forEachBox((x0, y0, z0, x1, y1, z1) -> turned[0] = VoxelShapes.union(turned[0], VoxelShapes.cuboid(1 - z1, y0, x0, 1 - z0, y1, x1)));
        return turned[0];
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.shapes.get(state.get(FACING));
    }
}
