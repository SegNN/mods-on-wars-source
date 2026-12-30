package com.flpv.client.atmo;

import com.flpv.client.BlastFx;
import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Vector3f;

final class FLPVGlowLights {
   static final int MAX = 8;
   static final int STRIDE = 8;
   private static final double FAR = 420.0;
   private static final float[] DATA = new float[64];
   private static final double[] SCORE = new double[8];
   private static final int[] PICK = new int[8];
   private static final Map<Long, FLPVGlowLights.Seen> SEEN = new HashMap<>();
   private static final double[][] RAYS = new double[][]{
      {0.0, 0.3, 0.0}, {0.0, 2.5, 0.0}, {0.0, 5.0, 0.0}, {2.0, 1.2, 0.0}, {-2.0, 1.2, 0.0}, {0.0, 1.2, 2.0}, {0.0, 1.2, -2.0}
   };

   private FLPVGlowLights() {
   }

   private static float seen(Vec3 var0, double var1, double var3, double var5) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.level != null && var7.player != null) {
         long var8 = System.currentTimeMillis();
         if (SEEN.size() > 48) {
            SEEN.values().removeIf(var2 -> var8 - var2.used > 1500L);
         }

         FLPVGlowLights.Seen var10 = SEEN.computeIfAbsent(
            BlockPos.asLong(Mth.floor(var1 / 2.0), Mth.floor(var3 / 2.0), Mth.floor(var5 / 2.0)), var0x -> new FLPVGlowLights.Seen()
         );
         if (var8 - var10.used > 1500L) {
            var10.now = -1.0F;
         }

         if (var10.now < 0.0F || var8 - var10.at > 120L) {
            var10.at = var8;
            int var11 = 0;

            for (double[] var15 : RAYS) {
               if (clear(var7, var0, new Vec3(var1 + var15[0], var3 + var15[1], var5 + var15[2]))) {
                  var11++;
               }
            }

            boolean var16 = var7.level.canSeeSky(BlockPos.containing(var0));
            var10.want = var11 > 0 ? 0.45F + 0.55F * Math.min(1.0F, var11 / 3.0F) : (var16 ? 0.25F : 0.0F);
         }

         var10.now = var10.now < 0.0F ? var10.want : var10.now + (var10.want - var10.now) * (1.0F - (float)Math.exp(-Math.min(200L, var8 - var10.used) / 80.0));
         var10.used = var8;
         return var10.now;
      } else {
         return 1.0F;
      }
   }

   private static boolean clear(Minecraft var0, Vec3 var1, Vec3 var2) {
      double var3 = var1.distanceTo(var2);
      if (var3 < 1.5) {
         return true;
      } else {
         Vec3 var5 = var3 > 160.0 ? var1.add(var2.subtract(var1).scale(160.0 / var3)) : var2;
         BlockHitResult var6 = var0.level.clip(new ClipContext(var1, var5, Block.VISUAL, Fluid.NONE, var0.player));
         return var6.getType() == Type.MISS || var6.getLocation().distanceTo(var5) < 1.2;
      }
   }

   static float[] frame(Camera var0, float var1, int[] var2) {
      var2[0] = 0;
      List<double[]> var3 = IvfFleet.glowLights();
      List<double[]> var4 = BlastFx.lights();
      if (!var4.isEmpty()) {
         var3 = new ArrayList<>(var3);
         var3.addAll(var4);
      }

      if (var3.isEmpty()) {
         return null;
      } else {
         Vec3 var5 = var0.getPosition();
         Vector3f var6 = var0.getLookVector();
         Vector3f var7 = var0.getLeftVector();
         Vector3f var8 = var0.getUpVector();
         int var9 = 0;

         for (int var10 = 0; var10 < var3.size(); var10++) {
            double[] var11 = (double[])var3.get(var10);
            if (var11.length >= 8) {
               double var12 = var11[0] - var5.x;
               double var14 = var11[1] - var5.y;
               double var16 = var11[2] - var5.z;
               double var18 = var12 * var12 + var14 * var14 + var16 * var16;
               if (!(var18 > 176400.0)) {
                  double var20 = -(var12 * var6.x() + var14 * var6.y() + var16 * var6.z());
                  double var22 = var11[3];
                  if (!(var20 > var22)) {
                     double var24 = Math.max(var11[4], Math.max(var11[5], var11[6]));
                     if (!(var24 < 0.02)) {
                        double var26 = var24 * (var22 + 6.0 * var11[7]) / (var18 + 36.0);
                        int var28 = var9;
                        if (var9 == 8) {
                           if (var26 <= SCORE[7]) {
                              continue;
                           }

                           var28 = 7;
                        } else {
                           var9++;
                        }

                        while (var28 > 0 && SCORE[var28 - 1] < var26) {
                           SCORE[var28] = SCORE[var28 - 1];
                           PICK[var28] = PICK[var28 - 1];
                           var28--;
                        }

                        SCORE[var28] = var26;
                        PICK[var28] = var10;
                     }
                  }
               }
            }
         }

         if (var9 == 0) {
            return null;
         } else {
            for (int var29 = 0; var29 < var9; var29++) {
               double[] var31 = (double[])var3.get(PICK[var29]);
               double var32 = var31[0] - var5.x;
               double var33 = var31[1] - var5.y;
               double var34 = var31[2] - var5.z;
               float var35 = var1 * seen(var5, var31[0], var31[1], var31[2]);
               int var19 = var29 * 8;
               DATA[var19] = (float)(-(var32 * var7.x() + var33 * var7.y() + var34 * var7.z()));
               DATA[var19 + 1] = (float)(var32 * var8.x() + var33 * var8.y() + var34 * var8.z());
               DATA[var19 + 2] = (float)(-(var32 * var6.x() + var33 * var6.y() + var34 * var6.z()));
               DATA[var19 + 3] = (float)var31[3];
               DATA[var19 + 4] = (float)(var31[4] * var35);
               DATA[var19 + 5] = (float)(var31[5] * var35);
               DATA[var19 + 6] = (float)(var31[6] * var35);
               DATA[var19 + 7] = (float)var31[7];
            }

            for (int var30 = var9 * 8; var30 < DATA.length; var30++) {
               DATA[var30] = 0.0F;
            }

            var2[0] = var9;
            return DATA;
         }
      }
   }

   private static final class Seen {
      float now = -1.0F;
      float want;
      long at;
      long used;
   }
}
