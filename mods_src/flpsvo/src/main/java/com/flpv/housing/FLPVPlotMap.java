package com.flpv.housing;

import com.flpv.FLPV;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.function.BiPredicate;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

final class FLPVPlotMap {
   static final int QUIET = 18;
   int y;
   int h;
   String cells = "";
   private transient BlockState[] states;
   private transient int[] numbers;

   static FLPVPlotMap take(LevelChunk var0, int var1, int var2, BiPredicate<BlockPos, BlockState> var3) {
      FLPVPlotMap var4 = new FLPVPlotMap();
      var4.y = Math.max(var0.getMinBuildHeight(), var1);
      var4.h = Math.min(var0.getMaxBuildHeight() - 1, var2) - var4.y + 1;
      HashMap var5 = new HashMap();
      ListTag var6 = new ListTag();
      int[] var7 = new int[Math.max(0, var4.h) * 256];
      MutableBlockPos var8 = new MutableBlockPos();

      for (int var9 = 0; var9 < var7.length; var9++) {
         BlockState var10 = var0.getBlockState(var4.cell(var0, var9, var8));
         if (!var10.isAir() && var3.test(var8, var10)) {
            var10 = Blocks.AIR.defaultBlockState();
         }

         Integer var11 = (Integer)var5.get(var10);
         if (var11 == null) {
            var5.put(var10, var11 = var6.size());
            var6.add(NbtUtils.writeBlockState(var10));
         }

         var7[var9] = var11;
      }

      CompoundTag var13 = new CompoundTag();
      var13.put("p", var6);
      var13.putIntArray("c", var7);
      ByteArrayOutputStream var14 = new ByteArrayOutputStream();

      try {
         NbtIo.writeCompressed(var13, var14);
      } catch (IOException var12) {
         throw new IllegalStateException(var12);
      }

      var4.cells = Base64.getEncoder().encodeToString(var14.toByteArray());
      return var4;
   }

   private MutableBlockPos cell(LevelChunk var1, int var2, MutableBlockPos var3) {
      return var3.set(var1.getPos().getMinBlockX() + (var2 & 15), this.y + (var2 >> 8), var1.getPos().getMinBlockZ() + (var2 >> 4 & 15));
   }

   boolean holds(int var1) {
      return var1 >= this.y && var1 < this.y + this.h;
   }

   private void open(ServerLevel var1) {
      if (this.numbers == null) {
         try {
            CompoundTag var2 = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(this.cells)));
            ListTag var3 = var2.getList("p", 10);
            this.states = new BlockState[var3.size()];

            for (int var4 = 0; var4 < this.states.length; var4++) {
               BlockState var5 = NbtUtils.readBlockState(var1.holderLookup(Registries.BLOCK), var3.getCompound(var4));
               this.states[var4] = var5.is(Blocks.AIR) && !"minecraft:air".equals(var3.getCompound(var4).getString("Name")) ? null : var5;
            }

            this.numbers = var2.getIntArray("c");
         } catch (RuntimeException | IOException var6) {
            FLPV.LOGGER.error("[Housing] the saved map of a plot cannot be read", var6);
            this.states = new BlockState[0];
            this.numbers = new int[0];
         }
      }
   }

   int restore(ServerLevel var1, LevelChunk var2, LongPredicate var3, int var4) {
      this.open(var1);
      int var5 = 0;
      MutableBlockPos var6 = new MutableBlockPos();

      for (int var7 = 0; var7 < this.numbers.length && var5 < var4; var7++) {
         BlockState var8 = this.states[this.numbers[var7]];
         if (var8 != null && var2.getBlockState(this.cell(var2, var7, var6)) != var8 && !var3.test(var6.asLong())) {
            if (var2.getBlockEntity(var6) instanceof Container var9) {
               var9.clearContent();
            }

            var1.setBlock(var6, var8, 18);
            var5++;
         }
      }

      BoundingBox var11 = new BoundingBox(
         var2.getPos().getMinBlockX(), this.y, var2.getPos().getMinBlockZ(), var2.getPos().getMaxBlockX(), this.y + this.h - 1, var2.getPos().getMaxBlockZ()
      );
      var1.getBlockTicks().clearArea(var11);
      var1.getFluidTicks().clearArea(var11);

      for (FallingBlockEntity var13 : var1.getEntitiesOfClass(FallingBlockEntity.class, AABB.of(var11))) {
         var13.discard();
      }

      return var5;
   }
}
