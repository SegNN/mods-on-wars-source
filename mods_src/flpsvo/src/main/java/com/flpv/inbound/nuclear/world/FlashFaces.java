package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.nuclear.flash.FlashMarks;
import com.flpv.inbound.nuclear.model.WorldNoise;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class FlashFaces {
   private static final Direction[] DIRECTIONS = Direction.values();
   private static final int[] NONE = new int[0];

   private FlashFaces() {
   }

   static int[] chars(RuinContext.Grid var0, RuinPlanner.Sections var1) {
      Detonation var2 = var0.ctx().d;
      Vec3 var3 = var2.burst();
      ChunkShot var4 = var0.at(0, 0);
      int var5 = var4.x << 4;
      int var6 = var4.z << 4;
      Vec3 var7 = new Vec3(
         Mth.clamp(var3.x, var5, var5 + 16), Mth.clamp(var3.y, var4.minY, var4.maxY()), Mth.clamp(var3.z, var6, var6 + 16)
      );
      double var8 = var2.fluence(var7);
      if (!FlashChar.possible(var8, 1)) {
         return NONE;
      } else {
         boolean var10 = FlashChar.possible(var8, 2);
         Blast.PropsView var11 = var0.view();
         WorldNoise var12 = var0.ctx().noise;
         IntArrayList var13 = new IntArrayList();

         for (int var14 = 0; var14 < var4.sections; var14++) {
            if (var4.mayHave(var14, var2x -> burns(var11.get(var2x), var10))) {
               int var15 = var4.minY + (var14 << 4);

               for (int var16 = var15; var16 < var15 + 16; var16++) {
                  for (int var17 = 0; var17 < 16; var17++) {
                     for (int var18 = 0; var18 < 16; var18++) {
                        BlockState var19 = var4.get(var18, var16, var17);
                        Blast.Props var20 = var11.get(var19);
                        if (burns(var20, var10) && var1.get(var18, var16, var17) == var19) {
                           faces(var0, var4, var11, var12, var2, var3, var20, var18, var16, var17, var5 + var18, var6 + var17, var13);
                        }
                     }
                  }
               }
            }
         }

         return FlashMarks.strongest(var13.toIntArray(), 4096);
      }
   }

   private static boolean burns(Blast.Props var0, boolean var1) {
      int var2 = var0.flashMaterial();
      return var2 == 1 || var1 && var2 == 2;
   }

   private static void faces(
      RuinContext.Grid var0,
      ChunkShot var1,
      Blast.PropsView var2,
      WorldNoise var3,
      Detonation var4,
      Vec3 var5,
      Blast.Props var6,
      int var7,
      int var8,
      int var9,
      int var10,
      int var11,
      IntArrayList var12
   ) {
      int var13 = var6.flashMaterial();

      for (Direction var17 : DIRECTIONS) {
         double var18 = FlashChar.incidence(var5, var10, var8, var11, var17);
         if (!(var18 <= 0.0)) {
            Vec3 var20 = FlashChar.front(var10, var8, var11, var17);
            double var21 = var4.fluence(var20) * var18;
            if (FlashChar.possible(var21, var13)
               && !covered(var0, var1, var2, var7 + var17.getStepX(), var8 + var17.getStepY(), var9 + var17.getStepZ())
               && var0.sees(var20)) {
               double var23 = FlashChar.saturated(var21, var13) ? 0.0 : FlashChar.chance(var3, var10, var8, var11, var17);
               int var25 = FlashChar.level(var21, var13, var23);
               if (var25 > 0) {
                  var12.add(FlashChar.mark(FlashChar.key(var7, var8, var9, var17), var25, var6.flashHash()));
               }
            }
         }
      }
   }

   private static boolean covered(RuinContext.Grid var0, ChunkShot var1, Blast.PropsView var2, int var3, int var4, int var5) {
      if (var4 >= var1.minY && var4 < var1.maxY()) {
         ChunkShot var6 = var1;
         if (var3 < 0 || var3 > 15 || var5 < 0 || var5 > 15) {
            var6 = var0.at(var3 >> 4, var5 >> 4);
            if (var6 == null) {
               return false;
            }
         }

         return var2.get(var6.get(var3 & 15, var4, var5 & 15)).full();
      } else {
         return false;
      }
   }
}
