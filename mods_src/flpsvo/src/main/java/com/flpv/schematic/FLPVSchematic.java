package com.flpv.schematic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVSchematic {
   public final String name;
   public final int sizeX;
   public final int sizeY;
   public final int sizeZ;
   private final BlockState[] palette;
   private final int[] blocks;
   private final Map<Long, CompoundTag> blockEntities;
   private final int nonAir;
   private int[] order;

   public FLPVSchematic(String var1, int var2, int var3, int var4, BlockState[] var5, int[] var6, Map<Long, CompoundTag> var7) {
      if (var2 > 0 && var3 > 0 && var4 > 0) {
         if ((long)var2 * var3 * var4 != var6.length) {
            throw new IllegalArgumentException("blocks length does not match the size");
         } else {
            this.name = var1;
            this.sizeX = var2;
            this.sizeY = var3;
            this.sizeZ = var4;
            this.palette = var5;
            this.blocks = var6;
            this.blockEntities = (Map<Long, CompoundTag>)(var7 == null ? new HashMap<>() : var7);
            int var8 = 0;

            for (int var12 : var6) {
               if (!var5[var12].isAir()) {
                  var8++;
               }
            }

            this.nonAir = var8;
         }
      } else {
         throw new IllegalArgumentException("empty schematic size");
      }
   }

   public int volume() {
      return this.blocks.length;
   }

   public int nonAirCount() {
      return this.nonAir;
   }

   public int index(int var1, int var2, int var3) {
      return (var2 * this.sizeZ + var3) * this.sizeX + var1;
   }

   public int xOf(int var1) {
      return var1 % this.sizeX;
   }

   public int zOf(int var1) {
      return var1 / this.sizeX % this.sizeZ;
   }

   public int yOf(int var1) {
      return var1 / (this.sizeX * this.sizeZ);
   }

   public BlockState state(int var1) {
      return this.palette[this.blocks[var1]];
   }

   public BlockState stateAt(int var1, int var2, int var3) {
      return this.palette[this.blocks[this.index(var1, var2, var3)]];
   }

   public int paletteSize() {
      return this.palette.length;
   }

   public BlockState paletteState(int var1) {
      return this.palette[var1];
   }

   public int paletteIndexAt(int var1) {
      return this.blocks[var1];
   }

   public CompoundTag blockEntityAt(int var1, int var2, int var3) {
      return this.blockEntities.get(BlockPos.asLong(var1, var2, var3));
   }

   public Map<Long, CompoundTag> blockEntities() {
      return this.blockEntities;
   }

   public synchronized int[] buildOrder() {
      if (this.order != null) {
         return this.order;
      } else {
         ArrayList<long[]> var1 = new ArrayList<>(this.nonAir);

         for (int var2 = 0; var2 < this.blocks.length; var2++) {
            BlockState var3 = this.palette[this.blocks[var2]];
            if (!var3.isAir()) {
               long var4 = this.yOf(var2);
               long var6 = var3.canOcclude() ? 0L : 1L;
               long var8 = var4 << 40 | var6 << 36 | var2 % (this.sizeX * this.sizeZ) & 268435455L;
               var1.add(new long[]{var8, var2});
            }
         }

         var1.sort((var0, var1x) -> Long.compare(var0[0], var1x[0]));
         int[] var10 = new int[var1.size()];

         for (int var11 = 0; var11 < var10.length; var11++) {
            var10[var11] = (int)var1.get(var11)[1];
         }

         this.order = var10;
         return this.order;
      }
   }

   public FLPVSchematic transformed(Rotation var1, Mirror var2) {
      if (var1 == Rotation.NONE && var2 == Mirror.NONE) {
         return this;
      } else {
         BlockState[] var3 = new BlockState[this.palette.length];

         for (int var4 = 0; var4 < this.palette.length; var4++) {
            var3[var4] = this.palette[var4].mirror(var2).rotate(var1);
         }

         boolean var17 = var1 == Rotation.CLOCKWISE_90 || var1 == Rotation.COUNTERCLOCKWISE_90;
         int var5 = var17 ? this.sizeZ : this.sizeX;
         int var6 = var17 ? this.sizeX : this.sizeZ;
         int[] var7 = new int[this.blocks.length];
         HashMap var8 = new HashMap();

         for (int var9 = 0; var9 < this.sizeY; var9++) {
            for (int var10 = 0; var10 < this.sizeZ; var10++) {
               for (int var11 = 0; var11 < this.sizeX; var11++) {
                  int var12 = var2 == Mirror.FRONT_BACK ? this.sizeX - 1 - var11 : var11;
                  int var13 = var2 == Mirror.LEFT_RIGHT ? this.sizeZ - 1 - var10 : var10;
                  int var14;
                  int var15;
                  switch (var1) {
                     case CLOCKWISE_90:
                        var14 = this.sizeZ - 1 - var13;
                        var15 = var12;
                        break;
                     case COUNTERCLOCKWISE_90:
                        var14 = var13;
                        var15 = this.sizeX - 1 - var12;
                        break;
                     case CLOCKWISE_180:
                        var14 = this.sizeX - 1 - var12;
                        var15 = this.sizeZ - 1 - var13;
                        break;
                     default:
                        var14 = var12;
                        var15 = var13;
                  }

                  var7[(var9 * var6 + var15) * var5 + var14] = this.blocks[this.index(var11, var9, var10)];
                  CompoundTag var16 = this.blockEntities.get(BlockPos.asLong(var11, var9, var10));
                  if (var16 != null) {
                     var8.put(BlockPos.asLong(var14, var9, var15), var16.copy());
                  }
               }
            }
         }

         return new FLPVSchematic(this.name, var5, this.sizeY, var6, var3, var7, var8);
      }
   }

   public static Rotation rotationOf(int var0) {
      return switch ((var0 % 4 + 4) % 4) {
         case 1 -> Rotation.CLOCKWISE_90;
         case 2 -> Rotation.CLOCKWISE_180;
         case 3 -> Rotation.COUNTERCLOCKWISE_90;
         default -> Rotation.NONE;
      };
   }
}
