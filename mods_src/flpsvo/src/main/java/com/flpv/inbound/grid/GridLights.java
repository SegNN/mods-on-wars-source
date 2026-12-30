package com.flpv.inbound.grid;

import com.flpv.inbound.registry.ModBlocks;
import com.google.common.collect.UnmodifiableIterator;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jetbrains.annotations.Nullable;

public final class GridLights {
   private static volatile Map<BlockState, BlockState> toUnlit;
   private static volatile Map<BlockState, BlockState> toLit;
   private static volatile Set<BlockState> notInPlace;

   private GridLights() {
   }

   private static void init() {
      if (toUnlit == null) {
         IdentityHashMap<BlockState, BlockState> var0 = new IdentityHashMap<>();
         IdentityHashMap<BlockState, BlockState> var1 = new IdentityHashMap<>();
         Set<BlockState> var2 = Collections.newSetFromMap(new IdentityHashMap<>());

         for (ModBlocks.UnlitPair var4 : ModBlocks.UNLIT) {
            Block var5 = var4.lit().get();
            Block var6 = (Block)var4.unlit().get();
            UnmodifiableIterator var7 = var5.getStateDefinition().getPossibleStates().iterator();

            while (var7.hasNext()) {
               BlockState var8 = (BlockState)var7.next();
               var0.put(var8, copy(var8, var6.defaultBlockState()));
            }

            var7 = var6.getStateDefinition().getPossibleStates().iterator();

            while (var7.hasNext()) {
               BlockState var10 = (BlockState)var7.next();
               var1.put(var10, copy(var10, var5.defaultBlockState()));
            }
         }

         var0.forEach((var1x, var2x) -> {
            if (!sameInWorld(var1x, var2x)) {
               var2.add(var1x);
            }
         });
         var1.forEach((var1x, var2x) -> {
            if (!sameInWorld(var1x, var2x)) {
               var2.add(var1x);
            }
         });
         notInPlace = var2;
         toLit = var1;
         toUnlit = var0;
      }
   }

   private static boolean sameInWorld(BlockState var0, BlockState var1) {
      EmptyBlockGetter var2 = EmptyBlockGetter.INSTANCE;

      for (Types var6 : Types.values()) {
         if (var6.isOpaque().test(var0) != var6.isOpaque().test(var1)) {
            return false;
         }
      }

      return !var0.hasBlockEntity()
         && !var1.hasBlockEntity()
         && var0.isAir() == var1.isAir()
         && var0.canOcclude() == var1.canOcclude()
         && var0.getFluidState().equals(var1.getFluidState())
         && var0.propagatesSkylightDown(var2, BlockPos.ZERO) == var1.propagatesSkylightDown(var2, BlockPos.ZERO)
         && var0.getLightBlock(var2, BlockPos.ZERO) == var1.getLightBlock(var2, BlockPos.ZERO)
         && var0.useShapeForLightOcclusion() == var1.useShapeForLightOcclusion()
         && var0.getCollisionShape(var2, BlockPos.ZERO).toAabbs().equals(var1.getCollisionShape(var2, BlockPos.ZERO).toAabbs())
         && var0.getShape(var2, BlockPos.ZERO).toAabbs().equals(var1.getShape(var2, BlockPos.ZERO).toAabbs())
         && var0.getOcclusionShape(var2, BlockPos.ZERO).toAabbs().equals(var1.getOcclusionShape(var2, BlockPos.ZERO).toAabbs());
   }

   public static boolean inPlace(BlockState var0) {
      init();
      return !notInPlace.contains(var0);
   }

   public static boolean isLit(BlockState var0) {
      init();
      return toUnlit.containsKey(var0);
   }

   public static boolean isUnlit(BlockState var0) {
      init();
      return toLit.containsKey(var0);
   }

   @Nullable
   public static BlockState unlit(BlockState var0) {
      init();
      return toUnlit.get(var0);
   }

   @Nullable
   public static BlockState lit(BlockState var0) {
      init();
      return toLit.get(var0);
   }

   @Nullable
   public static BlockState toward(BlockState var0, boolean var1) {
      return var1 ? unlit(var0) : lit(var0);
   }

   public static boolean needs(BlockState var0, boolean var1) {
      return var1 ? isLit(var0) : isUnlit(var0);
   }

   private static BlockState copy(BlockState var0, BlockState var1) {
      for (Property var3 : var0.getProperties()) {
         if (var1.hasProperty(var3)) {
            var1 = with(var1, var3, var0);
         }
      }

      return var1;
   }

   private static <T extends Comparable<T>> BlockState with(BlockState var0, Property<T> var1, BlockState var2) {
      return (BlockState)var0.setValue(var1, var2.getValue(var1));
   }
}
