package com.flpv.inbound.client.fx;

import com.flpv.inbound.nuclear.model.BlastLitter;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FrontLitter {
   static final double PER_M2 = 0.8;
   static final int MAX = 900;
   static final float CLUMP_MIN = 0.6F;
   static final float CLUMP_MAX = 1.0F;
   static final double REACH = 128.0;
   static final double TEAR_MAX = 300.0;
   private static final Fragments.Wind CALM = (var0, var2, var4, var6) -> {
      var6[0] = 0.0;
      var6[1] = 0.0;
      var6[2] = 0.0;
   };

   private FrontLitter() {
   }

   public static void reset() {
      FrontDust.reset();
   }

   static double[] tearRing(ChemicalFront var0, double var1, double var3) {
      double var5 = Math.max(var1, 0.5);
      double var7 = 0.0;

      double var9;
      for (var9 = 0.0; var5 <= 300.0; var5 += 0.5) {
         if (tears(var0, var5, var3)) {
            if (var7 == 0.0) {
               var7 = var5;
            }

            var9 = var5;
         }
      }

      return new double[]{var7, var9};
   }

   static double tearRange(ChemicalFront var0, double var1, double var3) {
      return tearRing(var0, var1, var3)[1];
   }

   private static boolean tears(ChemicalFront var0, double var1, double var3) {
      double var5 = Math.hypot(var1, var3);
      return BlastLitter.tearsCover(var0.kpa(var5), along(var1, var5));
   }

   static double along(double var0, double var2) {
      return var2 <= 0.0 ? 1.0 : var0 / var2 * (var0 / var2);
   }

   static double[] launch(double var0, double var2) {
      double var4 = var0 / Math.sqrt(1.0 + var2 * var2);
      return new double[]{var4, var2 * var4};
   }

   static void spawn(ClientLevel var0, Vec3 var1, @Nullable ChemicalFront var2, double var3, double var5, RandomSource var7) {
      if (var2 != null) {
         double[] var8 = tearRing(var2, Math.max(var3, 1.0), var5);
         double var9 = var8[0];
         double var11 = var8[1];
         if (var11 > var9) {
            Vec3 var13 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            if (!(Math.hypot(var13.x - var1.x, var13.z - var1.z) > var11 + 128.0)) {
               int var14 = Math.min(Fragments.share(900), (int)Math.round((Math.PI * 4.0 / 5.0) * (var11 * var11 - var9 * var9)));
               FrontDust.spawn(var0, var1, var2, var9, var11, var5);
               double var15 = Fragments.terminal(Fragments.Kind.LEAF, 0.0, 0.0);
               MutableBlockPos var17 = new MutableBlockPos();
               double var18 = var1.y - Math.max(0.0, var5);

               for (int var20 = 0; var20 < var14; var20++) {
                  double var21 = Math.sqrt(var9 * var9 + var7.nextDouble() * (var11 * var11 - var9 * var9));
                  double var23 = var7.nextDouble() * (float) (Math.PI * 2);
                  double var25 = Math.cos(var23);
                  double var27 = Math.sin(var23);
                  double var29 = var1.x + var25 * var21;
                  double var31 = var1.z + var27 * var21;
                  if (!(Math.hypot(var13.x - var29, var13.z - var31) > 128.0)) {
                     int var33 = Mth.floor(var29);
                     int var34 = Mth.floor(var31);
                     LevelChunk var35 = var0.getChunkSource().getChunk(var33 >> 4, var34 >> 4, false);
                     if (var35 != null) {
                        int var36 = var35.getHeight(Types.MOTION_BLOCKING, var33 & 15, var34 & 15);
                        BlockState var37 = var35.getBlockState(var17.set(var33, var36 + 1, var34));
                        BlockState var38 = var35.getBlockState(var17.set(var33, var36, var34));
                        boolean var39 = !var37.isAir() && var37.canBeReplaced() && var37.getFluidState().isEmpty();
                        boolean var40 = var38.is(BlockTags.LEAVES);
                        if (var39 || var40 || var38.is(BlockTags.DIRT)) {
                           BlockState var41 = var39 ? var37 : (var38.is(Blocks.GRASS_BLOCK) ? Blocks.GRASS.defaultBlockState() : var38);
                           var17.set(var33, var39 ? var36 + 1 : var36, var34);
                           double var42 = var36 + (var39 ? 1.2 : 1.05);
                           double var44 = var42 - var1.y;
                           double var46 = Math.sqrt(var21 * var21 + var44 * var44);
                           double var48 = !var40 && !(var42 > var18 + 2.0) ? along(var21, Math.hypot(var21, Math.max(0.0, var5))) : 1.0;
                           double var50 = var2.kpa(var46);
                           if (BlastLitter.tearsCover(var50, var48)) {
                              double var52 = BlastLitter.kick(
                                    BlastModel.windSpeed(var50) * Math.sqrt(var48), BlastModel.chemicalPhaseSeconds(var46, var2.tntKg, var2.surface), var15
                                 )
                                 / 20.0;
                              double var54 = 0.35 + 0.35 * var7.nextDouble();
                              double[] var56 = launch(var52, var54);
                              int var57 = (int)Math.ceil(20.0 * var2.arrivalSeconds(var46));
                              if (var57 <= 40) {
                                 float var58 = 0.6F + 0.39999998F * var7.nextFloat();
                                 Fragments.torn(
                                    var0,
                                    var41,
                                    var17.immutable(),
                                    Fragments.Kind.LEAF,
                                    var29,
                                    var42,
                                    var31,
                                    var25 * var56[0],
                                    var56[1],
                                    var27 * var56[0],
                                    var58,
                                    CALM,
                                    var57,
                                    false
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
