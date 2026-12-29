package com.irondrone.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class PropBlock extends HorizontalDirectionalBlock {
    public final Prop prop;
    private final VoxelShape[] lower = new VoxelShape[4];
    private final VoxelShape[] upper = new VoxelShape[4];
    private final MapCodec<PropBlock> codec;

    public PropBlock(Prop prop, Properties properties) {
        super(properties);
        this.prop = prop;
        this.codec = simpleCodec(p -> new PropBlock(prop, p));
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
        double[] b = prop.box;

        for (Direction facing : Plane.HORIZONTAL) {
            int quarters = Math.floorMod((int)(facing.toYRot() / 90.0F) - 2 + prop.turn / 90, 4);
            this.lower[facing.get2DDataValue()] = turned(b[0], Math.min(b[1], 16.0), b[2], b[3], Math.min(b[4], 16.0), b[5], quarters);
            this.upper[facing.get2DDataValue()] = b[4] > 16.0 ? turned(b[0], 0.0, b[2], b[3], b[4] - 16.0, b[5], quarters) : Shapes.empty();
        }
    }

    private static VoxelShape turned(double x0, double y0, double z0, double x1, double y1, double z1, int quarters) {
        for (int k = 0; k < quarters; k++) {
            double nx0 = 16.0 - z1;
            double nx1 = 16.0 - z0;
            z0 = x0;
            z1 = x1;
            x0 = nx0;
            x1 = nx1;
        }

        return y1 > y0 ? Block.box(x0, y0, z0, x1, y1, z1) : Shapes.empty();
    }

    protected VoxelShape shape(BlockState state, boolean upperHalf) {
        return (upperHalf ? this.upper : this.lower)[((Direction)state.getValue(FACING)).get2DDataValue()];
    }

    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape(state, false);
    }

    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return this.codec;
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
