package com.flpv.blood;

import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;

public final class BodyPose {
   private static final int[] OURS = new int[]{1, 0, 5, 4, 3, 2};
   private static final float[][] PIVOT = new float[][]{{0.0F, -6.0F}, {0.0F, 4.0F}, {0.0F, -6.0F}, {0.0F, -6.0F}, {-1.0F, -4.0F}, {1.0F, -4.0F}};
   private static final float[][] BOX = new float[][]{
      {-4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F},
      {-4.0F, -8.0F, -4.0F, 4.0F, 0.0F, 4.0F},
      {-2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F},
      {-2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F},
      {-1.0F, -2.0F, -2.0F, 3.0F, 10.0F, 2.0F},
      {-3.0F, -2.0F, -2.0F, 1.0F, 10.0F, 2.0F}
   };
   private static final float[][] FLAT = new float[][]{{0.0F, 0.0F}, {0.0F, -0.55F}, {-0.1F, 0.75F}, {0.1F, 0.75F}, {-0.35F, 0.13F}, {0.35F, 0.13F}};
   private static final float FLAT_LIFT = 0.2F;
   private static final float S = 0.70710677F;

   private BodyPose() {
   }

   public static BodyPose.Hit cast(RagdollTransform[] var0, Vec3 var1, Vec3 var2, Vec3 var3, float var4) {
      Vec3 var5 = var3.subtract(var2);
      double var6 = var5.length();
      if (var6 < 1.0E-6) {
         return null;
      } else {
         BodyPose.Hit var8 = null;
         Quaternionf var9 = new Quaternionf();
         Vector3d var10 = new Vector3d();
         Vector3d var11 = new Vector3d();

         for (int var12 = 0; var12 < 6; var12++) {
            double var13;
            double var15;
            double var17;
            if (var0 == null) {
               var13 = FLAT[var12][0];
               var15 = 0.2F;
               var17 = FLAT[var12][1];
               var9.set(-0.70710677F, 0.0F, 0.0F, 0.70710677F);
            } else {
               RagdollTransform var19 = var12 < var0.length ? var0[var12] : null;
               if (var19 == null || var19.position == null || var19.rotation == null) {
                  continue;
               }

               var13 = var19.position.x;
               var15 = var19.position.y;
               var17 = var19.position.z;
               var9.set(var19.rotation.x, var19.rotation.y, var19.rotation.z, var19.rotation.w);
            }

            var9.conjugate();
            var10.set(var2.x - var1.x - var13, var2.y - var1.y - var15, var2.z - var1.z - var17);
            var11.set(var5.x / var6, var5.y / var6, var5.z / var6);
            var9.transform(var10);
            var9.transform(var11);
            double var51 = -var10.x * 16.0 - PIVOT[var12][0];
            double var21 = -var10.y * 16.0 - PIVOT[var12][1];
            double var23 = var10.z * 16.0;
            double var25 = -var11.x;
            double var27 = -var11.y;
            double var29 = var11.z;
            float[] var31 = BOX[var12];
            double var32 = -1.0E9;
            double var34 = 1.0E9;
            int var36 = -1;
            int var37 = -1;

            for (int var38 = 0; var38 < 3 && var32 <= var34; var38++) {
               double var39 = var38 == 0 ? var51 : (var38 == 1 ? var21 : var23);
               double var41 = var38 == 0 ? var25 : (var38 == 1 ? var27 : var29);
               double var43 = var31[var38] - var4;
               double var45 = var31[var38 + 3] + var4;
               if (Math.abs(var41) < 1.0E-9) {
                  if (var39 < var43 || var39 > var45) {
                     var34 = -1.0E9;
                  }
               } else {
                  double var47 = (var41 > 0.0 ? var43 - var39 : var45 - var39) / var41;
                  double var49 = (var41 > 0.0 ? var45 - var39 : var43 - var39) / var41;
                  if (var47 > var32) {
                     var32 = var47;
                     var36 = var38 * 2 + (var41 > 0.0 ? 0 : 1);
                  }

                  if (var49 < var34) {
                     var34 = var49;
                     var37 = var38 * 2 + (var41 > 0.0 ? 1 : 0);
                  }
               }
            }

            if (var36 >= 0 && var37 >= 0 && !(var32 > var34) && !(var34 < 0.0)) {
               double var52 = Math.max(0.0, var32) / 16.0;
               if (!(var52 > var6) && (var8 == null || !(var52 >= var8.dist))) {
                  var8 = new BodyPose.Hit(
                     OURS[var12],
                     (float)clamp(var51 + var25 * var32, var31[0], var31[3]),
                     (float)clamp(var21 + var27 * var32, var31[1], var31[4]),
                     (float)clamp(var23 + var29 * var32, var31[2], var31[5]),
                     var36,
                     (float)clamp(var51 + var25 * var34, var31[0], var31[3]),
                     (float)clamp(var21 + var27 * var34, var31[1], var31[4]),
                     (float)clamp(var23 + var29 * var34, var31[2], var31[5]),
                     var37,
                     var2.add(var5.scale(var52 / var6)),
                     var52
                  );
               }
            }
         }

         return var8;
      }
   }

   public static BodyPose.Hit cast(CorpseEntity var0, Vec3 var1, Vec3 var2, float var3) {
      return cast(var0.getCorpsePose(), var0.position(), var1, var2, var3);
   }

   private static double clamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   public record Hit(int part, float x, float y, float z, int face, float ex, float ey, float ez, int exitFace, Vec3 at, double dist) {
   }
}
