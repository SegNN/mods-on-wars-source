package com.flpv.block;

import com.flpv.data.StructureCollisionShapeIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class StructureCollisionBlock extends Block {
   public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
   public static final EnumProperty<StructureCollisionBlock.Size> SIZE = EnumProperty.create("size", StructureCollisionBlock.Size.class);
   public static final EnumProperty<StructureCollisionBlock.Segment> SEGMENT = EnumProperty.create("segment", StructureCollisionBlock.Segment.class);
   public static final EnumProperty<StructureCollisionBlock.Segment> CROSS_SEGMENT = EnumProperty.create(
      "cross_segment", StructureCollisionBlock.Segment.class
   );

   public StructureCollisionBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(AXIS, Axis.X))
                  .setValue(SIZE, StructureCollisionBlock.Size.WALL))
               .setValue(SEGMENT, StructureCollisionBlock.Segment.MIDDLE))
            .setValue(CROSS_SEGMENT, StructureCollisionBlock.Segment.MIDDLE)
      );
   }

   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      VoxelShape var5 = StructureCollisionShapeIndex.shapeFor(var2, var3);
      if (!var5.isEmpty()) {
         return var5;
      } else {
         return var1.getValue(SIZE) == StructureCollisionBlock.Size.MODEL ? Shapes.empty() : traceShapeFor(var1);
      }
   }

   public VoxelShape getCollisionShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      VoxelShape var5 = StructureCollisionShapeIndex.shapeFor(var2, var3);
      if (!var5.isEmpty()) {
         return var5;
      } else if (var1.getValue(SIZE) == StructureCollisionBlock.Size.MODEL) {
         return Shapes.empty();
      } else {
         return isThrownProjectile(var4) ? traceShapeFor(var1) : collisionShapeFor(var1);
      }
   }

   public boolean propagatesSkylightDown(BlockState var1, BlockGetter var2, BlockPos var3) {
      return true;
   }

   public int getLightBlock(BlockState var1, BlockGetter var2, BlockPos var3) {
      return 0;
   }

   public void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      super.onRemove(var1, var2, var3, var4, var5);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{AXIS, SIZE, SEGMENT, CROSS_SEGMENT});
   }

   private static VoxelShape traceShapeFor(BlockState var0) {
      return shapeFor(var0, false);
   }

   private static VoxelShape collisionShapeFor(BlockState var0) {
      return shapeFor(var0, true);
   }

   private static VoxelShape shapeFor(BlockState var0, boolean var1) {
      StructureCollisionBlock.Size var2 = (StructureCollisionBlock.Size)var0.getValue(SIZE);
      if (var2 == StructureCollisionBlock.Size.MODEL) {
         return Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
      } else {
         StructureCollisionBlock.Segment var3 = (StructureCollisionBlock.Segment)var0.getValue(SEGMENT);
         StructureCollisionBlock.Segment var4 = (StructureCollisionBlock.Segment)var0.getValue(CROSS_SEGMENT);
         boolean var5 = var0.getValue(AXIS) == Axis.Z;
         double var6 = lengthMin(var2, var3);
         double var8 = lengthMax(var2, var3);
         double var10 = depthMin(var2, var4);
         double var12 = depthMax(var2, var4);
         double var14 = height(var2, var1);
         return var5 ? Block.box(var10, 0.0, var6, var12, var14, var8) : Block.box(var6, 0.0, var10, var8, var14, var12);
      }
   }

   private static double lengthMin(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      return switch (var1) {
         case START -> lengthStartMin(var0);
         default -> 0.0;
      };
   }

   private static double lengthMax(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      return switch (var1) {
         case END -> lengthEndMax(var0);
         default -> 16.0;
      };
   }

   private static double lengthStartMin(StructureCollisionBlock.Size var0) {
      return switch (var0) {
         case LOW -> 10.0;
         case TALL -> 15.0;
         case AMMO -> 6.0;
         default -> 12.0;
      };
   }

   private static double lengthEndMax(StructureCollisionBlock.Size var0) {
      return switch (var0) {
         case LOW -> 6.0;
         case TALL -> 1.0;
         case AMMO -> 10.0;
         default -> 4.0;
      };
   }

   private static double depthMin(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      if (var0 == StructureCollisionBlock.Size.AMMO) {
         return var1 == StructureCollisionBlock.Segment.START ? 5.5 : 0.0;
      } else {
         return var0 == StructureCollisionBlock.Size.TALL ? 0.0 : 4.5;
      }
   }

   private static double depthMax(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      if (var0 == StructureCollisionBlock.Size.AMMO) {
         return var1 == StructureCollisionBlock.Segment.END ? 10.5 : 16.0;
      } else {
         return var0 == StructureCollisionBlock.Size.TALL ? 16.0 : 11.5;
      }
   }

   private static double height(StructureCollisionBlock.Size var0, boolean var1) {
      return switch (var0) {
         case TALL -> 32.0;
         case AMMO -> 49.0;
         default -> 21.0;
      };
   }

   private static boolean isThrownProjectile(CollisionContext var0) {
      if (!(var0 instanceof EntityCollisionContext var1)) {
         return false;
      } else {
         Entity var2 = var1.getEntity();
         return var2 instanceof Projectile || var2 != null && var2.getClass().getName().startsWith("com.flpv.explosives.entity.");
      }
   }

   private static boolean isTaczBullet(CollisionContext var0) {
      if (!(var0 instanceof EntityCollisionContext var1)) {
         return false;
      } else {
         Entity var2 = var1.getEntity();
         return var2 != null && var2.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet");
      }
   }

   public static enum Segment implements StringRepresentable {
      START("start"),
      MIDDLE("middle"),
      END("end");

      private final String name;

      private Segment(String var3) {
         this.name = var3;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public static enum Size implements StringRepresentable {
      LOW("low"),
      WALL("wall"),
      TALL("tall"),
      AMMO("ammo"),
      MODEL("model");

      private final String name;

      private Size(String var3) {
         this.name = var3;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
