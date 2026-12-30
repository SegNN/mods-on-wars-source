package ivf.forge.aircraft.airfield;

import ivf.aircraft.airfield.Papi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PapiBlock extends AirfieldBlocks {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty SETTING = IntegerProperty.create("setting", 0, 3);
   private static final VoxelShape[] SHAPES = new VoxelShape[4];

   PapiBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(SETTING, 3));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, SETTING});
   }

   @Override
   VoxelShape shape(BlockState state) {
      return SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   @Override
   AirfieldSites.Site site(BlockPos pos, BlockState state) {
      return new AirfieldSites.Site(pos, AirfieldSites.Kind.PAPI, course((Direction)state.getValue(FACING)), (Integer)state.getValue(SETTING));
   }

   public BlockState getStateForPlacement(BlockPlaceContext c) {
      Direction facing = c.getHorizontalDirection().getOpposite();
      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(SETTING, fromRow(c.getLevel(), c.getClickedPos(), facing));
   }

   static int fromRow(Level level, BlockPos pos, Direction facing) {
      Direction along = facing.getClockWise();

      for (int k = 1; k <= 12; k++) {
         for (int side : new int[]{1, -1}) {
            BlockPos at = pos.relative(along, k * side);
            BlockState s = level.getBlockState(at);
            if (s.getBlock() instanceof PapiBlock && s.getValue(FACING) == facing) {
               BlockState beyond = findUnit(level, at, along, side, facing);
               boolean away = beyond == null || (Integer)beyond.getValue(SETTING) > (Integer)s.getValue(SETTING);
               return Papi.besides((Integer)s.getValue(SETTING), away);
            }
         }
      }

      return 3;
   }

   private static BlockState findUnit(Level level, BlockPos from, Direction along, int side, Direction facing) {
      for (int k = 1; k <= 12; k++) {
         BlockState s = level.getBlockState(from.relative(along, k * side));
         if (s.getBlock() instanceof PapiBlock && s.getValue(FACING) == facing) {
            return s;
         }
      }

      return null;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!player.getItemInHand(hand).isEmpty()) {
         return InteractionResult.PASS;
      } else {
         int setting = player.isShiftKeyDown() ? (Integer)state.getValue(SETTING) : Papi.next((Integer)state.getValue(SETTING));
         if (!level.isClientSide) {
            if (setting != (Integer)state.getValue(SETTING)) {
               level.setBlock(pos, (BlockState)state.setValue(SETTING, setting), 3);
            }

            player.displayClientMessage(Component.translatable("airfield.ivf.papi.setting", new Object[]{Papi.LABELS[setting], "ABCD".charAt(setting)}), true);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   static {
      for (Direction d : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
         VoxelShape s = switch (d) {
            case NORTH -> Shapes.or(
               box(0.0, 6.0, 3.0, 16.0, 13.0, 12.0), new VoxelShape[]{box(2.0, 0.0, 6.0, 5.0, 6.0, 10.0), box(11.0, 0.0, 6.0, 14.0, 6.0, 10.0)}
            );
            case SOUTH -> Shapes.or(
               box(0.0, 6.0, 4.0, 16.0, 13.0, 13.0), new VoxelShape[]{box(2.0, 0.0, 6.0, 5.0, 6.0, 10.0), box(11.0, 0.0, 6.0, 14.0, 6.0, 10.0)}
            );
            case WEST -> Shapes.or(
               box(3.0, 6.0, 0.0, 12.0, 13.0, 16.0), new VoxelShape[]{box(6.0, 0.0, 2.0, 10.0, 6.0, 5.0), box(6.0, 0.0, 11.0, 10.0, 6.0, 14.0)}
            );
            default -> Shapes.or(
               box(4.0, 6.0, 0.0, 13.0, 13.0, 16.0), new VoxelShape[]{box(6.0, 0.0, 2.0, 10.0, 6.0, 5.0), box(6.0, 0.0, 11.0, 10.0, 6.0, 14.0)}
            );
         };
         SHAPES[d.get2DDataValue()] = s;
      }
   }
}
